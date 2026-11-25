/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.GeoQueryPort;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import cm.jemil.proxi.gaz.application.views.NearbySearch;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.domain.RateLimitedException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.SearchRadiusPolicy;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/** Public "gas near me" search (US-1.3.1, PXG-066). */
@RequiredArgsConstructor
public class FindNearbyVendorsUseCase {

  /** Vendors per response (sprint plan). */
  static final int MAX_VENDORS = 30;

  private static final int RATE_WINDOW_SECONDS = 60;

  private final GeoQueryPort geoQueryPort;
  private final BrandRepository brandRepository;
  private final Configurations configurations;
  private final RateLimiter rateLimiter;
  private final Clock clock;

  /**
   * An unknown or inactive brand gives an empty result rather than an error: the public endpoint
   * says nothing about the catalogue beyond what it returns.
   */
  public Response execute(Query query) {
    var key = "nearby:" + query.clientIp();
    if (!rateLimiter.allow(key, configurations.nearbyRateLimitPerMinute(), RATE_WINDOW_SECONDS)) {
      throw new RateLimitedException(rateLimiter.getRetryAfterSeconds(key));
    }
    var searchRadiusPolicy =
        new SearchRadiusPolicy(
            configurations.searchRadiusMeters(), configurations.searchRadiusMaxMeters());
    var radius = searchRadiusPolicy.apply(query.radiusMeters());
    var size = query.sizeKg() == null ? null : BottleSize.of(query.sizeKg());
    BrandId brandId = null;
    if (query.brandName() != null) {
      var brand = brandRepository.findByName(BrandName.from(query.brandName()), true);
      if (brand.isEmpty()) {
        return new Response(radius, List.of());
      }
      brandId = brand.get().id();
    }
    var search = new NearbySearch(query.centre(), radius, brandId, size, MAX_VENDORS);
    return new Response(radius, geoQueryPort.findNearby(search, clock.now()));
  }

  /** {@code clientIp} is the connection address; never a client-supplied header (ADR 0017). */
  public record Query(
      String clientIp,
      GeoPoint centre,
      @Nullable String brandName,
      @Nullable BigDecimal sizeKg,
      @Nullable Integer radiusMeters) {}

  /** {@code radiusMeters} is the radius actually used, returned to the client (AC2). */
  public record Response(int radiusMeters, List<NearbyVendor> vendors) {}
}
