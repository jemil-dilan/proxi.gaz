/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * The single "can this offer be sold now?" rule (US-1.2.3, ADR 0012). Nearby search, quote, order
 * creation and fallback all use it, in Java or through its SQL twin {@code AvailabilitySql}; the
 * two are kept equal by {@code AvailabilitySqlDataTest}. Change both together.
 *
 * <p>Evaluated at query time against a caller-supplied {@code now}: no job ever expires an offer.
 * Removed offers never reach the rule (repositories do not load them).
 */
public record Availability(
    boolean vendorActive,
    boolean vendorOpenNow,
    boolean offerAvailable,
    @Nullable Instant availableUntil) {

  public static Availability of(Vendor vendor, VendorOffer vendorOffer) {
    var offer = vendorOffer.terms();
    return new Availability(
        vendor.isActive(), vendor.isOpenNow(), offer.available(), offer.availableUntil());
  }

  /** Strictly after: an offer whose end is exactly {@code now} is already off. */
  public boolean isCurrentlyAvailable(Instant now) {
    return vendorActive
        && vendorOpenNow
        && offerAvailable
        && availableUntil != null
        && availableUntil.isAfter(now);
  }
}
