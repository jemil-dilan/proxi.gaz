/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.pricing.PriceBreakdown;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.time.Instant;

/** Initial offer snapshot associated with a newly created order. */
public record OrderOffer(
    OrderOfferId id,
    OrderId orderId,
    VendorId vendorId,
    VendorOfferId vendorOfferId,
    OfferStatus status,
    int attemptNo,
    PriceBreakdown priceSnapshot,
    Instant createdAt,
    Instant expiresAt) {

  public OrderOffer {
    if (id == null
        || orderId == null
        || vendorId == null
        || vendorOfferId == null
        || status == null
        || priceSnapshot == null
        || createdAt == null
        || expiresAt == null) {
      throw new InvalidDomainValueException("order offer fields must not be null");
    }
    if (attemptNo < 1 || attemptNo > 3) {
      throw new InvalidDomainValueException("offer attempt number must be between 1 and 3");
    }
    if (!expiresAt.isAfter(createdAt)) {
      throw new InvalidDomainValueException("offer expiry must be after creation");
    }
  }
}
