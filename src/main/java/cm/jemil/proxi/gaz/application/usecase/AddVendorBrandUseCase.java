/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.AuditLogPort;
import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BrandNotUsableException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandOffer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AddVendorBrandUseCase {
  private final VendorRepository vendorRepository;
  private final BrandRepository brandRepository;
  private final VendorBrandRepository vendorBrandRepository;
  private final AuditLogPort auditLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /**
   * Adds an offer of an active catalogue brand. Inactive vendors may still be edited; the vendor
   * must exist and must not already sell this brand and size.
   */
  public VendorBrandDetails execute(UserId adminUserId, VendorId vendorId, VendorBrandOffer offer) {
    var now = clock.now();
    var vendorBrand = VendorBrand.create(vendorId, offer, now);
    return unitOfWork.inTransaction(
        () -> {
          vendorRepository.findById(vendorId);
          var brand = usableBrand(brandRepository, offer.brandId());
          if (vendorBrandRepository.existsOffer(vendorId, offer.brandId(), offer.size(), null)) {
            throw new VendorBrandAlreadyExistsException();
          }
          vendorBrandRepository.insert(vendorBrand);
          auditLog.record(
              AuditEntry.vendorBrand(
                  adminUserId,
                  AuditAction.VENDOR_BRAND_ADDED,
                  vendorBrand.id().value(),
                  AuditMetadata.vendorBrandAdded(
                      vendorId.value(),
                      offer.brandId().value(),
                      offer.size().plain(),
                      offer.priceWithExchange().amountFcfa(),
                      offer.priceWithoutExchange().amountFcfa(),
                      offer.available()),
                  vendorBrand.createdAt()));
          return new VendorBrandDetails(vendorBrand, brand.name());
        });
  }

  /** A brand a vendor may start selling: in the catalogue and active. */
  static Brand usableBrand(BrandRepository brandRepository, BrandId brandId) {
    return brandRepository
        .findById(brandId)
        .filter(Brand::active)
        .orElseThrow(BrandNotUsableException::new);
  }
}
