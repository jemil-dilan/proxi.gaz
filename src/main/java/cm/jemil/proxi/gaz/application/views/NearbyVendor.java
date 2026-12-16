/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A vendor found by a nearby search with its offers that are sellable now and match the filters.
 * Deliberately carries no phone number (D16).
 */
public record NearbyVendor(
    VendorId vendorId,
    String name,
    @Nullable String addressText,
    boolean isStation,
    @Nullable String deliveryFeeType,
    @Nullable Money deliveryFeeAmount,
    double distanceMeters,
    double latitude,
    double longitude,
    List<Offer> offers) {

  public NearbyVendor {
    offers = List.copyOf(offers);
  }

  public record Offer(
      UUID vendorBrandId,
      UUID brandId,
      String brandName,
      BigDecimal sizeKg,
      Price priceWithExchange,
      Price priceWithoutExchange) {}
}
