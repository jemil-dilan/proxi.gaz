/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.AuditLogPort;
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
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RemoveVendorOfferUseCase {
  private final VendorRepository vendorRepository;
  private final VendorOfferRepository vendorOfferRepository;
  private final AuditLogPort auditLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /** Soft-deletes a current offer; the row is kept for history and order references. */
  public void execute(UserId adminUserId, VendorId vendorId, VendorOfferId id) {
    unitOfWork.inTransaction(
        () -> {
          vendorRepository.findById(vendorId);
          var current = vendorOfferRepository.findCurrent(vendorId, id);
          var now = clock.now();
          current.remove(now);
          vendorOfferRepository.remove(current);
          var offer = current.terms();
          auditLog.record(
              AuditEntry.vendorBrand(
                  adminUserId,
                  AuditAction.VENDOR_BRAND_REMOVED,
                  id.value(),
                  AuditMetadata.vendorBrandRemoved(
                      vendorId.value(), offer.brandId().value(), offer.size().plain()),
                  CreatedAt.from(now)));
          return id.value();
        });
  }
}
