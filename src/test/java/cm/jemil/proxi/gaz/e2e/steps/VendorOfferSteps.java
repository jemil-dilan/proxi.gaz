/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.e2e.steps;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import cm.jemil.proxi.gaz.e2e.HttpClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java8.En;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.jdbc.core.JdbcTemplate;

public class VendorOfferSteps implements En {

  private static final String BRANDS_PATH = "/admin/brands";
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Catalogue brands by name: brands are never deleted, so scenarios share them. */
  private final Map<String, UUID> brandIds = new HashMap<>();

  private UUID offerVendorId;
  private JsonPath lastOffer;
  private List<String> listedOffers = List.of();

  private JsonPath lastQuote;
  private List<Object> changeStamps;

  /** One-time session tokens of the vendors created in this scenario. */
  private final Map<UUID, String> vendorTokens = new HashMap<>();

  public VendorOfferSteps(HttpClient httpClient, JdbcTemplate jdbcTemplate) {

    Given(
        "the catalogue brand {string} exists",
        (String name) -> brandIds.put(name, ensureBrand(httpClient, name)));

    Given(
        "the catalogue brand {string} is inactive",
        (String name) -> {
          var id = ensureBrand(httpClient, name);
          jdbcTemplate.update("UPDATE t_brands SET c_is_active = false WHERE c_id = ?", id);
          brandIds.put(name, id);
        });

    Given(
        "a vendor {string} with phone {string}",
        (String name, String phone) -> createVendor(httpClient, name, phone, 4.0483, 9.7048));

    Given(
        "a vendor {string} with phone {string} at {double}, {double}",
        (String name, String phone, Double latitude, Double longitude) ->
            createVendor(httpClient, name, phone, latitude, longitude));

    Given(
        "a vendor {string} with phone {string} charging {int} for delivery",
        (String name, String phone, Integer fee) ->
            createVendor(httpClient, name, phone, 4.0483, 9.7048, fee));

    // --- Public quote (PXG-067): requests never carry credentials ---

    When(
        "I quote the last offer {word} an empty bottle for {word}",
        (String withOrWithout, String mode) ->
            lastQuote =
                quote(httpClient, lastOffer.getString("id"), withOrWithout, mode, 200).jsonPath());

    When(
        "I try to quote the last offer",
        () -> quote(httpClient, lastOffer.getString("id"), "with", "delivery", null));

    When(
        "I try to quote an unknown offer",
        () -> quote(httpClient, UUID.randomUUID().toString(), "with", "delivery", null));

    When(
        "I quote an unknown offer {int} times",
        (Integer times) -> {
          for (var i = 0; i < times; i++) {
            var response = quote(httpClient, UUID.randomUUID().toString(), "with", "pickup", null);
            assertThat(response.statusCode()).isEqualTo(404);
          }
        });

    When(
        "I try to quote with the body {string}",
        (String body) ->
            record(
                httpClient,
                given().contentType(ContentType.JSON).body(body).post("/orders/quote")));

    Then(
        "the quote is {int} + {int} = {int} XAF",
        (Integer unitPrice, Integer fee, Integer total) -> {
          assertThat(lastQuote.getInt("unitPrice.value")).isEqualTo(unitPrice);
          assertThat(lastQuote.getInt("deliveryFee.value")).isEqualTo(fee);
          assertThat(lastQuote.getInt("total.value")).isEqualTo(total);
          assertThat(lastQuote.getString("unitPrice.currency")).isEqualTo("XAF");
          assertThat(lastQuote.getString("deliveryFee.currency")).isEqualTo("XAF");
          assertThat(lastQuote.getString("total.currency")).isEqualTo("XAF");
          assertThat(lastQuote.getString("quotedAt")).isNotBlank();
          assertThat(lastQuote.getString("brandLinkId")).isEqualTo(lastOffer.getString("id"));
        });

    Given(
        "I note when the last offer and its vendor were last changed",
        () -> changeStamps = stamps(jdbcTemplate));

    Then(
        "quoting changed neither the offer nor its vendor",
        () -> assertThat(stamps(jdbcTemplate)).isEqualTo(changeStamps));

    Given(
        "that vendor opens its shop",
        () -> {
          var admin = httpClient.authorizationHeader();
          httpClient.setAccessToken(vendorTokens.get(httpClient.getLastVendorId()));
          setOpenStatus(httpClient, true, 204);
          httpClient.setAccessToken(admin.substring("Bearer ".length()));
        });

    Given("I am not connected", httpClient::clearAccessToken);

    Given(
        "that vendor is deactivated",
        () -> {
          var response =
              authorized(httpClient)
                  .body(Map.of("isActive", false))
                  .put("/admin/vendors/" + httpClient.getLastVendorId() + "/status");
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(204);
        });

    When(
        "I add the offer {string} {string} kg priced {int} with exchange and {int} without",
        (String brand, String sizeKg, Integer withExchange, Integer withoutExchange) -> {
          offerVendorId = httpClient.getLastVendorId();
          var response =
              post(httpClient, offerBody(brand, sizeKg, withExchange, withoutExchange, future()));
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(201);
          var newOfferId = response.jsonPath().getString("newId");
          httpClient.setLastOfferId(UUID.fromString(newOfferId));
          lastOffer = fetchOffer(httpClient, offerVendorId, newOfferId);
        });

    When(
        "I try to add the offer {string} {string} kg priced {int} with exchange and {int} without",
        (String brand, String sizeKg, Integer withExchange, Integer withoutExchange) ->
            post(httpClient, offerBody(brand, sizeKg, withExchange, withoutExchange, future())));

    When(
        "I try to add an offer of an unknown brand",
        () -> {
          var body = offerBody("PXG016 Tradex", "6", 3000, 15000, future());
          body.put("brandId", UUID.randomUUID().toString());
          post(httpClient, body);
        });

    When(
        "I try to add an available offer {string} {string} kg that ended an hour ago",
        (String brand, String sizeKg) ->
            post(
                httpClient,
                offerBody(brand, sizeKg, 3000, 15000, Instant.now().minus(1, ChronoUnit.HOURS))));

    Then(
        "the offer response has no warning",
        () -> assertThat(lastOffer.getList("warnings", String.class)).isEmpty());

    Then(
        "the offer response has the warning {string}",
        (String warning) ->
            assertThat(lastOffer.getList("warnings", String.class)).containsExactly(warning));

    Then(
        "the offer response is priced {int} with exchange and {int} without",
        (Integer withExchange, Integer withoutExchange) -> {
          assertThat(lastOffer.getInt("priceWithExchange.value")).isEqualTo(withExchange);
          assertThat(lastOffer.getInt("priceWithoutExchange.value")).isEqualTo(withoutExchange);
        });

    When(
        "I list the vendor's offers",
        () -> {
          var response = authorized(httpClient).get(offersPath(httpClient.getLastVendorId()));
          listedOffers = offers(httpClient, response);
        });

    // --- Vendor self-service (PXG-065) ---

    When(
        "I sign in as that vendor",
        () -> httpClient.setAccessToken(vendorTokens.get(httpClient.getLastVendorId())));

    When(
        "I sign in as the vendor {string}",
        (String name) -> {
          var vendorId =
              UUID.fromString(
                  jdbcTemplate.queryForObject(
                      "SELECT c_id FROM t_vendors WHERE c_name = ?"
                          + " ORDER BY c_created_at DESC LIMIT 1",
                      String.class,
                      name));
          var token = vendorTokens.get(vendorId);
          assertThat(token).as("session token of vendor %s", name).isNotNull();
          httpClient.setAccessToken(token);
        });

    When(
        "I list my offers",
        () -> listedOffers = offers(httpClient, authorized(httpClient).get("/vendor/brands")));

    When(
        "I try to list my offers",
        () -> record(httpClient, authorized(httpClient).get("/vendor/brands")));

    When(
        "I switch the last offer off as admin",
        () -> {
          var offerId = lastOffer.getString("id");
          var response = put(httpClient, offerVendorId, false);
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(204);
          lastOffer = fetchOffer(httpClient, offerVendorId, offerId);
        });

    When(
        "I switch the last offer on without an end",
        () -> lastOffer = switchOffer(httpClient, Map.of("isAvailable", true), 204));

    When(
        "I switch the last offer off",
        () -> lastOffer = switchOffer(httpClient, Map.of("isAvailable", false), 204));

    When(
        "I try to switch the last offer on",
        () -> switchOffer(httpClient, Map.of("isAvailable", true), null));

    When(
        "I try to switch the last offer on until an hour ago",
        () ->
            switchOffer(
                httpClient,
                Map.of(
                    "isAvailable",
                    true,
                    "availableUntil",
                    OffsetDateTime.ofInstant(
                            Instant.now().minus(1, ChronoUnit.HOURS), ZoneOffset.UTC)
                        .toString()),
                null));

    Then(
        "the last offer is available until the end of the day in Douala",
        () -> {
          var douala = java.time.ZoneId.of("Africa/Douala");
          var endOfDay =
              java.time.LocalDate.now(douala).plusDays(1).atStartOfDay(douala).toInstant();
          assertThat(lastOffer.getBoolean("isAvailable")).isTrue();
          assertThat(OffsetDateTime.parse(lastOffer.getString("availableUntil")))
              .isEqualTo(OffsetDateTime.ofInstant(endOfDay, ZoneOffset.UTC));
        });

    Then(
        "the last offer is unavailable",
        () -> {
          assertThat(lastOffer.getBoolean("isAvailable")).isFalse();
          assertThat(lastOffer.getString("availableUntil")).isNull();
        });

    When("I open my shop", () -> setOpenStatus(httpClient, true, 204));

    When("I close my shop", () -> setOpenStatus(httpClient, false, 204));

    When("I try to open my shop", () -> setOpenStatus(httpClient, true, null));

    Then(
        "my session shows the shop {word}",
        (String state) -> {
          var response = authorized(httpClient).get("/vendor/session");
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
          assertThat(response.jsonPath().getBoolean("isOpenNow")).isEqualTo("open".equals(state));
        });

    Then(
        "the admin vendor detail shows open now {word}",
        (String expected) -> {
          var response =
              authorized(httpClient).get("/admin/vendors/" + httpClient.getLastVendorId());
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
          assertThat(response.jsonPath().getBoolean("isOpenNow"))
              .isEqualTo(Boolean.parseBoolean(expected));
        });

    Then(
        "the vendor activity log lists {string}",
        (String expected) ->
            assertThat(
                    jdbcTemplate.queryForList(
                        "SELECT c_action FROM t_vendor_activity_log WHERE c_vendor_id = ?"
                            + " ORDER BY c_seq",
                        String.class,
                        httpClient.getLastVendorId()))
                .containsExactlyElementsOf(Arrays.asList(expected.split(", "))));

    When(
        "I try to list the vendor's offers",
        () ->
            record(
                httpClient, authorized(httpClient).get(offersPath(httpClient.getLastVendorId()))));

    When(
        "I try to list the offers of an unknown vendor",
        () -> record(httpClient, authorized(httpClient).get(offersPath(UUID.randomUUID()))));

    Then(
        "the vendor's offers are {string}",
        (String expected) ->
            assertThat(listedOffers)
                .containsExactlyElementsOf(Arrays.asList(expected.split(", "))));

    When(
        "I change the last offer prices to {int} with exchange and {int} without",
        (Integer withExchange, Integer withoutExchange) -> {
          var offerId = lastOffer.getString("id");
          var response = put(httpClient, offerVendorId, withExchange, withoutExchange);
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(204);
          lastOffer = fetchOffer(httpClient, offerVendorId, offerId);
        });

    When(
        "I try to change the last offer prices through the latest vendor",
        () -> put(httpClient, httpClient.getLastVendorId(), 3100, 15000));

    When(
        "I try to change the last offer prices", () -> put(httpClient, offerVendorId, 3100, 15000));

    When(
        "I remove the last offer",
        () -> {
          var response = delete(httpClient, offerVendorId);
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(204);
        });

    When("I try to remove the last offer", () -> delete(httpClient, offerVendorId));

    When(
        "I try to remove the last offer through the latest vendor",
        () -> delete(httpClient, httpClient.getLastVendorId()));

    Then(
        "the audit log of the last offer lists {string}",
        (String expected) -> {
          var response =
              authorized(httpClient)
                  .queryParam("targetType", "VENDOR_BRAND")
                  .queryParam("targetId", lastOffer.getString("id"))
                  .get("/admin/audit-log");
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
          List<String> actions = response.jsonPath().getList("content.action", String.class);
          // The audit log is newest first.
          assertThat(actions.reversed())
              .containsExactlyElementsOf(Arrays.asList(expected.split(", ")));
        });
  }

  private void createVendor(
      HttpClient httpClient, String name, String phone, double latitude, double longitude) {
    createVendor(httpClient, name, phone, latitude, longitude, null);
  }

  private void createVendor(
      HttpClient httpClient,
      String name,
      String phone,
      double latitude,
      double longitude,
      Integer deliveryFee) {
    var body = new HashMap<String, Object>();
    body.put("name", name);
    body.put("phone", phone(phone));
    body.put("latitude", latitude);
    body.put("longitude", longitude);
    body.put("addressText", "e2e address");
    body.put("isStation", false);
    if (deliveryFee != null) {
      body.put("deliveryFeeType", "FIXED");
      body.put("deliveryFeeAmount", money(deliveryFee));
    }
    var response = authorized(httpClient).body(body).post("/admin/vendors");
    assertThat(response.statusCode()).as(response.asString()).isEqualTo(201);
    var vendorId = UUID.fromString(response.jsonPath().getString("vendorId"));
    httpClient.setLastVendorId(vendorId);
    vendorTokens.put(vendorId, response.jsonPath().getString("sessionToken"));
  }

  /** Quote without credentials; asserts the status when {@code expectedStatus} is set. */
  private static Response quote(
      HttpClient httpClient, String offerId, String withOrWithout, String mode, Integer status) {
    var body =
        Map.of(
            "brandLinkId", offerId,
            "hasEmptyBottle", "with".equals(withOrWithout),
            "isPickup", "pickup".equals(mode));
    var response =
        record(httpClient, given().contentType(ContentType.JSON).body(body).post("/orders/quote"));
    if (status != null) {
      assertThat(response.statusCode()).as(response.asString()).isEqualTo(status);
      assertThat(response.getHeader("Cache-Control")).contains("no-store");
    }
    return response;
  }

  private List<Object> stamps(JdbcTemplate jdbcTemplate) {
    return List.of(
        jdbcTemplate.queryForMap(
            "SELECT vb.c_updated_at, vb.c_is_available, vb.c_price_with_exchange,"
                + " v.c_updated_at AS vendor_updated, v.c_is_open_now"
                + " FROM t_vendor_brands vb JOIN t_vendors v ON v.c_id = vb.c_vendor_id"
                + " WHERE vb.c_id = ?",
            UUID.fromString(lastOffer.getString("id"))));
  }

  /** "Brand size" labels of a 200 offer list, in response order. */
  private static List<String> offers(HttpClient httpClient, Response response) {
    record(httpClient, response);
    assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
    var json = response.jsonPath();
    var names = json.getList("brandName", String.class);
    List<Object> sizes = json.getList("sizeKg");
    return IntStream.range(0, names.size())
        .mapToObj(
            i ->
                names.get(i)
                    + " "
                    + new BigDecimal(sizes.get(i).toString()).stripTrailingZeros().toPlainString())
        .toList();
  }

  /**
   * Vendor switch of the last offer; asserts the status when {@code expectedStatus} is set. The
   * endpoint answers 204, so on success the offer is read back from the vendor's own list.
   */
  private JsonPath switchOffer(
      HttpClient httpClient, Map<String, Object> body, Integer expectedStatus) {
    var offerId = lastOffer.getString("id");
    var response =
        record(
            httpClient,
            authorized(httpClient).body(body).put("/vendor/brands/" + offerId + "/availability"));
    if (expectedStatus == null) {
      return lastOffer;
    }
    assertThat(response.statusCode()).as(response.asString()).isEqualTo(expectedStatus);
    return fetchOwnOffer(httpClient, offerId);
  }

  /** The offer as the signed-in vendor sees it in {@code GET /vendor/brands}. */
  private static JsonPath fetchOwnOffer(HttpClient httpClient, String offerId) {
    var response = authorized(httpClient).get("/vendor/brands");
    assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
    var json = response.jsonPath();
    var index = json.getList("id", String.class).indexOf(offerId);
    assertThat(index).as("offer %s in %s", offerId, response.asString()).isNotNegative();
    return jsonPath(json.getMap("[" + index + "]"));
  }

  private static void setOpenStatus(HttpClient httpClient, boolean open, Integer expectedStatus) {
    var response =
        record(
            httpClient,
            authorized(httpClient).body(Map.of("isOpenNow", open)).put("/vendor/open-status"));
    if (expectedStatus != null) {
      assertThat(response.statusCode()).as(response.asString()).isEqualTo(expectedStatus);
    }
  }

  private Map<String, Object> offerBody(
      String brand, String sizeKg, int withExchange, int withoutExchange, Instant until) {
    var body = new HashMap<String, Object>();
    body.put("brandId", brandIds.get(brand).toString());
    body.put("sizeKg", new BigDecimal(sizeKg));
    body.put("priceWithExchange", money(withExchange));
    body.put("priceWithoutExchange", money(withoutExchange));
    body.put("isAvailable", true);
    body.put("availableUntil", OffsetDateTime.ofInstant(until, ZoneOffset.UTC).toString());
    return body;
  }

  private static Map<String, Object> money(int amountFcfa) {
    return Map.of("value", amountFcfa, "currency", "XAF");
  }

  private static Map<String, Object> phone(String value) {
    var digits = value.startsWith("+") ? value.substring(1) : value;
    return Map.of("countryCode", digits.substring(0, 3), "number", digits.substring(3));
  }

  private JsonPath fetchOffer(HttpClient httpClient, UUID vendorId, String offerId) {
    var response = authorized(httpClient).get(offersPath(vendorId));
    assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
    var json = response.jsonPath();
    var index = json.getList("id", String.class).indexOf(offerId);
    assertThat(index).as("offer %s in %s", offerId, response.asString()).isNotNegative();
    return jsonPath(json.getMap("[" + index + "]"));
  }

  private static JsonPath jsonPath(Object value) {
    try {
      return JsonPath.from(MAPPER.writeValueAsString(value));
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("cannot serialize the offer response", exception);
    }
  }

  private static Instant future() {
    return Instant.now().plus(4, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
  }

  private Response post(HttpClient httpClient, Map<String, Object> body) {
    var vendorId = httpClient.getLastVendorId();
    return record(httpClient, authorized(httpClient).body(body).post(offersPath(vendorId)));
  }

  /** Admin replacement keeping prices, with the given availability. */
  private Response put(HttpClient httpClient, UUID vendorId, boolean available) {
    return put(
        httpClient,
        vendorId,
        lastOffer.getInt("priceWithExchange.value"),
        lastOffer.getInt("priceWithoutExchange.value"),
        available);
  }

  private Response put(HttpClient httpClient, UUID vendorId, int withExchange, int without) {
    return put(httpClient, vendorId, withExchange, without, true);
  }

  private Response put(
      HttpClient httpClient, UUID vendorId, int withExchange, int without, boolean available) {
    var body = new HashMap<String, Object>();
    body.put("brandId", lastOffer.getString("brandId"));
    body.put("sizeKg", new BigDecimal(lastOffer.getString("sizeKg")));
    body.put("priceWithExchange", money(withExchange));
    body.put("priceWithoutExchange", money(without));
    body.put("isAvailable", available);
    if (available) {
      body.put("availableUntil", OffsetDateTime.ofInstant(future(), ZoneOffset.UTC).toString());
    }
    return record(
        httpClient,
        authorized(httpClient)
            .body(body)
            .put(offersPath(vendorId) + "/" + lastOffer.getString("id")));
  }

  private Response delete(HttpClient httpClient, UUID vendorId) {
    return record(
        httpClient,
        authorized(httpClient).delete(offersPath(vendorId) + "/" + lastOffer.getString("id")));
  }

  private static UUID ensureBrand(HttpClient httpClient, String name) {
    var created = authorized(httpClient).body(Map.of("name", name)).post(BRANDS_PATH);
    assertThat(created.statusCode()).as(created.asString()).isIn(201, 409);
    var listed = authorized(httpClient).get(BRANDS_PATH).jsonPath();
    var names = listed.getList("name", String.class);
    return UUID.fromString(listed.getString("id[" + names.indexOf(name) + "]"));
  }

  private static String offersPath(UUID vendorId) {
    return "/admin/vendors/" + vendorId + "/brands";
  }

  private static Response record(HttpClient httpClient, Response response) {
    httpClient.recordResponse(response.statusCode(), response.asString());
    return response;
  }

  private static RequestSpecification authorized(HttpClient httpClient) {
    var request = given().contentType(ContentType.JSON);
    var authorization = httpClient.authorizationHeader();
    return authorization == null ? request : request.header("Authorization", authorization);
  }
}
