/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import java.time.Instant;
import java.time.ZoneId;

/**
 * The pilot's business calendar. Douala is UTC+1 all year (no daylight saving), but the rule is
 * written against the zone so it stays right if the service area ever changes.
 */
public final class BusinessDay {

  public static final ZoneId ZONE = ZoneId.of("Africa/Douala");

  private BusinessDay() {}

  /** The next local midnight after {@code now}, as a UTC instant; always after {@code now}. */
  public static Instant endOfDay(Instant now) {
    return now.atZone(ZONE).toLocalDate().plusDays(1).atStartOfDay(ZONE).toInstant();
  }
}
