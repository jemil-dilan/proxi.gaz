/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoractivity;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Allowlisted details of a vendor activity entry. Only switch states and instants: never phone
 * numbers, tokens or prices.
 */
public record VendorActivityMetadata(Map<String, Object> values) {

  static final String IS_OPEN_NOW = "isOpenNow";
  static final String PREVIOUS_OPEN_NOW = "previousOpenNow";
  static final String IS_AVAILABLE = "isAvailable";
  static final String PREVIOUS_AVAILABLE = "previousAvailable";
  static final String AVAILABLE_UNTIL = "availableUntil";
  static final String DEFAULTED = "defaulted";

  public VendorActivityMetadata {
    if (values == null) {
      throw new InvalidDomainValueException("vendor activity metadata must not be null");
    }
    values.forEach(VendorActivityMetadata::validate);
    values = Map.copyOf(values);
  }

  public static VendorActivityMetadata of(Map<String, Object> values) {
    return new VendorActivityMetadata(values);
  }

  private static void validate(String key, Object value) {
    var valid =
        switch (key) {
          case IS_OPEN_NOW, PREVIOUS_OPEN_NOW, IS_AVAILABLE, PREVIOUS_AVAILABLE, DEFAULTED ->
              value instanceof Boolean;
          case AVAILABLE_UNTIL -> value instanceof String text && isInstant(text);
          case null, default -> false;
        };
    if (!valid) {
      throw new InvalidDomainValueException("vendor activity metadata entry not allowed: " + key);
    }
  }

  private static boolean isInstant(String text) {
    try {
      Instant.parse(text);
      return true;
    } catch (DateTimeParseException e) {
      return false;
    }
  }
}
