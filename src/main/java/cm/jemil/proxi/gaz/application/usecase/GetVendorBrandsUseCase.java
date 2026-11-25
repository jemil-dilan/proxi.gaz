/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetVendorBrandsUseCase {
  private final VendorRepository vendorRepository;
  private final VendorBrandRepository vendorBrandRepository;

  /** The vendor's current offers; an unknown vendor is a 404, not an empty list. */
  public List<VendorBrandDetails> execute(VendorId vendorId) {
    vendorRepository.findById(vendorId);
    return vendorBrandRepository.findCurrentByVendor(vendorId);
  }
}
