/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SetVendorOpenStatusUseCase {
  private final VendorRepository vendorRepository;
  private final VendorActivityLogPort activityLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /** The vendor's one-tap "open now" toggle (ADR 0012); returns the new state. */
  public boolean execute(VendorId vendorId, boolean openNow) {
    return unitOfWork.inTransaction(
        () -> {
          var vendor = vendorRepository.findById(vendorId);
          var previous = vendor.isOpenNow();
          vendor.changeOpenStatus(openNow);
          vendorRepository.update(vendor);
          activityLog.record(
              VendorActivityEntry.openStatus(
                  vendorId, previous, openNow, CreatedAt.from(clock.now())));
          return openNow;
        });
  }
}
