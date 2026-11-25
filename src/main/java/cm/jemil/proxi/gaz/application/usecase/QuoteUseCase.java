/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.RateLimitedException;
import cm.jemil.proxi.gaz.domain.pricing.PriceCalculator;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendoroffer.Availability;
import cm.jemil.proxi.gaz.domain.vendoroffer.BrandUnavailableException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

/** Public price of one offer before ordering (US-1.3.2, PXG-067). Reads only; stores nothing. */
@RequiredArgsConstructor
public class QuoteUseCase {

  private static final int RATE_WINDOW_SECONDS = 60;

  private final VendorOfferRepository vendorOfferRepository;
  private final VendorRepository vendorRepository;
  private final Configurations configurations;
  private final RateLimiter rateLimiter;
  private final Clock clock;

  public Response execute(Query query) {
    var key = "quote:" + query.clientIp();
    if (!rateLimiter.allow(key, configurations.nearbyRateLimitPerMinute(), RATE_WINDOW_SECONDS)) {
      throw new RateLimitedException(rateLimiter.getRetryAfterSeconds(key));
    }
    var offer = vendorOfferRepository.findCurrentById(query.brandLinkId());
    var vendor = vendorRepository.findById(offer.vendorId());
    var now = clock.now();
    if (!Availability.of(vendor, offer).isCurrentlyAvailable(now)) {
      throw new BrandUnavailableException();
    }
    var price =
        PriceCalculator.quote(
            offer.terms(),
            vendor.getDeliveryFeeType(),
            vendor.getDeliveryFeeAmount(),
            query.hasEmptyBottle(),
            query.isPickup());
    return new Response(
        query.brandLinkId(),
        query.hasEmptyBottle(),
        query.isPickup(),
        price.unitPrice(),
        price.deliveryFee(),
        price.total(),
        now);
  }

  /** {@code clientIp} is the connection address; never a client-supplied header (ADR 0017). */
  public record Query(
      String clientIp, VendorOfferId brandLinkId, boolean hasEmptyBottle, boolean isPickup) {}

  public record Response(
      VendorOfferId brandLinkId,
      boolean hasEmptyBottle,
      boolean isPickup,
      Money unitPrice,
      Money deliveryFee,
      Money total,
      Instant quotedAt) {}
}
