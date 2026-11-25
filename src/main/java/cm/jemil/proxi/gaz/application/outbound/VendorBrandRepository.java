/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BottleSize;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Persistence port for vendor brand offers. "Current" offers are the ones not removed: a removed
 * offer is kept for history but never returned.
 */
public interface VendorBrandRepository {

  /**
   * Stores a new offer in the caller's transaction.
   *
   * @throws cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandAlreadyExistsException when the vendor
   *     already has a current offer for the same brand and size (e.g. a concurrent add)
   */
  void insert(VendorBrand vendorBrand);

  /**
   * Replaces a current offer in the caller's transaction.
   *
   * @throws cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandAlreadyExistsException as {@link
   *     #insert}
   */
  void update(VendorBrand vendorBrand);

  /** Whether the vendor has a current offer for this brand and size, other than {@code except}. */
  boolean existsOffer(
      VendorId vendorId, BrandId brandId, BottleSize size, @Nullable VendorBrandId except);

  /** The vendor's current offer with this id; empty for another vendor's or a removed offer. */
  Optional<VendorBrand> findCurrent(VendorId vendorId, VendorBrandId id);

  /** Soft delete: the offer becomes unavailable and is no longer current. */
  void remove(VendorBrand vendorBrand, Instant removedAt);

  /** The vendor's current offers, sorted by brand name ignoring case, then size. */
  List<VendorBrandDetails> findCurrentByVendor(VendorId vendorId);
}
