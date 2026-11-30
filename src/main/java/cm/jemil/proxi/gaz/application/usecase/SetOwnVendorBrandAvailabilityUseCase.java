/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
public class SetOwnVendorBrandAvailabilityUseCase {
  private final VendorOfferRepository vendorOfferRepository;
  private final VendorActivityLogPort activityLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /**
   * The vendor switches one of its own offers on or off. The vendor id comes from the session; an
   * offer of another vendor is simply not found, so nothing leaks about it.
   */
  public void execute(
      VendorId vendorId, VendorOfferId id, boolean available, @Nullable Instant availableUntil) {
    unitOfWork.inTransaction(
        () -> {
          var current = vendorOfferRepository.findCurrent(vendorId, id);
          var wasAvailable = current.isAvailable();
          var now = clock.now();
          current.switchAvailability(available, availableUntil, now);
          vendorOfferRepository.update(current);
          activityLog.record(
              VendorActivityEntry.availability(
                  vendorId,
                  id.value(),
                  wasAvailable,
                  available,
                  current.terms().availableUntil(),
                  available && availableUntil == null,
                  CreatedAt.from(now)));
          return id.value();
        });
  }
}
