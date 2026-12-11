/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.security.SecureRandom;
import java.util.Objects;

/** Vendor delivery confirmation code: exactly 4 digits. */
public record ConfirmationCode(String value) {

  private static final String PATTERN = "\\d{4}";
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  public ConfirmationCode {
    Objects.requireNonNull(value, "confirmation code");
    if (!value.matches(PATTERN)) {
      throw new InvalidDomainValueException("confirmation code must be exactly 4 digits");
    }
  }

  public static ConfirmationCode from(String value) {
    return new ConfirmationCode(value);
  }

  public static ConfirmationCode generate() {
    return new ConfirmationCode("%04d".formatted(SECURE_RANDOM.nextInt(10_000)));
  }

  public boolean matches(String candidate) {
    return value.equals(candidate);
  }
}
