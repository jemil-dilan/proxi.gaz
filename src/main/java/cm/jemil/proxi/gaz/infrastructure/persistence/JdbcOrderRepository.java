/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.views.OrderLookup;
import cm.jemil.proxi.gaz.application.views.VendorOrderSummary;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.order.ConfirmationCode;
import cm.jemil.proxi.gaz.domain.order.InvalidOrderStatusTransitionException;
import cm.jemil.proxi.gaz.domain.order.MaxActiveOrdersException;
import cm.jemil.proxi.gaz.domain.order.OfferStatus;
import cm.jemil.proxi.gaz.domain.order.Order;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderId;
import cm.jemil.proxi.gaz.domain.order.OrderOffer;
import cm.jemil.proxi.gaz.domain.order.OrderOfferId;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.order.PublicOrderReference;
import cm.jemil.proxi.gaz.domain.order.TrackingTokenHash;
import cm.jemil.proxi.gaz.domain.pricing.PriceBreakdown;
import cm.jemil.proxi.gaz.domain.shared.Currency;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PageData;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/** JDBC adapter for the order lifecycle, kept in one caller-managed transaction. */
final class JdbcOrderRepository implements OrderRepository {

  private final NamedParameterJdbcTemplate jdbc;

  JdbcOrderRepository(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public int reserveActiveSlot(PhoneNumber clientPhone) {
    jdbc.getJdbcTemplate()
        .execute(
            (ConnectionCallback<Void>)
                connection -> {
                  try (var statement =
                      connection.prepareStatement(
                          "SELECT pg_advisory_xact_lock(hashtextextended(?, 0))")) {
                    statement.setString(1, clientPhone.value());
                    statement.execute();
                  }
                  return null;
                });
    var occupied =
        jdbc.queryForList(
            "SELECT c_active_slot FROM t_orders WHERE c_client_phone = :phone AND c_active_slot IS"
                + " NOT NULL",
            Map.of("phone", clientPhone.value()),
            Integer.class);
    Set<Integer> slots = Set.copyOf(occupied);
    for (int slot = 1; slot <= 2; slot++) {
      if (!slots.contains(slot)) {
        return slot;
      }
    }
    throw new MaxActiveOrdersException();
  }

  @Override
  public void insert(Order order, OrderOffer offer, List<OrderEvent> events) {
    var params =
        new MapSqlParameterSource()
            .addValue("id", order.id().value())
            .addValue("phone", order.clientPhone().value())
            .addValue("vendor", order.requestedVendorId().value())
            .addValue("brandLink", order.requestedVendorOfferId().value())
            .addValue("status", order.status().name())
            .addValue("trackingHash", order.trackingTokenHash().value())
            .addValue("code", order.confirmationCode().value())
            .addValue("hasEmptyBottle", order.hasEmptyBottle())
            .addValue("pickup", order.isPickup())
            .addValue("landmark", order.clientLandmark(), Types.VARCHAR)
            .addValue("unitPrice", order.unitPrice().amount())
            .addValue("deliveryFee", order.deliveryFee().amount())
            .addValue("total", order.quotedTotal().amount())
            .addValue("createdAt", timestamp(order.createdAt()), Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("publicRef", order.publicRef().value())
            .addValue("brand", order.brandId().value())
            .addValue("size", order.size().kg())
            .addValue("activeSlot", order.activeSlot())
            .addValue(
                "latitude",
                order.clientLocation() == null ? null : order.clientLocation().latitude(),
                Types.DOUBLE)
            .addValue(
                "longitude",
                order.clientLocation() == null ? null : order.clientLocation().longitude(),
                Types.DOUBLE);
    jdbc.update(
        """
        INSERT INTO t_orders (
          c_id, c_client_phone, c_requested_vendor_id, c_requested_vendor_brand_id, c_status,
          c_tracking_token_hash, c_confirmation_code, c_code_attempts, c_has_empty_bottle, c_is_pickup,
          c_client_landmark, c_unit_price, c_delivery_fee, c_quoted_total, c_created_at, c_updated_at,
          c_public_ref, c_brand_id, c_size_kg, c_attempt_count, c_active_slot, c_version, c_client_location)
        VALUES (
          :id, :phone, :vendor, :brandLink, :status, :trackingHash, :code, 0, :hasEmptyBottle, :pickup,
          :landmark, :unitPrice, :deliveryFee, :total, :createdAt, :createdAt,
          :publicRef, :brand, :size, 1, :activeSlot, 0,
          CASE WHEN :latitude IS NULL OR :longitude IS NULL THEN NULL
            ELSE ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography END)
        """,
        params);

    jdbc.update(
        """
        INSERT INTO t_order_offers (
          c_id, c_order_id, c_vendor_id, c_vendor_brand_id, c_status, c_attempt_no,
          c_expires_at, c_created_at, c_unit_price_snapshot, c_delivery_fee_snapshot, c_total_snapshot)
        VALUES (:id, :orderId, :vendorId, :brandLinkId, :status, :attempt,
          :expiresAt, :createdAt, :unitPrice, :deliveryFee, :total)
        """,
        new MapSqlParameterSource()
            .addValue("id", offer.id().value())
            .addValue("orderId", offer.orderId().value())
            .addValue("vendorId", offer.vendorId().value())
            .addValue("brandLinkId", offer.vendorOfferId().value())
            .addValue("status", offer.status().name())
            .addValue("attempt", offer.attemptNo())
            .addValue("expiresAt", timestamp(offer.expiresAt()), Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("createdAt", timestamp(offer.createdAt()), Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("unitPrice", offer.priceSnapshot().unitPrice().amount())
            .addValue("deliveryFee", offer.priceSnapshot().deliveryFee().amount())
            .addValue("total", offer.priceSnapshot().total().amount()));

    var eventSql =
        """
        INSERT INTO t_order_events (
          c_id, c_order_id, c_offer_id, c_type, c_from_status, c_to_status,
          c_actor_type, c_actor_id, c_metadata, c_created_at)
        VALUES (:id, :orderId, :offerId, :type, :fromStatus, :toStatus,
          :actorType, :actorId, CAST(:metadata AS jsonb), :createdAt)
        """;
    for (var event : events) {
      var eventParams =
          new MapSqlParameterSource()
              .addValue("id", event.id())
              .addValue("orderId", event.orderId().value())
              .addValue(
                  "offerId", event.offerId() == null ? null : event.offerId().value(), Types.OTHER)
              .addValue("type", event.type().name())
              .addValue("fromStatus", event.fromStatus(), Types.VARCHAR)
              .addValue("toStatus", event.toStatus())
              .addValue("actorType", event.actorType().name())
              .addValue("actorId", event.actorId(), Types.OTHER)
              .addValue("metadata", "{}")
              .addValue("createdAt", timestamp(event.createdAt()), Types.TIMESTAMP_WITH_TIMEZONE);
      jdbc.update(eventSql, eventParams);
    }
  }

  private static final String ORDER_COLUMNS =
      """
      o.c_id, o.c_public_ref, o.c_tracking_token_hash, o.c_client_phone, o.c_client_landmark,
      o.c_has_empty_bottle, o.c_is_pickup, o.c_status, o.c_requested_vendor_id,
      o.c_requested_vendor_brand_id, o.c_brand_id, o.c_size_kg, o.c_unit_price, o.c_delivery_fee,
      o.c_quoted_total, o.c_confirmation_code, o.c_code_attempts, o.c_code_locked_at,
      o.c_active_slot, o.c_created_at, o.c_version, o.c_confirmed_vendor_id,
      o.c_confirmed_at, o.c_started_at, o.c_delivered_at, o.c_client_confirmed_at,
      ST_Y(o.c_client_location::geometry) AS latitude,
      ST_X(o.c_client_location::geometry) AS longitude
      """;

  @Override
  public Optional<OrderLookup> findByPublicRef(String publicRef) {
    var orders =
        jdbc.query(
            "SELECT " + ORDER_COLUMNS + " FROM t_orders o WHERE o.c_public_ref = :publicRef",
            Map.of("publicRef", publicRef),
            JdbcOrderRepository::orderLookupRow);
    return orders.stream().findFirst();
  }

  private static OrderLookup orderLookupRow(ResultSet rs, int rowNumber) throws SQLException {
    return new OrderLookup(
        orderRow(rs),
        OrderStatus.valueOf(rs.getString("c_status")),
        rs.getInt("c_code_attempts"),
        rs.getTimestamp("c_code_locked_at") != null,
        rs.getObject("c_confirmed_vendor_id", java.util.UUID.class),
        toInstant(rs.getTimestamp("c_confirmed_at")),
        toInstant(rs.getTimestamp("c_started_at")),
        toInstant(rs.getTimestamp("c_delivered_at")),
        toInstant(rs.getTimestamp("c_client_confirmed_at")),
        rs.getInt("c_version"));
  }

  private static @Nullable Instant toInstant(java.sql.@Nullable Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toInstant();
  }

  private static Order orderRow(ResultSet rs) throws SQLException {
    var latitude = rs.getObject("latitude", Double.class);
    var longitude = rs.getObject("longitude", Double.class);
    return new Order(
        OrderId.from(rs.getObject("c_id", java.util.UUID.class)),
        new PublicOrderReference(rs.getString("c_public_ref")),
        new TrackingTokenHash(rs.getString("c_tracking_token_hash")),
        PhoneNumber.from(rs.getString("c_client_phone")),
        latitude == null || longitude == null ? null : GeoPoint.of(latitude, longitude),
        rs.getString("c_client_landmark"),
        rs.getBoolean("c_has_empty_bottle"),
        rs.getBoolean("c_is_pickup"),
        OrderStatus.valueOf(rs.getString("c_status")),
        VendorId.from(rs.getObject("c_requested_vendor_id", java.util.UUID.class)),
        VendorOfferId.from(rs.getObject("c_requested_vendor_brand_id", java.util.UUID.class)),
        BrandId.from(rs.getObject("c_brand_id", java.util.UUID.class)),
        BottleSize.of(rs.getBigDecimal("c_size_kg")),
        Money.fcfa(rs.getInt("c_unit_price")),
        Money.fcfa(rs.getInt("c_delivery_fee")),
        Money.fcfa(rs.getInt("c_quoted_total")),
        ConfirmationCode.from(rs.getString("c_confirmation_code")),
        rs.getObject("c_active_slot") == null ? 0 : rs.getInt("c_active_slot"),
        rs.getTimestamp("c_created_at").toInstant(),
        rs.getInt("c_version"));
  }

  @Override
  public Optional<OrderOffer> findProposedOffer(OrderId orderId) {
    var offers =
        jdbc.query(
            """
            SELECT off.c_id, off.c_order_id, off.c_vendor_id, off.c_vendor_brand_id, off.c_status,
              off.c_attempt_no, off.c_expires_at, off.c_created_at,
              off.c_unit_price_snapshot, off.c_delivery_fee_snapshot, off.c_total_snapshot
            FROM t_order_offers off WHERE off.c_order_id = :orderId AND off.c_status = 'PROPOSED'
            """,
            Map.of("orderId", orderId.value()),
            (rs, rowNumber) ->
                new OrderOffer(
                    OrderOfferId.from(rs.getObject("c_id", java.util.UUID.class)),
                    OrderId.from(rs.getObject("c_order_id", java.util.UUID.class)),
                    VendorId.from(rs.getObject("c_vendor_id", java.util.UUID.class)),
                    VendorOfferId.from(rs.getObject("c_vendor_brand_id", java.util.UUID.class)),
                    OfferStatus.valueOf(rs.getString("c_status")),
                    rs.getInt("c_attempt_no"),
                    new PriceBreakdown(
                        Money.of(rs.getBigDecimal("c_unit_price_snapshot"), Currency.XAF),
                        Money.of(rs.getBigDecimal("c_delivery_fee_snapshot"), Currency.XAF),
                        Money.of(rs.getBigDecimal("c_total_snapshot"), Currency.XAF)),
                    rs.getTimestamp("c_created_at").toInstant(),
                    rs.getTimestamp("c_expires_at").toInstant()));
    return offers.stream().findFirst();
  }

  @Override
  public void saveOrderTransition(
      OrderId orderId, int expectedVersion, OrderTransition transition, List<OrderEvent> events) {
    var updated =
        jdbc.update(
            """
            UPDATE t_orders SET
              c_status = :status,
              c_confirmed_vendor_id = COALESCE(:confirmedVendorId, c_confirmed_vendor_id),
              c_final_total = COALESCE(:finalTotal, c_final_total),
              c_confirmed_at = COALESCE(:confirmedAt, c_confirmed_at),
              c_started_at = COALESCE(:startedAt, c_started_at),
              c_delivered_at = COALESCE(:deliveredAt, c_delivered_at),
              c_client_confirmed_at = COALESCE(:clientConfirmedAt, c_client_confirmed_at),
              c_closed_at = COALESCE(:closedAt, c_closed_at),
              c_terminal_reason = COALESCE(:terminalReason, c_terminal_reason),
              c_active_slot = CASE WHEN :freeActiveSlot THEN NULL ELSE c_active_slot END,
              c_version = c_version + 1,
              c_updated_at = :now
            WHERE c_id = :id AND c_version = :expectedVersion
            """,
            new MapSqlParameterSource()
                .addValue("status", transition.toStatus().name())
                .addValue("confirmedVendorId", transition.confirmedVendorId(), Types.OTHER)
                .addValue(
                    "finalTotal",
                    transition.finalTotal() == null ? null : transition.finalTotal().amount(),
                    Types.NUMERIC)
                .addValue(
                    "confirmedAt",
                    timestamp(transition.confirmedAt()),
                    Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue(
                    "startedAt", timestamp(transition.startedAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue(
                    "deliveredAt",
                    timestamp(transition.deliveredAt()),
                    Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue(
                    "clientConfirmedAt",
                    timestamp(transition.clientConfirmedAt()),
                    Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue(
                    "closedAt", timestamp(transition.closedAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("terminalReason", transition.terminalReason(), Types.VARCHAR)
                .addValue("freeActiveSlot", transition.freeActiveSlot())
                .addValue("now", timestamp(Instant.now()), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("id", orderId.value())
                .addValue("expectedVersion", expectedVersion));
    if (updated == 0) {
      // The order moved concurrently: report the transition against its current status.
      var current =
          jdbc.query(
              "SELECT c_status FROM t_orders WHERE c_id = :id",
              Map.of("id", orderId.value()),
              (rs, rowNumber) -> rs.getString("c_status"));
      var from = current.stream().findFirst().orElse("UNKNOWN");
      throw new InvalidOrderStatusTransitionException(
          OrderStatus.valueOf(from), transition.toStatus());
    }
    insertEvents(events);
  }

  @Override
  public void saveOfferTransition(
      OrderOfferId offerId, OfferStatus toStatus, @Nullable Instant respondedAt) {
    jdbc.update(
        "UPDATE t_order_offers SET c_status = :status, c_responded_at ="
            + " COALESCE(:respondedAt, c_responded_at) WHERE c_id = :id",
        new MapSqlParameterSource()
            .addValue("status", toStatus.name())
            .addValue("respondedAt", timestamp(respondedAt), Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("id", offerId.value()));
  }

  @Override
  public int incrementCodeAttempts(
      OrderId orderId, Instant lockedAtFrom, Instant now, List<OrderEvent> events) {
    var attempts =
        jdbc.queryForObject(
            """
            UPDATE t_orders SET c_code_attempts = c_code_attempts + 1,
              c_code_locked_at = CASE WHEN c_code_attempts + 1 >= 3 THEN :lockedAt
                ELSE c_code_locked_at END,
              c_updated_at = :now
            WHERE c_id = :id
            RETURNING c_code_attempts
            """,
            Map.of(
                "lockedAt", timestamp(lockedAtFrom),
                "now", timestamp(now),
                "id", orderId.value()),
            Integer.class);
    insertEvents(events);
    return attempts;
  }

  @Override
  public PageData<VendorOrderSummary> findVendorOrders(VendorId vendorId, int page, int size) {
    var where =
        """
        FROM t_orders o
        LEFT JOIN t_brands b ON b.c_id = o.c_brand_id
        LEFT JOIN t_order_offers off
          ON off.c_order_id = o.c_id AND off.c_status = 'PROPOSED'
        WHERE off.c_vendor_id = :vendorId OR o.c_confirmed_vendor_id = :vendorId
        """;
    var total =
        jdbc.queryForObject(
            "SELECT COUNT(*) " + where, Map.of("vendorId", vendorId.value()), Long.class);
    var summaries =
        jdbc.query(
            """
            SELECT o.c_public_ref, o.c_status, b.c_name AS brand_name, o.c_size_kg,
              o.c_quoted_total, o.c_is_pickup, o.c_client_landmark, o.c_created_at,
              off.c_expires_at AS offer_expires_at,
              ST_Y(o.c_client_location::geometry) AS latitude,
              ST_X(o.c_client_location::geometry) AS longitude
            """
                + where
                + " ORDER BY o.c_created_at DESC, o.c_id LIMIT :size OFFSET :offset",
            new MapSqlParameterSource()
                .addValue("vendorId", vendorId.value())
                .addValue("size", size)
                .addValue("offset", page * size),
            (rs, rowNumber) ->
                new VendorOrderSummary(
                    rs.getString("c_public_ref"),
                    OrderStatus.valueOf(rs.getString("c_status")),
                    rs.getString("brand_name"),
                    rs.getBigDecimal("c_size_kg"),
                    Money.fcfa(rs.getInt("c_quoted_total")),
                    rs.getBoolean("c_is_pickup"),
                    rs.getString("c_client_landmark"),
                    rs.getObject("latitude") == null
                        ? null
                        : GeoPoint.of(rs.getDouble("latitude"), rs.getDouble("longitude")),
                    rs.getTimestamp("c_created_at").toInstant(),
                    rs.getTimestamp("offer_expires_at") == null
                        ? null
                        : rs.getTimestamp("offer_expires_at").toInstant()));
    var totalElements = total == null ? 0 : total;
    return new PageData<>(
        summaries, totalElements, (int) Math.ceil((double) totalElements / size), size, page);
  }

  private void insertEvents(List<OrderEvent> events) {
    var eventSql =
        """
        INSERT INTO t_order_events (
          c_id, c_order_id, c_offer_id, c_type, c_from_status, c_to_status,
          c_actor_type, c_actor_id, c_metadata, c_created_at)
        VALUES (:id, :orderId, :offerId, :type, :fromStatus, :toStatus,
          :actorType, :actorId, CAST(:metadata AS jsonb), :createdAt)
        """;
    for (var event : events) {
      var metadata = event.metadata().isEmpty() ? "{}" : event.metadata().toString();
      jdbc.update(
          eventSql,
          new MapSqlParameterSource()
              .addValue("id", event.id())
              .addValue("orderId", event.orderId().value())
              .addValue(
                  "offerId", event.offerId() == null ? null : event.offerId().value(), Types.OTHER)
              .addValue("type", event.type().name())
              .addValue("fromStatus", event.fromStatus(), Types.VARCHAR)
              .addValue("toStatus", event.toStatus())
              .addValue("actorType", event.actorType().name())
              .addValue("actorId", event.actorId(), Types.OTHER)
              .addValue("metadata", metadata)
              .addValue("createdAt", timestamp(event.createdAt()), Types.TIMESTAMP_WITH_TIMEZONE));
    }
  }

  private static OffsetDateTime timestamp(Instant value) {
    if (value == null) {
      return null;
    }
    return value.atOffset(ZoneOffset.UTC);
  }
}
