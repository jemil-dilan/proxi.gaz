/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Order aggregate root created with its initial active slot and price snapshot. */
public record Order(
    OrderId id,
    PublicOrderReference publicRef,
    TrackingTokenHash trackingTokenHash,
    PhoneNumber clientPhone,
    @Nullable GeoPoint clientLocation,
    @Nullable String clientLandmark,
    boolean hasEmptyBottle,
    boolean isPickup,
    OrderStatus status,
    VendorId requestedVendorId,
    VendorOfferId requestedVendorOfferId,
    BrandId brandId,
    BottleSize size,
    Money unitPrice,
    Money deliveryFee,
    Money quotedTotal,
    ConfirmationCode confirmationCode,
    int activeSlot,
    Instant createdAt,
    int version) {

  /**
   * {@code activeSlot} is 1 or 2 while the order occupies one of the client's two active slots; it
   * is 0 once the slot was freed (order cancelled or handed over), so lifecycle reads can rebuild
   * the aggregate.
   */
  public Order {
    if (id == null
        || publicRef == null
        || trackingTokenHash == null
        || clientPhone == null
        || status == null
        || requestedVendorId == null
        || requestedVendorOfferId == null
        || brandId == null
        || size == null
        || unitPrice == null
        || deliveryFee == null
        || quotedTotal == null
        || confirmationCode == null
        || createdAt == null) {
      throw new InvalidDomainValueException("order fields must not be null");
    }
    if (!isPickup
        && (clientLocation == null || clientLandmark == null || clientLandmark.isBlank())) {
      throw new InvalidDomainValueException("delivery orders require a location and landmark");
    }
    if (activeSlot < 0 || activeSlot > 2) {
      throw new InvalidDomainValueException("active order slot must be 0 (freed), 1 or 2");
    }
    if (version < 0) {
      throw new InvalidDomainValueException("order version must be non-negative");
    }
    if (!unitPrice.add(deliveryFee).equals(quotedTotal)) {
      throw new InvalidDomainValueException("quoted total must equal unit price plus delivery fee");
    }
  }
}
