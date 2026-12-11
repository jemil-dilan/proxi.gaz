/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import java.time.Duration;

public interface Configurations {
  Duration accessTokenTtl();

  String secret();

  boolean bootstrapEnabled();

  String bootstrapEmail();

  String bootstrapPassword();

  int searchRadiusMeters();

  int searchRadiusMaxMeters();

  /** Public nearby searches allowed per client IP and minute. */
  int nearbyRateLimitPerMinute();

  long orderOfferTtlSeconds();

  int orderCreateRateLimitPerIpPerHour();

  int orderCreateRateLimitPerPhonePerHour();
}
