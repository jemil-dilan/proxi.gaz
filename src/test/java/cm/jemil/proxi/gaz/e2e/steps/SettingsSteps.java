/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.e2e.steps;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import cm.jemil.proxi.gaz.e2e.HttpClient;
import io.cucumber.java8.En;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

public class SettingsSteps implements En {

  private JsonPath settings;

  public SettingsSteps(HttpClient httpClient) {
    When(
        "I read the settings",
        () -> {
          var response = read(httpClient);
          assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
          settings = response.jsonPath();
        });

    When("I try to read the settings", () -> read(httpClient));

    Then(
        "the settings show a search radius of {int} metres capped at {int} metres",
        (Integer radius, Integer max) -> {
          assertThat(settings.getInt("searchRadiusMeters")).isEqualTo(radius);
          assertThat(settings.getInt("searchRadiusMaxMeters")).isEqualTo(max);
        });
  }

  private static Response read(HttpClient httpClient) {
    var request = given();
    var authorization = httpClient.authorizationHeader();
    if (authorization != null) {
      request = request.header("Authorization", authorization);
    }
    var response = request.get("/admin/settings");
    httpClient.recordResponse(response.statusCode(), response.asString());
    return response;
  }
}
