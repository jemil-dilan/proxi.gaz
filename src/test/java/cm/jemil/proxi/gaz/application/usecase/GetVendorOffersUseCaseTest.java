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

import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;

class GetVendorOffersUseCaseTest {

  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final VendorOfferRepository vendorOfferRepository = mock(VendorOfferRepository.class);
  private final GetVendorOffersUseCase useCase =
      new GetVendorOffersUseCase(vendorRepository, vendorOfferRepository);

  @Test
  void execute_shouldReturnTheVendorsCurrentOffers() {
    var vendor = VendorId.generate();
    Vendor mockedVendor = mock(Vendor.class);
    when(vendorRepository.findById(vendor)).thenReturn(mockedVendor);
    var offers = List.of(mock(VendorOfferView1.class));
    when(vendorOfferRepository.findCurrentByVendor(vendor)).thenReturn(offers);

    assertThat(useCase.execute(vendor)).isEqualTo(offers);
  }

  @Test
  void execute_shouldReturn404ForAnUnknownVendorRatherThanAnEmptyList() {
    var unknown = VendorId.generate();
    when(vendorRepository.findById(unknown)).thenThrow(new VendorNotFoundException());

    assertThatThrownBy(() -> useCase.execute(unknown)).isInstanceOf(VendorNotFoundException.class);
    verifyNoInteractions(vendorOfferRepository);
  }
}
