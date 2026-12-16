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
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;

/** Order lifecycle acceptance steps: tracking, vendor actions, handover, cancel, reception. */
public class OrderLifecycleSteps implements En {

  private final HttpClient httpClient;
  private final JdbcTemplate jdbcTemplate;
  private String publicRef;
  private String trackingToken;
  private Response lastResponse;

  public OrderLifecycleSteps(HttpClient httpClient, JdbcTemplate jdbcTemplate) {
    this.httpClient = httpClient;
    this.jdbcTemplate = jdbcTemplate;

    When(
        "I create the tracked pickup order for client phone {string}",
        (String phone) -> {
          lastResponse =
              given()
                  .contentType(ContentType.JSON)
                  .body(
                      Map.of(
                          "clientPhone",
                          phone,
                          "brandLinkId",
                          httpClient.getLastOfferId().toString(),
                          "hasEmptyBottle",
                          true,
                          "isPickup",
                          true,
                          "quotedTotal",
                          Map.of("value", 6500, "currency", "XAF")))
                  .post("/orders");
          assertThat(lastResponse.statusCode()).as(lastResponse.asString()).isEqualTo(201);
          publicRef = lastResponse.jsonPath().getString("publicRef");
          trackingToken = lastResponse.jsonPath().getString("trackingToken");
        });

    When(
        "I create the tracked delivery order for client phone {string} from the vendor"
            + " {string} on brand {string}",
        (String phone, String vendorName, String brandName) -> {
          var brandLinkId = offerIdOfVendor(vendorName, brandName);
          lastResponse =
              given()
                  .contentType(ContentType.JSON)
                  .body(
                      Map.of(
                          "clientPhone",
                          phone,
                          "brandLinkId",
                          brandLinkId,
                          "hasEmptyBottle",
                          true,
                          "isPickup",
                          false,
                          "clientLocation",
                          Map.of("latitude", 4.0483, "longitude", 9.7048),
                          "clientLandmark",
                          "Rue Kotto, Akwa",
                          "quotedTotal",
                          Map.of("value", 6500, "currency", "XAF")))
                  .post("/orders");
          assertThat(lastResponse.statusCode()).as(lastResponse.asString()).isEqualTo(201);
          publicRef = lastResponse.jsonPath().getString("publicRef");
          trackingToken = lastResponse.jsonPath().getString("trackingToken");
        });

    When(
        "the current offer of the created order expires in the past",
        () ->
            jdbcTemplate.update(
                "UPDATE t_order_offers SET c_expires_at = now() - interval '1 minute'"
                    + " WHERE c_order_id = (SELECT c_id FROM t_orders WHERE c_public_ref = ?)"
                    + " AND c_status = 'PROPOSED'",
                publicRef));

    When("I wait for the offer sweep to run", () -> Thread.sleep(2500));

    When("I list my orders", () -> lastResponse = authorized().get("/vendor/orders"));

    Then(
        "my orders contain the created order with status {string}",
        (String status) -> {
          assertThat(lastResponse.statusCode()).as(lastResponse.asString()).isEqualTo(200);
          var row =
              lastResponse.jsonPath().<Map<String, Object>>getList("content").stream()
                  .filter(order -> publicRef.equals(order.get("publicRef")))
                  .findFirst()
                  .orElseThrow();
          assertThat(row.get("status")).isEqualTo(status);
        });

    When("I accept the created order", () -> postVendorOrderAction("accept"));

    When("I refuse the created order", () -> postVendorOrderAction("refuse"));

    When("I start the created order", () -> postVendorOrderAction("start"));

    When(
        "I hand over the created order with the code from the database",
        () -> postHandover(storedCode()));

    When(
        "I hand over the created order with a wrong code",
        () -> {
          var code = storedCode();
          postHandover("0000".equals(code) ? "1111" : "0000");
        });

    When(
        "I hand over the created order with the code {string}",
        (String code) -> postHandover(code));

    When(
        "I track the created order with its tracking token",
        () -> lastResponse = trackWith(trackingToken));

    When(
        "I try to track the created order with the wrong tracking token",
        () -> lastResponse = trackWith("wrong-tracking-token-wrong-tracking-token-00"));

    When(
        "I cancel the created order with its tracking token",
        () -> lastResponse = cancelWith(trackingToken));

    When(
        "I try to cancel the created order with the wrong tracking token",
        () -> lastResponse = cancelWith("wrong-tracking-token-wrong-tracking-token-00"));

    When(
        "I confirm reception of the created order with its tracking token",
        () -> lastResponse = confirmReceptionWith(trackingToken));

    When(
        "I try to confirm reception of the created order with its tracking token",
        () -> lastResponse = confirmReceptionWith(trackingToken));

    Then(
        "the created order status in the database is {string}",
        (String status) ->
            assertThat(storedStatus()).as("order status in the database").isEqualTo(status));

    Then(
        "the tracked order status is {string} and the vendor name is {string}",
        (String status, String vendorName) -> {
          assertThat(lastResponse.statusCode()).as(lastResponse.asString()).isEqualTo(200);
          assertThat(lastResponse.jsonPath().getString("status")).isEqualTo(status);
          assertThat(lastResponse.jsonPath().getString("vendorName")).isEqualTo(vendorName);
          assertThat(lastResponse.jsonPath().getMap("$")).doesNotContainKey("confirmationCode");
          assertThat(lastResponse.getHeader("Cache-Control")).contains("no-store");
        });

    Then(
        "the tracked order status is {string}",
        (String status) -> {
          assertThat(lastResponse.statusCode()).as(lastResponse.asString()).isEqualTo(200);
          assertThat(lastResponse.jsonPath().getString("status")).isEqualTo(status);
        });

    Then(
        "the order active slot is freed in the database",
        () ->
            assertThat(
                    jdbcTemplate.queryForObject(
                        "SELECT c_active_slot FROM t_orders WHERE c_public_ref = ?",
                        Integer.class,
                        publicRef))
                .isNull());

    Then(
        "the handover code is locked in the database",
        () ->
            assertThat(
                    jdbcTemplate.queryForObject(
                        "SELECT c_code_locked_at IS NOT NULL FROM t_orders WHERE c_public_ref = ?",
                        Boolean.class,
                        publicRef))
                .isTrue());

    Then(
        "the current offer in the database addresses the vendor {string} with attempt {int}",
        (String vendorName, Integer attemptNo) -> {
          var offers =
              jdbcTemplate.queryForList(
                  """
                  SELECT v.c_name AS vendor_name, o.c_status AS status, o.c_attempt_no AS attempt
                  FROM t_order_offers o JOIN t_vendors v ON v.c_id = o.c_vendor_id
                  WHERE o.c_order_id = (SELECT c_id FROM t_orders WHERE c_public_ref = ?)
                  """,
                  publicRef);
          var events =
              jdbcTemplate.queryForList(
                  "SELECT c_type, c_to_status FROM t_order_events WHERE c_order_id ="
                      + " (SELECT c_id FROM t_orders WHERE c_public_ref = ?)",
                  publicRef);
          var row =
              offers.stream()
                  .filter(o -> "PROPOSED".equals(o.get("status")))
                  .findFirst()
                  .orElseThrow(
                      () ->
                          new AssertionError(
                              "no PROPOSED offer; offers=" + offers + " events=" + events));
          assertThat(row.get("vendor_name"))
              .as("offers=%s events=%s", offers, events)
              .isEqualTo(vendorName);
          assertThat(((Number) row.get("attempt")).intValue()).isEqualTo(attemptNo);
        });

    Then(
        "the tracked order attempt count is {int} and its offer expires in the future",
        (Integer attemptCount) -> {
          assertThat(lastResponse.statusCode()).as(lastResponse.asString()).isEqualTo(200);
          assertThat(lastResponse.jsonPath().getInt("attemptCount")).isEqualTo(attemptCount);
          assertThat(lastResponse.jsonPath().getString("offerExpiresAt")).isNotNull();
        });

    Then(
        "the tracked order attempt count is {int} and its offer has no expiry",
        (Integer attemptCount) -> {
          assertThat(lastResponse.statusCode()).as(lastResponse.asString()).isEqualTo(200);
          assertThat(lastResponse.jsonPath().getInt("attemptCount")).isEqualTo(attemptCount);
          assertThat(lastResponse.jsonPath().getString("offerExpiresAt")).isNull();
        });

    Then(
        "the order terminal reason in the database is {string}",
        (String reason) ->
            assertThat(
                    jdbcTemplate.queryForObject(
                        "SELECT c_terminal_reason FROM t_orders WHERE c_public_ref = ?",
                        String.class,
                        publicRef))
                .isEqualTo(reason));

    Then(
        "no offer was ever addressed to the vendor {string}",
        (String vendorName) ->
            assertThat(
                    (long)
                        jdbcTemplate.queryForObject(
                            """
                            SELECT count(*) FROM t_order_offers o
                            JOIN t_vendors v ON v.c_id = o.c_vendor_id
                            WHERE o.c_order_id = (SELECT c_id FROM t_orders WHERE c_public_ref = ?)
                              AND v.c_name = ?
                            """,
                            Long.class,
                            publicRef,
                            vendorName))
                .isZero());
  }

  private void postVendorOrderAction(String action) {
    lastResponse =
        authorized().post("/vendor/orders/{publicRef}/" + action, Map.of("publicRef", publicRef));
    record();
  }

  private void postHandover(String code) {
    lastResponse =
        authorized()
            .body(Map.of("code", code))
            .post("/vendor/orders/{publicRef}/handover", Map.of("publicRef", publicRef));
    record();
  }

  private Response trackWith(String token) {
    lastResponse = given().header("X-Tracking-Token", token).get("/orders/{publicRef}", publicRef);
    record();
    return lastResponse;
  }

  private Response cancelWith(String token) {
    lastResponse =
        given().header("X-Tracking-Token", token).post("/orders/{publicRef}/cancel", publicRef);
    record();
    return lastResponse;
  }

  private Response confirmReceptionWith(String token) {
    lastResponse =
        given().header("X-Tracking-Token", token).post("/orders/{publicRef}/reception", publicRef);
    record();
    return lastResponse;
  }

  private void record() {
    httpClient.recordResponse(lastResponse.statusCode(), lastResponse.asString());
  }

  private io.restassured.specification.RequestSpecification authorized() {
    var request = given().contentType(ContentType.JSON);
    var authorization = httpClient.authorizationHeader();
    return authorization == null ? request : request.header("Authorization", authorization);
  }

  private String storedStatus() {
    return jdbcTemplate.queryForObject(
        "SELECT c_status FROM t_orders WHERE c_public_ref = ?", String.class, publicRef);
  }

  private String storedCode() {
    return jdbcTemplate.queryForObject(
        "SELECT c_confirmation_code FROM t_orders WHERE c_public_ref = ?", String.class, publicRef);
  }

  /** The sellable 12.5 kg offer of the named vendor on the given brand (newest vendor wins). */
  private String offerIdOfVendor(String vendorName, String brandName) {
    return jdbcTemplate.queryForObject(
        """
        SELECT vb.c_id FROM t_vendor_brands vb
        JOIN t_brands b ON b.c_id = vb.c_brand_id
        JOIN t_vendors v ON v.c_id = vb.c_vendor_id
        WHERE v.c_name = ? AND b.c_name = ? AND vb.c_size_kg = 12.5
        ORDER BY v.c_created_at DESC LIMIT 1
        """,
        String.class,
        vendorName,
        brandName);
  }
}
