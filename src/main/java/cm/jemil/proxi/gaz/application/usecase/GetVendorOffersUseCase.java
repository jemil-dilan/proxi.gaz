/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetVendorOffersUseCase {
  private final VendorRepository vendorRepository;
  private final VendorOfferRepository vendorOfferRepository;

  /** The vendor's current offers; an unknown vendor is a 404, not an empty list. */
  public List<VendorOfferView1> execute(VendorId vendorId) {
    vendorRepository.findById(vendorId);
    return vendorOfferRepository.findCurrentByVendor(vendorId);
  }
}
