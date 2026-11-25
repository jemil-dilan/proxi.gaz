/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.time.Instant;

/**
 * A vendor's offer of one catalogue brand and bottle size (PXG-016). Removal is soft and handled by
 * the repository: a removed offer is never loaded again.
 */
public record VendorBrand(
    VendorBrandId id,
    VendorId vendorId,
    VendorBrandOffer offer,
    CreatedAt createdAt,
    Instant updatedAt) {

  public VendorBrand {
    if (id == null || vendorId == null || offer == null || createdAt == null || updatedAt == null) {
      throw new InvalidDomainValueException("vendor brand fields must not be null");
    }
  }

  public static VendorBrand create(VendorId vendorId, VendorBrandOffer offer, Instant now) {
    offer.requireSellableAt(now);
    return new VendorBrand(VendorBrandId.generate(), vendorId, offer, CreatedAt.from(now), now);
  }

  /** Full replacement of the offer; identity, vendor and creation time are kept. */
  public VendorBrand replace(VendorBrandOffer newOffer, Instant now) {
    newOffer.requireSellableAt(now);
    return new VendorBrand(id, vendorId, newOffer, createdAt, now);
  }
}
