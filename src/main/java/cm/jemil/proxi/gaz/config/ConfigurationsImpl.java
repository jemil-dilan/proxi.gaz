/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.config;

import cm.jemil.proxi.gaz.application.outbound.Configurations;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfigurationsImpl implements Configurations {
  private final Duration accessTokenTtl;
  private final String secret;
  private final boolean bootstrapEnabled;
  private final String bootstrapEmail;
  private final String bootstrapPassword;
  private final int searchRadiusMeters;
  private final int searchRadiusMaxMeters;
  private final int nearbyRateLimitPerMinute;
  private final long orderOfferTtlSeconds;
  private final int orderCreateRateLimitPerIpPerHour;
  private final int orderCreateRateLimitPerPhonePerHour;

  @Override
  public Duration accessTokenTtl() {
    return accessTokenTtl;
  }

  @Override
  public String secret() {
    return secret;
  }

  @Override
  public boolean bootstrapEnabled() {
    return bootstrapEnabled;
  }

  @Override
  public String bootstrapEmail() {
    return bootstrapEmail;
  }

  @Override
  public String bootstrapPassword() {
    return bootstrapPassword;
  }

  @Override
  public int searchRadiusMeters() {
    return searchRadiusMeters;
  }

  @Override
  public int searchRadiusMaxMeters() {
    return searchRadiusMaxMeters;
  }

  @Override
  public int nearbyRateLimitPerMinute() {
    return nearbyRateLimitPerMinute;
  }

  @Override
  public long orderOfferTtlSeconds() {
    return orderOfferTtlSeconds;
  }

  @Override
  public int orderCreateRateLimitPerIpPerHour() {
    return orderCreateRateLimitPerIpPerHour;
  }

  @Override
  public int orderCreateRateLimitPerPhonePerHour() {
    return orderCreateRateLimitPerPhonePerHour;
  }
}
