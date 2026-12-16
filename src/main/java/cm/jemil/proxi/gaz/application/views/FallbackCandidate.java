/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One vendor that could receive a fallback offer for an order (ADR 0004): its current prices for
 * the order's brand and bottle size, its delivery fee, its distance from the client, and its
 * reliability score. The application layer computes the quote (exchange situation), applies the
 * price rule (ADR 0003) and ranks.
 */
public record FallbackCandidate(
    VendorId vendorId,
    UUID vendorBrandId,
    Money priceWithExchange,
    Money priceWithoutExchange,
    @Nullable String deliveryFeeType,
    @Nullable Money deliveryFeeAmount,
    double distanceMeters,
    @Nullable Integer reliabilityScore) {}
