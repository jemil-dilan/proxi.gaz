/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import org.jspecify.annotations.Nullable;

/**
 * Criteria of a nearby search. The radius is already capped by the caller (PXG-021); the limit
 * counts vendors, not offers.
 */
public record NearbySearch(
    GeoPoint centre,
    int radiusMeters,
    @Nullable BrandId brandId,
    @Nullable BottleSize size,
    int limit) {

  public NearbySearch {
    if (centre == null) {
      throw new InvalidDomainValueException("nearby search centre must not be null");
    }
    if (radiusMeters < 1) {
      throw new InvalidDomainValueException("nearby search radius must be at least 1 metre");
    }
    if (limit < 1) {
      throw new InvalidDomainValueException("nearby search limit must be at least 1");
    }
  }
}
