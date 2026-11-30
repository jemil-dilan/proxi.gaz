/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.AuditLogPort;
import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BrandNotUsableException;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferAlreadyExistsException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AddVendorOfferUseCase {
  private final VendorRepository vendorRepository;
  private final BrandRepository brandRepository;
  private final VendorOfferRepository vendorOfferRepository;
  private final AuditLogPort auditLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /**
   * Adds an offer of an active catalogue brand. Inactive vendors may still be edited; the vendor
   * must exist and must not already sell this brand and size.
   */
  public UUID execute(UserId adminUserId, VendorId vendorId, OfferTerms offer) {
    var now = clock.now();
    var vendorOffer = VendorOffer.create(vendorId, offer, now);
    return unitOfWork.inTransaction(
        () -> {
          vendorRepository.findById(vendorId);
          requireUsableBrand(brandRepository, offer.brandId());
          if (vendorOfferRepository.existsOffer(vendorId, offer.brandId(), offer.size(), null)) {
            throw new VendorOfferAlreadyExistsException();
          }
          vendorOfferRepository.insert(vendorOffer);
          auditLog.record(
              AuditEntry.vendorBrand(
                  adminUserId,
                  AuditAction.VENDOR_BRAND_ADDED,
                  vendorOffer.id().value(),
                  AuditMetadata.vendorBrandAdded(
                      vendorId.value(),
                      offer.brandId().value(),
                      offer.size().plain(),
                      offer.priceWithExchange(),
                      offer.priceWithoutExchange(),
                      offer.available()),
                  vendorOffer.createdAt()));
          return vendorOffer.id().value();
        });
  }

  /** A brand a vendor may sell: in the catalogue and active. */
  static void requireUsableBrand(BrandRepository brandRepository, BrandId brandId) {
    brandRepository
        .findById(brandId)
        .filter(Brand::active)
        .orElseThrow(BrandNotUsableException::new);
  }
}
