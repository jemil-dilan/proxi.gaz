/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import cm.jemil.proxi.gaz.domain.vendorbrand.BrandNotUsableException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandNotFoundException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
public class SetOwnVendorBrandAvailabilityUseCase {
  private final BrandRepository brandRepository;
  private final VendorBrandRepository vendorBrandRepository;
  private final VendorActivityLogPort activityLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  /**
   * The vendor switches one of its own offers on or off. The vendor id comes from the session; an
   * offer of another vendor is simply not found, so nothing leaks about it.
   */
  public VendorBrandDetails execute(
      VendorId vendorId, VendorBrandId id, boolean available, @Nullable Instant availableUntil) {
    return unitOfWork.inTransaction(
        () -> {
          var current =
              vendorBrandRepository
                  .findCurrent(vendorId, id)
                  .orElseThrow(VendorBrandNotFoundException::new);
          var now = clock.now();
          var updated = current.switchAvailability(available, availableUntil, now);
          var brand =
              brandRepository
                  .findById(current.offer().brandId())
                  .orElseThrow(BrandNotUsableException::new);
          vendorBrandRepository.update(updated);
          activityLog.record(
              VendorActivityEntry.availability(
                  vendorId,
                  id.value(),
                  current.offer().available(),
                  available,
                  updated.offer().availableUntil(),
                  available && availableUntil == null,
                  CreatedAt.from(now)));
          return new VendorBrandDetails(updated, brand.name());
        });
  }
}
