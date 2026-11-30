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
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UpdateVendorOfferUseCase {
  private final VendorRepository vendorRepository;
  private final BrandRepository brandRepository;
  private final VendorOfferRepository vendorOfferRepository;
  private final AuditLogPort auditLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /**
   * Replaces a current offer. A brand must be usable only when the offer switches to it: an offer
   * whose brand was deactivated later can still be repriced or switched off.
   */
  public void execute(UserId adminUserId, VendorId vendorId, VendorOfferId id, OfferTerms offer) {
    unitOfWork.inTransaction(
        () -> {
          vendorRepository.findById(vendorId);
          var current = vendorOfferRepository.findCurrent(vendorId, id);
          var previous = current.terms();
          var now = clock.now();
          current.replace(offer, now);
          var brandChanged = !previous.brandId().equals(offer.brandId());
          if (brandChanged) {
            AddVendorOfferUseCase.requireUsableBrand(brandRepository, offer.brandId());
          }
          if ((brandChanged || !previous.size().equals(offer.size()))
              && vendorOfferRepository.existsOffer(vendorId, offer.brandId(), offer.size(), id)) {
            throw new VendorOfferAlreadyExistsException();
          }
          vendorOfferRepository.update(current);
          auditLog.record(
              AuditEntry.vendorBrand(
                  adminUserId,
                  AuditAction.VENDOR_BRAND_UPDATED,
                  id.value(),
                  AuditMetadata.vendorBrandUpdated(
                      vendorId.value(),
                      previous.changesTo(offer),
                      previous.priceWithExchange(),
                      previous.priceWithoutExchange(),
                      offer.priceWithExchange(),
                      offer.priceWithoutExchange()),
                  CreatedAt.from(now)));
          return id.value();
        });
  }
}
