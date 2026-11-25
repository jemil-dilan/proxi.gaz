/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import java.util.HashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
class JpaVendorActivityLogRepository implements VendorActivityLogPort {

  private final VendorActivityLogSpringRepository springRepository;

  /** MANDATORY: an activity row is only ever written as part of the vendor's change. */
  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void record(VendorActivityEntry entry) {
    var row = new VendorActivityLogJpa();
    row.setId(entry.id());
    row.setVendorId(entry.vendorId().value());
    row.setAction(entry.action().name());
    row.setTargetId(entry.targetId());
    row.setMetadata(new HashMap<>(entry.metadata().values()));
    row.setCreatedAt(entry.createdAt().value());
    springRepository.save(row);
  }
}
