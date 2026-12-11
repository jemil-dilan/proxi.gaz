/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.e2e.steps;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import cm.jemil.proxi.gaz.e2e.HttpClient;
import io.cucumber.java8.En;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;

/** Public order creation acceptance steps (PXG-022). */
public class OrderSteps implements En {

  private final HttpClient httpClient;
  private final JdbcTemplate jdbcTemplate;
  private Response lastOrderResponse;
  private List<Integer> concurrentStatuses = List.of();

  public OrderSteps(HttpClient httpClient, JdbcTemplate jdbcTemplate) {
    this.httpClient = httpClient;
    this.jdbcTemplate = jdbcTemplate;

    When(
        "I create a pickup order for client phone {string} with an empty bottle and quoted total"
            + " {int} XAF",
        (String phone, Integer total) -> createPickupOrder(phone, total));

    When(
        "I try to create a pickup order for client phone {string} with an empty bottle and quoted"
            + " total {int} XAF",
        (String phone, Integer total) -> createPickupOrder(phone, total));

    When(
        "I try to create a delivery order without location or landmark",
        () ->
            postOrder(
                Map.of(
                    "clientPhone",
                    "+237699022102",
                    "brandLinkId",
                    httpClient.getLastOfferId().toString(),
                    "hasEmptyBottle",
                    true,
                    "isPickup",
                    false,
                    "quotedTotal",
                    money(7000))));

    When(
        "I create two pickup orders for client phone {string}",
        (String phone) -> {
          createPickupOrder(phone, 6500);
          assertThat(lastOrderResponse.statusCode())
              .as(lastOrderResponse.asString())
              .isEqualTo(201);
          createPickupOrder(phone, 6500);
          assertThat(lastOrderResponse.statusCode())
              .as(lastOrderResponse.asString())
              .isEqualTo(201);
        });

    When(
        "I try to create an order while order-event writes fail for client phone {string}",
        (String phone) -> {
          jdbcTemplate.execute(
              "CREATE OR REPLACE FUNCTION pxg022_fail_order_events() RETURNS trigger LANGUAGE"
                  + " plpgsql AS $$ BEGIN RAISE EXCEPTION 'injected event insert failure'; END $$");
          jdbcTemplate.execute(
              "CREATE TRIGGER pxg022_fail_order_events BEFORE INSERT ON t_order_events "
                  + "FOR EACH ROW EXECUTE FUNCTION pxg022_fail_order_events()");
          try {
            createPickupOrder(phone, 6500);
            assertThat(lastOrderResponse.statusCode()).isEqualTo(500);
          } finally {
            jdbcTemplate.execute(
                "DROP TRIGGER IF EXISTS pxg022_fail_order_events ON t_order_events");
            jdbcTemplate.execute("DROP FUNCTION IF EXISTS pxg022_fail_order_events()");
          }
        });

    When(
        "I try to create another pickup order for client phone {string}",
        (String phone) -> createPickupOrder(phone, 6500));

    When(
        "ten pickup order requests arrive concurrently for client phone {string}",
        (String phone) -> {
          var executor = Executors.newFixedThreadPool(10);
          try {
            var tasks =
                java.util.stream.IntStream.range(0, 10)
                    .<java.util.concurrent.Callable<Response>>mapToObj(
                        ignored -> () -> postOrderRequest(pickupBody(phone, 6500)))
                    .toList();
            var responses =
                executor.invokeAll(tasks, 30, TimeUnit.SECONDS).stream()
                    .map(
                        future -> {
                          try {
                            return future.get();
                          } catch (Exception exception) {
                            throw new IllegalStateException(exception);
                          }
                        })
                    .toList();
            lastOrderResponse = responses.getLast();
            httpClient.recordResponse(lastOrderResponse.statusCode(), lastOrderResponse.asString());
            concurrentStatuses = responses.stream().map(Response::statusCode).toList();
          } finally {
            executor.shutdownNow();
          }
        });

    Then(
        "order creation succeeds with a public reference and one-time tracking token",
        () -> {
          assertThat(lastOrderResponse.statusCode())
              .as(lastOrderResponse.asString())
              .isEqualTo(201);
          var json = lastOrderResponse.jsonPath();
          assertThat(json.getString("status")).isEqualTo("EN_ATTENTE");
          assertThat(json.getString("publicRef")).matches("[0-9A-HJKMNP-TV-Z]{6,8}");
          assertThat(json.getString("trackingToken")).isNotBlank();
          assertThat(json.getString("trackingToken")).hasSizeGreaterThanOrEqualTo(32);
          assertThat(json.getInt("total.value")).isEqualTo(6500);
          assertThat(json.getString("total.currency")).isEqualTo("XAF");
          assertThat(lastOrderResponse.jsonPath().getMap("$"))
              .doesNotContainKey("confirmationCode");
          assertThat(lastOrderResponse.getHeader("Cache-Control")).contains("no-store");
        });

    Then(
        "the order has one proposed offer and its creation events",
        () -> {
          var json = lastOrderResponse.jsonPath();
          var publicRef = json.getString("publicRef");
          var order =
              jdbcTemplate.queryForMap(
                  "SELECT c_id, c_client_phone, c_tracking_token_hash, c_confirmation_code "
                      + "FROM t_orders WHERE c_public_ref = ?",
                  publicRef);
          var orderId = order.get("c_id");
          var token = json.getString("trackingToken");
          assertThat(order.get("c_client_phone")).isEqualTo("+237699022101");
          assertThat(order.get("c_tracking_token_hash")).isEqualTo(sha256(token));
          assertThat(order.get("c_confirmation_code").toString()).matches("\\d{4}");
          assertThat(lastOrderResponse.jsonPath().getMap("$"))
              .doesNotContainKey("confirmationCode");

          var offers =
              jdbcTemplate.queryForList(
                  "SELECT c_status, c_attempt_no, c_unit_price_snapshot, c_total_snapshot, "
                      + "EXTRACT(EPOCH FROM (c_expires_at - c_created_at))::integer AS ttl_seconds "
                      + "FROM t_order_offers WHERE c_order_id = ?",
                  orderId);
          assertThat(offers).hasSize(1);
          assertThat(offers.getFirst())
              .containsEntry("c_status", "PROPOSED")
              .containsEntry("c_attempt_no", 1)
              .containsEntry("c_unit_price_snapshot", 6500)
              .containsEntry("c_total_snapshot", 6500)
              .containsEntry("ttl_seconds", 600);

          var events =
              jdbcTemplate.queryForList(
                  "SELECT c_type, c_actor_type FROM t_order_events WHERE c_order_id = ?", orderId);
          assertThat(events)
              .containsExactlyInAnyOrder(
                  Map.of("c_type", "ORDER_CREATED", "c_actor_type", "CLIENT"),
                  Map.of("c_type", "OFFER_CREATED", "c_actor_type", "SYSTEM"));
        });

    Then(
        "the changed-price response includes the current total {int} XAF",
        (Integer total) ->
            assertThat(lastOrderResponse.jsonPath().getInt("currentQuote.total.value"))
                .isEqualTo(total));

    Then(
        "no order was persisted for client phone {string}",
        (String phone) ->
            assertThat(
                    jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM t_orders WHERE c_client_phone = ?",
                        Integer.class,
                        phone))
                .isZero());

    Then(
        "exactly two order requests succeed and the rest are rejected with conflict or rate limit",
        () -> {
          assertThat(concurrentStatuses).filteredOn(status -> status == 201).hasSize(2);
          assertThat(concurrentStatuses)
              .allSatisfy(status -> assertThat(status).isIn(201, 409, 429));
        });
  }

  private void createPickupOrder(String phone, int total) {
    postOrder(pickupBody(phone, total));
  }

  private Map<String, Object> pickupBody(String phone, int total) {
    return Map.of(
        "clientPhone",
        phone,
        "brandLinkId",
        httpClient.getLastOfferId().toString(),
        "hasEmptyBottle",
        true,
        "isPickup",
        true,
        "quotedTotal",
        money(total));
  }

  private void postOrder(Map<String, Object> body) {
    lastOrderResponse = postOrderRequest(body);
    httpClient.recordResponse(lastOrderResponse.statusCode(), lastOrderResponse.asString());
  }

  private static Response postOrderRequest(Map<String, Object> body) {
    return given().contentType(ContentType.JSON).body(body).post("/orders");
  }

  private static Map<String, Object> money(int amount) {
    return Map.of("value", amount, "currency", "XAF");
  }

  private static String sha256(String value) throws Exception {
    var digest =
        MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
    return HexFormat.of().formatHex(digest);
  }
}
