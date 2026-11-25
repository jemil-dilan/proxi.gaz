/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import cm.jemil.proxi.gaz.application.views.NearbySearch;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import java.time.Instant;
import java.util.List;

/**
 * Geographic queries. Implementations MUST use PostGIS on {@code geography} (distances in metres)
 * and rank strictly by distance, ties broken by vendor id.
 */
public interface GeoQueryPort {

  /**
   * Vendors within {@code radiusMeters} (inclusive) of the centre that have at least one offer
   * sellable at {@code now} and matching the brand and size filters, nearest first, at most {@code
   * limit} of them. Each carries only its matching sellable offers, sorted by brand name then size.
   * Availability follows the single rule of PXG-017.
   */
  List<NearbyVendor> findNearby(NearbySearch search, Instant now);
}
