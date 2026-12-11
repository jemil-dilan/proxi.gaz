/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@Tag("data")
@SpringBootTest
@ActiveProfiles("data_test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderSchemaDataTest {

  private static final UUID VENDOR_ID = UUID.fromString("01100000-0000-0000-0000-000000000101");
  private static final UUID VENDOR_BRAND_ID =
      UUID.fromString("01100000-0000-0000-0000-000000000301");
  private static final UUID BRAND_ID = UUID.fromString("01100000-0000-0000-0000-000000000201");

  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private DataSource dataSource;

  @BeforeEach
  void ensureVendorBrandFixture() {
    jdbcTemplate.update(
        "INSERT INTO t_brands (c_id, c_name) VALUES (?, 'PXG-068 Test Brand') "
            + "ON CONFLICT (c_id) DO NOTHING",
        BRAND_ID);
    jdbcTemplate.update(
        """
        INSERT INTO t_vendor_brands (
          c_id, c_vendor_id, c_brand_id, c_size_kg, c_price_with_exchange,
          c_price_without_exchange, c_is_available
        ) VALUES (?, ?, ?, 37.77, 'XAF;6500', 'XAF;25000', false)
        ON CONFLICT (c_id) DO NOTHING
        """,
        VENDOR_BRAND_ID,
        VENDOR_ID,
        BRAND_ID);
  }

  @Test
  @Order(1)
  void orderSchemaMigration_shouldRefuseLegacyRowsAndRollbackWhenEmpty() throws Exception {
    String schema = "pxg068_" + UUID.randomUUID().toString().replace("-", "");
    try {
      try (SchemaConnection schemaConnection = openSchema(schema)) {
        Connection connection = schemaConnection.connection();
        createLegacyOrderSchema(connection);
        insertLegacyFixtures(connection);
        insertLegacyOrder(connection, UUID.randomUUID());
      }

      try (SchemaConnection schemaConnection = openSchema(schema)) {
        Connection connection = schemaConnection.connection();
        assertThatThrownBy(() -> newOrderLiquibase(connection, schema).update(new Contexts()))
            .isInstanceOf(LiquibaseException.class);
        assertThat(readString(connection, "SELECT c_tracking_token FROM t_orders"))
            .isEqualTo("legacy-plaintext-token");
      }

      try (SchemaConnection schemaConnection = openSchema(schema)) {
        Connection connection = schemaConnection.connection();
        try (Statement statement = connection.createStatement()) {
          statement.executeUpdate("DELETE FROM t_orders");
        }
        newOrderLiquibase(connection, schema).update(new Contexts());
      }

      UUID orderId = UUID.randomUUID();
      try (SchemaConnection schemaConnection = openSchema(schema)) {
        Connection connection = schemaConnection.connection();
        assertThat(hasColumn(connection, schema, "t_orders", "c_tracking_token")).isFalse();
        assertThat(hasColumn(connection, schema, "t_orders", "c_tracking_token_hash")).isTrue();
        insertMigratedOrder(connection, orderId);
      }

      try (SchemaConnection schemaConnection = openSchema(schema)) {
        Connection connection = schemaConnection.connection();
        assertThatThrownBy(
                () ->
                    newOrderLiquibase(connection, schema)
                        .rollback(1, new Contexts(), new LabelExpression()))
            .isInstanceOf(LiquibaseException.class);
      }

      try (SchemaConnection schemaConnection = openSchema(schema)) {
        Connection connection = schemaConnection.connection();
        try (PreparedStatement delete =
            connection.prepareStatement("DELETE FROM t_orders WHERE c_id = ?")) {
          delete.setObject(1, orderId);
          delete.executeUpdate();
        }
        newOrderLiquibase(connection, schema).rollback(1, new Contexts(), new LabelExpression());
        assertThat(hasColumn(connection, schema, "t_orders", "c_tracking_token")).isTrue();
        assertThat(hasColumn(connection, schema, "t_orders", "c_tracking_token_hash")).isFalse();
        newOrderLiquibase(connection, schema).update(new Contexts());
        assertThat(hasColumn(connection, schema, "t_orders", "c_tracking_token_hash")).isTrue();
      }
    } finally {
      try (Connection connection = openRawConnection();
          Statement statement = connection.createStatement()) {
        statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
      }
    }
  }

  @Test
  @Order(2)
  void orderTables_shouldExposeTargetColumnsAndRemovePlaintextToken() {
    assertColumns(
        "t_orders",
        Set.of(
            "c_public_ref",
            "c_tracking_token_hash",
            "c_client_phone",
            "c_client_location",
            "c_client_landmark",
            "c_status",
            "c_requested_vendor_id",
            "c_confirmed_vendor_id",
            "c_brand_id",
            "c_size_kg",
            "c_unit_price",
            "c_delivery_fee",
            "c_quoted_total",
            "c_final_total",
            "c_confirmation_code",
            "c_code_attempts",
            "c_code_locked_at",
            "c_attempt_count",
            "c_active_slot",
            "c_terminal_reason",
            "c_version"));
    assertColumnDoesNotExist("t_orders", "c_tracking_token");
    assertColumnDoesNotExist("t_orders", "t_vendor_brand_id");

    assertColumns(
        "t_order_offers",
        Set.of(
            "c_order_id",
            "c_vendor_id",
            "c_vendor_brand_id",
            "c_attempt_no",
            "c_status",
            "c_unit_price_snapshot",
            "c_delivery_fee_snapshot",
            "c_total_snapshot",
            "c_expires_at",
            "c_responded_at",
            "c_refusal_reason",
            "c_notified_at",
            "c_notify_status"));

    assertColumns(
        "t_order_events",
        Set.of(
            "c_order_id",
            "c_offer_id",
            "c_type",
            "c_from_status",
            "c_to_status",
            "c_actor_type",
            "c_actor_id",
            "c_metadata",
            "c_created_at"));
  }

  @Test
  @Order(3)
  void orders_shouldAllowOnlyTwoActiveSlotsForOnePhone() {
    String phone = "237;699555123";
    insertOrder(UUID.randomUUID(), phone, 1);
    insertOrder(UUID.randomUUID(), phone, 2);

    assertThatThrownBy(() -> insertOrder(UUID.randomUUID(), phone, 1))
        .isInstanceOf(DataIntegrityViolationException.class);
    assertThatThrownBy(() -> insertOrder(UUID.randomUUID(), phone, 3))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @Order(4)
  void offers_shouldAllowOnlyOneProposedOfferPerOrder() {
    UUID orderId = UUID.randomUUID();
    insertOrder(orderId, "237;699555124", 1);
    insertOffer(UUID.randomUUID(), orderId, 1, "PROPOSED");

    assertThatThrownBy(() -> insertOffer(UUID.randomUUID(), orderId, 2, "PROPOSED"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @Order(5)
  void orderEvents_shouldReferenceOrderAndStoreTypedActorMetadata() {
    UUID orderId = UUID.randomUUID();
    UUID eventId = UUID.randomUUID();
    insertOrder(orderId, "237;699555125", 1);

    jdbcTemplate.update(
        """
        INSERT INTO t_order_events (
          c_id, c_order_id, c_type, c_to_status, c_actor_type, c_actor_id, c_metadata
        ) VALUES (?, ?, 'ORDER_CREATED', 'EN_ATTENTE', 'CLIENT', NULL, '{}'::jsonb)
        """,
        eventId,
        orderId);

    Map<String, Object> event =
        jdbcTemplate.queryForMap(
            "SELECT c_type, c_actor_type, c_metadata::text FROM t_order_events WHERE c_id = ?",
            eventId);
    assertThat(event)
        .containsEntry("c_type", "ORDER_CREATED")
        .containsEntry("c_actor_type", "CLIENT")
        .containsEntry("c_metadata", "{}");

    UUID offerId = UUID.randomUUID();
    insertOffer(offerId, orderId, 1, "REFUSED");
    jdbcTemplate.update(
        """
        INSERT INTO t_order_events (
          c_id, c_order_id, c_offer_id, c_type, c_from_status, c_to_status,
          c_actor_type, c_actor_id, c_metadata
        ) VALUES (?, ?, ?, 'OFFER_REFUSED', 'PROPOSED', 'REFUSED', 'VENDOR', ?, '{}'::jsonb)
        """,
        UUID.randomUUID(),
        orderId,
        offerId,
        VENDOR_ID);

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE t_order_events SET c_metadata = '{\"edited\": true}'::jsonb "
                        + "WHERE c_id = ?",
                    eventId))
        .satisfies(
            error ->
                assertThat(error.getCause()).hasMessageContaining("t_order_events is append-only"));
    assertThatThrownBy(
            () -> jdbcTemplate.update("DELETE FROM t_order_events WHERE c_id = ?", eventId))
        .satisfies(
            error ->
                assertThat(error.getCause()).hasMessageContaining("t_order_events is append-only"));
  }

  private void insertOrder(UUID id, String phone, Integer activeSlot) {
    jdbcTemplate.update(
        """
        INSERT INTO t_orders (
          c_id, c_public_ref, c_tracking_token_hash, c_client_phone, c_status,
          c_requested_vendor_id, c_requested_vendor_brand_id, c_brand_id, c_size_kg,
          c_unit_price, c_delivery_fee, c_quoted_total, c_confirmation_code, c_is_pickup,
          c_active_slot
        ) VALUES (?, ?, ?, ?, 'EN_ATTENTE', ?, ?, ?, 12.50, 6500, 1000, 7500, '1234', true, ?)
        """,
        id,
        "PG-" + id.toString().substring(0, 8),
        id.toString().replace("-", "").repeat(2),
        phone,
        VENDOR_ID,
        VENDOR_BRAND_ID,
        BRAND_ID,
        activeSlot);
  }

  private void insertOffer(UUID id, UUID orderId, int attemptNo, String status) {
    jdbcTemplate.update(
        """
        INSERT INTO t_order_offers (
          c_id, c_order_id, c_vendor_id, c_vendor_brand_id, c_attempt_no, c_status,
          c_unit_price_snapshot, c_delivery_fee_snapshot, c_total_snapshot, c_expires_at
        ) VALUES (?, ?, ?, ?, ?, ?, 6500, 1000, 7500, NOW() + INTERVAL '10 minutes')
        """,
        id,
        orderId,
        VENDOR_ID,
        VENDOR_BRAND_ID,
        attemptNo,
        status);
  }

  private SchemaConnection openSchema(String schema) throws SQLException {
    Connection connection = openRawConnection();
    try (Statement statement = connection.createStatement()) {
      statement.execute("CREATE SCHEMA IF NOT EXISTS " + schema);
    }
    connection.setSchema(schema);
    return new SchemaConnection(connection);
  }

  private Connection openRawConnection() throws SQLException {
    HikariDataSource hikariDataSource = dataSource.unwrap(HikariDataSource.class);
    String url;
    String username;
    try (Connection connection = dataSource.getConnection()) {
      url = connection.getMetaData().getURL();
      username = connection.getMetaData().getUserName();
    }
    String password = hikariDataSource.getPassword();
    return DriverManager.getConnection(url, username, password == null ? "test" : password);
  }

  private record SchemaConnection(Connection connection) implements AutoCloseable {
    @Override
    public void close() throws SQLException {
      connection.setSchema("public");
      connection.close();
    }
  }

  private void createLegacyOrderSchema(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute("CREATE TABLE t_vendors (c_id uuid PRIMARY KEY)");
      statement.execute("CREATE TABLE t_brands (c_id uuid PRIMARY KEY)");
      statement.execute(
          "CREATE TABLE t_vendor_brands (c_id uuid PRIMARY KEY, c_vendor_id uuid NOT NULL "
              + "REFERENCES t_vendors(c_id), c_brand_id uuid NOT NULL REFERENCES t_brands(c_id))");
      statement.execute(
          """
          CREATE TABLE t_orders (
            c_id uuid PRIMARY KEY,
            c_client_phone varchar(32) NOT NULL,
            c_vendor_id uuid REFERENCES t_vendors(c_id),
            t_vendor_brand_id uuid REFERENCES t_vendor_brands(c_id),
            c_status varchar(64) NOT NULL,
            c_tracking_token varchar(64) NOT NULL CONSTRAINT uq_orders_tracking_token UNIQUE,
            c_confirmation_code varchar(4) NOT NULL,
            c_confirmation_attempts integer NOT NULL DEFAULT 0,
            c_has_empty_bottle boolean NOT NULL DEFAULT false,
            c_is_pickup boolean NOT NULL DEFAULT false,
            c_client_landmark varchar(512) NOT NULL,
            c_price_bottle integer NOT NULL,
            c_delivery_fee integer NOT NULL DEFAULT 0,
            c_total_price integer NOT NULL,
            c_delivered_at timestamptz,
            c_client_confirmed_at timestamptz,
            c_created_at timestamptz NOT NULL DEFAULT now(),
            c_updated_at timestamptz NOT NULL DEFAULT now(),
            c_client_location text
          )
          """);
      statement.execute("CREATE INDEX idx_orders_client_phone ON t_orders (c_client_phone)");
      statement.execute("CREATE INDEX idx_orders_status ON t_orders (c_status)");
      statement.execute(
          """
          CREATE TABLE t_order_offers (
            c_id uuid PRIMARY KEY,
            c_order_id uuid NOT NULL REFERENCES t_orders(c_id),
            c_vendor_id uuid NOT NULL REFERENCES t_vendors(c_id),
            c_vendor_brand_id uuid REFERENCES t_vendor_brands(c_id),
            c_status varchar(32) NOT NULL,
            c_attempt_no integer NOT NULL,
            c_expires_at timestamptz NOT NULL,
            c_created_at timestamptz NOT NULL DEFAULT now()
          )
          """);
      statement.execute("CREATE INDEX idx_order_offers_order_id ON t_order_offers (c_order_id)");
      statement.execute(
          "CREATE INDEX idx_order_offers_vendor_status ON t_order_offers (c_vendor_id, c_status)");
      statement.execute(
          """
          CREATE TABLE t_order_events (
            c_id uuid PRIMARY KEY,
            c_order_id uuid NOT NULL REFERENCES t_orders(c_id),
            c_from_status varchar(64),
            c_to_status varchar(64) NOT NULL,
            c_note varchar(1024),
            c_created_at timestamptz NOT NULL DEFAULT now()
          )
          """);
      statement.execute("CREATE INDEX idx_order_events_order_id ON t_order_events (c_order_id)");
    }
  }

  private void insertLegacyFixtures(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute("INSERT INTO t_vendors VALUES ('01100000-0000-0000-0000-000000000101')");
      statement.execute("INSERT INTO t_brands VALUES ('01100000-0000-0000-0000-000000000201')");
      statement.execute(
          "INSERT INTO t_vendor_brands VALUES ('01100000-0000-0000-0000-000000000301', "
              + "'01100000-0000-0000-0000-000000000101', '01100000-0000-0000-0000-000000000201')");
    }
  }

  private void insertLegacyOrder(Connection connection, UUID id) throws SQLException {
    try (PreparedStatement insert =
        connection.prepareStatement(
            """
            INSERT INTO t_orders (
              c_id, c_client_phone, c_vendor_id, t_vendor_brand_id, c_status, c_tracking_token,
              c_confirmation_code, c_client_landmark, c_price_bottle, c_total_price
            ) VALUES (?, '237;699555126', ?, ?, 'PENDING', 'legacy-plaintext-token',
              '1234', 'legacy location', 6500, 6500)
            """)) {
      insert.setObject(1, id);
      insert.setObject(2, VENDOR_ID);
      insert.setObject(3, VENDOR_BRAND_ID);
      insert.executeUpdate();
    }
  }

  private void insertMigratedOrder(Connection connection, UUID id) throws SQLException {
    try (PreparedStatement insert =
        connection.prepareStatement(
            """
            INSERT INTO t_orders (
              c_id, c_public_ref, c_tracking_token_hash, c_client_phone, c_status,
              c_requested_vendor_id, c_requested_vendor_brand_id, c_brand_id, c_size_kg,
              c_unit_price, c_delivery_fee, c_quoted_total, c_confirmation_code, c_is_pickup,
              c_active_slot
            ) VALUES (?, ?, ?, '237;699555127', 'EN_ATTENTE', ?, ?, ?, 12.50,
              6500, 1000, 7500, '1234', true, 1)
            """)) {
      insert.setObject(1, id);
      insert.setString(2, "PG-" + id.toString().substring(0, 8));
      insert.setString(3, id.toString().replace("-", "").repeat(2));
      insert.setObject(4, VENDOR_ID);
      insert.setObject(5, VENDOR_BRAND_ID);
      insert.setObject(6, BRAND_ID);
      insert.executeUpdate();
    }
  }

  private String readString(Connection connection, String query) throws SQLException {
    try (Statement statement = connection.createStatement();
        ResultSet result = statement.executeQuery(query)) {
      assertThat(result.next()).isTrue();
      return result.getString(1);
    }
  }

  private boolean hasColumn(Connection connection, String schema, String table, String column)
      throws SQLException {
    try (PreparedStatement query =
        connection.prepareStatement(
            "SELECT COUNT(*) FROM information_schema.columns "
                + "WHERE table_schema = ? AND table_name = ? AND column_name = ?")) {
      query.setString(1, schema);
      query.setString(2, table);
      query.setString(3, column);
      try (ResultSet result = query.executeQuery()) {
        result.next();
        return result.getInt(1) == 1;
      }
    }
  }

  private Liquibase newOrderLiquibase(Connection connection, String schema)
      throws LiquibaseException {
    Database database =
        DatabaseFactory.getInstance()
            .findCorrectDatabaseImplementation(new JdbcConnection(connection));
    database.setDefaultSchemaName(schema);
    database.setLiquibaseSchemaName(schema);
    return new Liquibase(
        "cm/jemil/proxi/gaz/infrastructure/persistence/liquibase/changelog/internal/v-14-order-schema.xml",
        new ClassLoaderResourceAccessor(),
        database);
  }

  private void assertColumns(String table, Set<String> expected) {
    List<String> actual =
        jdbcTemplate.queryForList(
            """
            SELECT column_name FROM information_schema.columns
            WHERE table_schema = 'public' AND table_name = ?
            """,
            String.class,
            table);
    assertThat(actual).as("columns for %s", table).containsAll(expected);
  }

  private void assertColumnDoesNotExist(String table, String column) {
    Integer count =
        jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM information_schema.columns
            WHERE table_schema = 'public' AND table_name = ? AND column_name = ?
            """,
            Integer.class,
            table,
            column);
    assertThat(count).as("%s.%s must be removed", table, column).isZero();
  }
}
