/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.usecase.FindNearbyVendorsUseCase;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.MoneyDTO;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

class DiscoveryControllerTest {

  private final FindNearbyVendorsUseCase useCase = mock(FindNearbyVendorsUseCase.class);
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final DiscoveryController controller = new DiscoveryController(useCase, request);

  private static final NearbyVendor VENDOR =
      new NearbyVendor(
          VendorId.generate(),
          "Depot Akwa",
          "Rue Joss",
          false,
          "flat",
          Money.fcfa(500),
          1234.56,
          List.of(
              new NearbyVendor.Offer(
                  UUID.randomUUID(),
                  UUID.randomUUID(),
                  "Tradex",
                  new BigDecimal("12.50"),
                  Price.fcfa(6500),
                  Price.fcfa(25000))));

  @Test
  void findNearbyVendors_shouldMapTheResultWithoutPhoneOrCatalogueIdsAndForbidCaching() {
    request.setRemoteAddr("198.51.100.7");
    when(useCase.execute(any()))
        .thenReturn(new FindNearbyVendorsUseCase.Result(6000, List.of(VENDOR)));

    var response = controller.findNearbyVendors(4.05, 9.70, "Tradex", new BigDecimal("12.5"), 6000);

    assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
    var body = response.getBody();
    assertThat(body.getRadiusMeters()).isEqualTo(6000);
    var vendor = body.getVendors().getFirst();
    assertThat(vendor.getVendorId()).isEqualTo(VENDOR.vendorId().value());
    assertThat(vendor.getDistanceMeters()).isEqualTo(1235);
    assertThat(vendor.getRatingAverage()).isNull();
    assertThat(vendor.getRatingCount()).isZero();
    var brand = vendor.getBrands().getFirst();
    assertThat(brand.getBrandLinkId()).isEqualTo(VENDOR.offers().getFirst().vendorBrandId());
    assertThat(brand.getSizeKg()).isEqualByComparingTo("12.5");
    assertThat(brand.getPriceWithExchange().getValue()).isEqualByComparingTo("6500");
    assertThat(brand.getPriceWithExchange().getCurrency()).isEqualTo(MoneyDTO.CurrencyEnum.XAF);
    assertThat(vendor.getDeliveryFeeAmount().getValue()).isEqualByComparingTo("500");
    var json = JsonMapper.builder().build().writeValueAsString(body);
    assertThat(json).doesNotContain("phone").doesNotContain("brandId\"");
  }

  @Test
  void findNearbyVendors_shouldPassTheConnectionAddressNotAForwardedHeader() {
    request.setRemoteAddr("198.51.100.7");
    request.addHeader("X-Forwarded-For", "203.0.113.9");
    when(useCase.execute(any())).thenReturn(new FindNearbyVendorsUseCase.Result(5000, List.of()));

    controller.findNearbyVendors(4.05, 9.70, null, null, null);

    var captor = ArgumentCaptor.forClass(FindNearbyVendorsUseCase.Query.class);
    org.mockito.Mockito.verify(useCase).execute(captor.capture());
    assertThat(captor.getValue().clientIp()).isEqualTo("198.51.100.7");
    assertThat(captor.getValue().centre()).isEqualTo(GeoPoint.of(4.05, 9.70));
    assertThat(captor.getValue().radiusMeters()).isNull();
  }
}
