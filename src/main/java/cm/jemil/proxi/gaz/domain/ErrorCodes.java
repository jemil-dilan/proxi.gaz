/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain;

public enum ErrorCodes implements ErrorCode {
  // 400 Bad Request
  PROXIGAZ_400_000("PROXIGAZ-400-000", "FIELDS EXTRACTION CODE NOT SUPPORTED"),
  PROXIGAZ_400_002("PROXIGAZ-400-002", "VALIDATION FAILED"),

  // 401 Unauthorized
  PROXIGAZ_401_000("PROXIGAZ-401-000", "INVALID CREDENTIALS"),
  PROXIGAZ_401_001("PROXIGAZ-401-001", "TOKEN INVALID"),

  // 403 Forbidden
  PROXIGAZ_403_002("PROXIGAZ-403-002", "VENDOR INACTIVE"),

  // 404 Not Found
  PROXIGAZ_404_000("PROXIGAZ-404-000", "DEMO NOT FOUND"),
  PROXIGAZ_404_002("PROXIGAZ-404-002", "VENDOR NOT FOUND"),
  PROXIGAZ_404_003("PROXIGAZ-404-003", "VENDOR BRAND NOT FOUND"),
  PROXIGAZ_404_004("PROXIGAZ-404-004", "USER NOT FOUND"),

  // 409 Conflict
  PROXIGAZ_409_000("PROXIGAZ-409-000", "DEMO ALREADY EXISTS"),
  PROXIGAZ_409_003("PROXIGAZ-409-003", "BRAND ALREADY EXISTS"),
  PROXIGAZ_409_004("PROXIGAZ-409-004", "VENDOR BRAND ALREADY EXISTS"),
  PROXIGAZ_409_005("PROXIGAZ-409-005", "EMAIL ALREADY USED"),
  PROXIGAZ_409_013("PROXIGAZ-409-013", "BRAND UNAVAILABLE"),
  PROXIGAZ_409_014("PROXIGAZ-409-014", "INVALID ORDER OR OFFER STATE TRANSITION"),

  // 422 Unprocessable Entity
  PROXIGAZ_422_001("PROXIGAZ-422-001", "BRAND NOT USABLE"),

  // 429 Too Many Requests
  PROXIGAZ_429_001("PROXIGAZ-429-001", "RATE LIMITED"),

  // 500 Internal Server Error
  PROXIGAZ_500_000("PROXIGAZ-500-000", "INTERNAL SERVER ERROR"),
  ;

  private final String value;
  private final String description;

  ErrorCodes(String value, String description) {
    this.value = value;
    this.description = description;
  }

  @Override
  public String value() {
    return value;
  }

  @Override
  public String description() {
    return description;
  }
}
