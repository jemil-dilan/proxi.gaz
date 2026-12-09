/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.e2e;

import static io.cucumber.spring.CucumberTestContext.SCOPE_CUCUMBER_GLUE;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpStatusCode;

@Scope(SCOPE_CUCUMBER_GLUE)
public class HttpClient {

  public record LastRequestResponse(HttpStatusCode status, String errorCode) {}

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private String scopes = "";
  private LastRequestResponse lastResponse;
  private String lastResponseBody = "";
  private String accessToken;
  private Map<String, String> lastResponseHeaders = new java.util.HashMap<>();

  public UUID lastUpdatedId;

  /** Vendor targeted by the last admin vendor step (created, or the missing id tried). */
  private UUID lastVendorId;

  /** Vendor offer id created by the last VendorOfferSteps scenario setup. */
  private UUID lastOfferId;

  /** Raw vendor session tokens issued in this scenario (create + rotate responses). */
  private final java.util.List<String> issuedVendorTokens = new java.util.ArrayList<>();

  public UUID getLastVendorId() {
    return lastVendorId;
  }

  public void setLastVendorId(UUID lastVendorId) {
    this.lastVendorId = lastVendorId;
  }

  public UUID getLastOfferId() {
    return lastOfferId;
  }

  public void setLastOfferId(UUID lastOfferId) {
    this.lastOfferId = lastOfferId;
  }

  public java.util.List<String> getIssuedVendorTokens() {
    return java.util.List.copyOf(issuedVendorTokens);
  }

  public void addIssuedVendorToken(String token) {
    issuedVendorTokens.add(token);
  }

  public String getScopes() {
    return scopes;
  }

  public void setScopes(String scopes) {
    this.scopes = scopes == null ? "" : scopes;
  }

  public String authorizationHeader() {
    return accessToken == null ? null : "Bearer " + accessToken;
  }

  public void setAccessToken(String accessToken) {
    this.accessToken = accessToken;
  }

  public void clearAccessToken() {
    accessToken = null;
  }

  public LastRequestResponse getLastResponse() {
    return lastResponse;
  }

  public void setLastResponse(LastRequestResponse lastResponse) {
    this.lastResponse = lastResponse;
  }

  public void recordResponse(int statusCode, String body) {
    lastResponse =
        new LastRequestResponse(HttpStatusCode.valueOf(statusCode), extractErrorCode(body));
    lastResponseBody = body == null ? "" : body;
    this.lastResponseHeaders = new java.util.HashMap<>();
  }

  public void recordResponse(int statusCode, String body, Map<String, String> headers) {
    lastResponse =
        new LastRequestResponse(HttpStatusCode.valueOf(statusCode), extractErrorCode(body));
    lastResponseBody = body == null ? "" : body;
    this.lastResponseHeaders =
        headers != null ? new java.util.HashMap<>(headers) : new java.util.HashMap<>();
  }

  public String getLastResponseBody() {
    return lastResponseBody;
  }

  public Map<String, String> getLastResponseHeaders() {
    return lastResponseHeaders;
  }

  public String getLastResponseHeader(String headerName) {
    return lastResponseHeaders.entrySet().stream()
        .filter(entry -> entry.getKey().equalsIgnoreCase(headerName))
        .map(Map.Entry::getValue)
        .findFirst()
        .orElse(null);
  }

  public boolean hasHeader(String headerName) {
    return lastResponseHeaders.keySet().stream().anyMatch(key -> key.equalsIgnoreCase(headerName));
  }

  public boolean headerContains(String headerName, String value) {
    return lastResponseHeaders.entrySet().stream()
        .anyMatch(
            entry ->
                entry.getKey().equalsIgnoreCase(headerName)
                    && entry.getValue() != null
                    && entry.getValue().contains(value));
  }

  private static String extractErrorCode(String body) {
    if (body == null || body.isBlank()) {
      return "";
    }
    try {
      JsonNode node = MAPPER.readTree(body);
      // Try new RFC 7807 format first
      JsonNode errorCode = node.get("code");
      if (errorCode != null && !errorCode.isNull()) {
        return errorCode.asText();
      }
      // Fall back to old format
      errorCode = node.get("errorCode");
      return errorCode == null || errorCode.isNull() ? "" : errorCode.asText();
    } catch (Exception _) {
      return "";
    }
  }
}
