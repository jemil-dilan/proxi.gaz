/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;
import cm.jemil.proxi.gaz.domain.pricing.PriceBreakdown;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.time.Instant;

/** The price changed after the client requested a quote; no order has been written. */
public class PriceChangedException extends DomainException {

  private final VendorOfferId brandLinkId;
  private final boolean hasEmptyBottle;
  private final boolean isPickup;
  private final PriceBreakdown currentQuote;
  private final Instant quotedAt;

  public PriceChangedException(
      VendorOfferId brandLinkId,
      boolean hasEmptyBottle,
      boolean isPickup,
      PriceBreakdown currentQuote,
      Instant quotedAt) {
    super(
        ErrorCodes.PROXIGAZ_409_011, "the price changed; review the current quote before ordering");
    this.brandLinkId = brandLinkId;
    this.hasEmptyBottle = hasEmptyBottle;
    this.isPickup = isPickup;
    this.currentQuote = currentQuote;
    this.quotedAt = quotedAt;
  }

  public VendorOfferId brandLinkId() {
    return brandLinkId;
  }

  public boolean hasEmptyBottle() {
    return hasEmptyBottle;
  }

  public boolean isPickup() {
    return isPickup;
  }

  public PriceBreakdown currentQuote() {
    return currentQuote;
  }

  public Instant quotedAt() {
    return quotedAt;
  }
}
