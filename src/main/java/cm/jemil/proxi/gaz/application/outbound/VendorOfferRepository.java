/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Persistence port for vendor offers. "Current" offers are the ones not removed: a removed offer is
 * kept for history but never returned.
 */
public interface VendorOfferRepository {

  /**
   * Stores a new offer in the caller's transaction.
   *
   * @throws cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferAlreadyExistsException when the vendor
   *     already has a current offer for the same brand and size (e.g. a concurrent add)
   */
  void insert(VendorOffer vendorOffer);

  /**
   * Replaces a current offer in the caller's transaction.
   *
   * @throws cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferAlreadyExistsException as {@link
   *     #insert}
   */
  void update(VendorOffer vendorOffer);

  /** Whether the vendor has a current offer for this brand and size, other than {@code except}. */
  boolean existsOffer(
      VendorId vendorId, BrandId brandId, BottleSize size, @Nullable VendorOfferId except);

  /**
   * The vendor's current offer with this id.
   *
   * @throws cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferNotFoundException for another vendor's
   *     offer or a removed one
   */
  VendorOffer findCurrent(VendorId vendorId, VendorOfferId id);

  /**
   * A current offer by id alone, for public callers that only know the offer (quote, PXG-067).
   *
   * @throws cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferNotFoundException for an unknown or
   *     removed offer
   */
  VendorOffer findCurrentById(VendorOfferId id);

  /** Persists a soft delete; the offer must already be {@link VendorOffer#remove removed}. */
  void remove(VendorOffer vendorOffer);

  /** The vendor's current offers, sorted by brand name ignoring case, then size. */
  List<VendorOfferView1> findCurrentByVendor(VendorId vendorId);
}
