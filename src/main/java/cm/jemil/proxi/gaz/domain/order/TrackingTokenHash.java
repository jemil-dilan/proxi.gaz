/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;

/** Persisted digest of a one-time raw tracking token. */
public record TrackingTokenHash(String value) {

  public TrackingTokenHash {
    if (value == null || !value.matches("[a-f0-9]{64}")) {
      throw new InvalidDomainValueException("tracking token hash must be a SHA-256 hex digest");
    }
  }

  public static TrackingTokenHash from(String value) {
    return new TrackingTokenHash(value);
  }
}
