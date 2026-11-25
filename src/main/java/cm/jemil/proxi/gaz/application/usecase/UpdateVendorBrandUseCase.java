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
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BrandNotUsableException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandNotFoundException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandOffer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UpdateVendorBrandUseCase {
  private final VendorRepository vendorRepository;
  private final BrandRepository brandRepository;
  private final VendorBrandRepository vendorBrandRepository;
  private final AuditLogPort auditLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /**
   * Replaces a current offer. A brand must be usable only when the offer switches to it: an offer
   * whose brand was deactivated later can still be repriced or switched off.
   */
  public VendorBrandDetails execute(
      UserId adminUserId, VendorId vendorId, VendorBrandId id, VendorBrandOffer offer) {
    return unitOfWork.inTransaction(
        () -> {
          vendorRepository.findById(vendorId);
          var current =
              vendorBrandRepository
                  .findCurrent(vendorId, id)
                  .orElseThrow(VendorBrandNotFoundException::new);
          var previous = current.offer();
          var now = clock.now();
          var updated = current.replace(offer, now);
          var brandChanged = !previous.brandId().equals(offer.brandId());
          var brand =
              brandChanged
                  ? AddVendorBrandUseCase.usableBrand(brandRepository, offer.brandId())
                  : brandRepository
                      .findById(offer.brandId())
                      .orElseThrow(BrandNotUsableException::new);
          if ((brandChanged || !previous.size().equals(offer.size()))
              && vendorBrandRepository.existsOffer(vendorId, offer.brandId(), offer.size(), id)) {
            throw new VendorBrandAlreadyExistsException();
          }
          vendorBrandRepository.update(updated);
          auditLog.record(
              AuditEntry.vendorBrand(
                  adminUserId,
                  AuditAction.VENDOR_BRAND_UPDATED,
                  id.value(),
                  AuditMetadata.vendorBrandUpdated(
                      vendorId.value(),
                      previous.changesTo(offer),
                      previous.priceWithExchange().amountFcfa(),
                      previous.priceWithoutExchange().amountFcfa(),
                      offer.priceWithExchange().amountFcfa(),
                      offer.priceWithoutExchange().amountFcfa()),
                  CreatedAt.from(now)));
          return new VendorBrandDetails(updated, brand.name());
        });
  }
}
