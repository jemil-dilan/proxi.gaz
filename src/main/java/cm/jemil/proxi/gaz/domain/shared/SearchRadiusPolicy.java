/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import org.jspecify.annotations.Nullable;

/**
 * Which nearby search radius applies (US-1.3.1 AC2): the default when none is asked, otherwise the
 * asked radius capped at the maximum. Both bounds come from configuration (ADR 0020); an invalid
 * pair stops the application at startup.
 */
public record SearchRadiusPolicy(int defaultMeters, int maxMeters) {

  public SearchRadiusPolicy {
    if (defaultMeters < 1 || maxMeters < defaultMeters) {
      throw new InvalidDomainValueException(
          "PROXIGAZ_SEARCH_RADIUS_METERS must be at least 1 and"
              + " PROXIGAZ_SEARCH_RADIUS_MAX_METERS at least as large");
    }
  }

  /** The radius the search uses; the caller returns it to the client as the applied radius. */
  public int apply(@Nullable Integer requestedMeters) {
    if (requestedMeters == null) {
      return defaultMeters;
    }
    if (requestedMeters < 1) {
      throw new InvalidDomainValueException("search radius must be at least 1 metre");
    }
    return Math.min(requestedMeters, maxMeters);
  }
}
