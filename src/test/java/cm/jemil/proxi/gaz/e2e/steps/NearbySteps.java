/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.e2e.steps;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import cm.jemil.proxi.gaz.e2e.HttpClient;
import io.cucumber.java8.En;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Public search: requests never carry credentials, to prove the endpoint needs none. */
public class NearbySteps implements En {

  private Response lastSearch;

  public NearbySteps(HttpClient httpClient) {
    When(
        "I search nearby {double}, {double} for the brand {string}",
        (Double lat, Double lng, String brand) ->
            search(httpClient, Map.of("lat", lat, "lng", lng, "brand", brand)));

    When(
        "I search nearby {double}, {double} for the brand {string} within {int} metres",
        (Double lat, Double lng, String brand, Integer radius) ->
            search(httpClient, Map.of("lat", lat, "lng", lng, "brand", brand, "radiusM", radius)));

    When(
        "I search nearby {double}, {double} for the brand {string} in {string} kg",
        (Double lat, Double lng, String brand, String sizeKg) ->
            search(httpClient, Map.of("lat", lat, "lng", lng, "brand", brand, "sizeKg", sizeKg)));

    When(
        "I search nearby {int} times",
        (Integer times) -> {
          for (var i = 0; i < times; i++) {
            search(httpClient, Map.of("lat", 4.0483, "lng", 9.7048));
          }
        });

    When(
        "I try to search nearby with {string}",
        (String query) -> {
          lastSearch = given().get("/vendors/nearby?" + query);
          httpClient.recordResponse(
              lastSearch.statusCode(),
              lastSearch.asString(),
              Map.of("Retry-After", String.valueOf(lastSearch.getHeader("Retry-After"))));
        });

    Then(
        "the nearby vendors are {string}",
        (String expected) -> {
          List<String> names = lastSearch.jsonPath().getList("vendors.name", String.class);
          var wanted = expected.isBlank() ? List.<String>of() : Arrays.asList(expected.split(", "));
          assertThat(names).containsExactlyElementsOf(wanted);
        });

    Then(
        "the applied radius is {int} metres",
        (Integer radius) ->
            assertThat(lastSearch.jsonPath().getInt("radiusMeters")).isEqualTo(radius));

    Then(
        "nearby vendor {string} is about {int} metres away and sells {string}",
        (String name, Integer metres, String offers) -> {
          var vendor = "vendors.find { it.name == '" + name + "' }";
          var json = lastSearch.jsonPath();
          assertThat(json.getInt(vendor + ".distanceMeters")).isCloseTo(metres, within(20));
          List<Map<String, Object>> brands = json.getList(vendor + ".brands");
          var described =
              brands.stream()
                  .map(
                      brand ->
                          new BigDecimal(brand.get("sizeKg").toString())
                                  .stripTrailingZeros()
                                  .toPlainString()
                              + " kg at "
                              + xaf(brand.get("priceWithExchange"))
                              + "/"
                              + xaf(brand.get("priceWithoutExchange")))
                  .collect(Collectors.joining(", "));
          assertThat(described).isEqualTo(offers);
          assertThat(json.getString(vendor + ".brands[0].brandLinkId")).isNotBlank();
        });

    Then(
        "nearby vendor {string} is at latitude {double}, longitude {double}",
        (String name, Double latitude, Double longitude) -> {
          var vendor = "vendors.find { it.name == '" + name + "' }";
          var json = lastSearch.jsonPath();
          assertThat(json.getDouble(vendor + ".latitude")).isCloseTo(latitude, within(1e-9));
          assertThat(json.getDouble(vendor + ".longitude")).isCloseTo(longitude, within(1e-9));
        });

    Then(
        "the nearby response has no phone number and is not cached",
        () -> {
          assertThat(lastSearch.asString()).doesNotContain("phone").doesNotContain("+237");
          assertThat(lastSearch.getHeader("Cache-Control")).contains("no-store");
        });

    Then(
        "the last response tells when to retry",
        () -> assertThat(Integer.parseInt(lastSearch.getHeader("Retry-After"))).isPositive());
  }

  private void search(HttpClient httpClient, Map<String, ?> query) {
    lastSearch = given().queryParams(query).get("/vendors/nearby");
    httpClient.recordResponse(lastSearch.statusCode(), lastSearch.asString());
    assertThat(lastSearch.statusCode()).as(lastSearch.asString()).isEqualTo(200);
  }

  /** The value of a {@code MoneyDTO}, asserting it is in XAF like every scenario price. */
  private static String xaf(Object money) {
    var amount = (Map<?, ?>) money;
    assertThat(amount.get("currency")).isEqualTo("XAF");
    return new BigDecimal(amount.get("value").toString()).stripTrailingZeros().toPlainString();
  }
}
