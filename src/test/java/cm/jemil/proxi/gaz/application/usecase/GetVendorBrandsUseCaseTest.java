/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorNotFoundException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import java.util.List;
import org.junit.jupiter.api.Test;

class GetVendorBrandsUseCaseTest {

  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final VendorBrandRepository vendorBrandRepository = mock(VendorBrandRepository.class);
  private final GetVendorBrandsUseCase useCase =
      new GetVendorBrandsUseCase(vendorRepository, vendorBrandRepository);

  @Test
  void execute_shouldReturnTheVendorsCurrentOffers() {
    var vendor = VendorId.generate();
    when(vendorRepository.findById(vendor)).thenReturn(mock(Vendor.class));
    var offers = List.of(mock(VendorBrandDetails.class));
    when(vendorBrandRepository.findCurrentByVendor(vendor)).thenReturn(offers);

    assertThat(useCase.execute(vendor)).isEqualTo(offers);
  }

  @Test
  void execute_shouldReturn404ForAnUnknownVendorRatherThanAnEmptyList() {
    var unknown = VendorId.generate();
    when(vendorRepository.findById(unknown)).thenThrow(new VendorNotFoundException());

    assertThatThrownBy(() -> useCase.execute(unknown)).isInstanceOf(VendorNotFoundException.class);
    verifyNoInteractions(vendorBrandRepository);
  }
}
