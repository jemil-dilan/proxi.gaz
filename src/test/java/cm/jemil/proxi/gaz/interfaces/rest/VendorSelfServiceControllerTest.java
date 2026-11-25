/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.usecase.GetVendorBrandsUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetOwnVendorBrandAvailabilityUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorOpenStatusUseCase;
import cm.jemil.proxi.gaz.config.VendorPrincipal;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.InvalidVendorSessionException;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BottleSize;
import cm.jemil.proxi.gaz.domain.vendorbrand.Price;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandOffer;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandAvailabilityDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOpenStatusDTO;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class VendorSelfServiceControllerTest {

  private static final VendorId VENDOR = VendorId.generate();
  private static final Instant UNTIL = Instant.parse("2026-11-25T23:00:00Z");

  private final GetVendorBrandsUseCase getUseCase = mock(GetVendorBrandsUseCase.class);
  private final SetOwnVendorBrandAvailabilityUseCase availabilityUseCase =
      mock(SetOwnVendorBrandAvailabilityUseCase.class);
  private final SetVendorOpenStatusUseCase openStatusUseCase =
      mock(SetVendorOpenStatusUseCase.class);
  private final VendorSelfServiceController controller =
      new VendorSelfServiceController(
          new RestMapperImpl(), getUseCase, availabilityUseCase, openStatusUseCase);

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  private static void authenticateVendor() {
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                new VendorPrincipal(VENDOR.value()),
                null,
                List.of(new SimpleGrantedAuthority("vendor"))));
  }

  private static VendorBrandDetails details(boolean available, Instant until) {
    var offer =
        new VendorBrandOffer(
            BrandId.generate(),
            BottleSize.of(BigDecimal.TEN),
            Price.fcfa(5000),
            Price.fcfa(20000),
            available,
            until);
    var link =
        new VendorBrand(
            VendorBrandId.generate(),
            VENDOR,
            offer,
            CreatedAt.from(Instant.parse("2026-11-25T08:00:00Z")),
            Instant.parse("2026-11-25T09:00:00Z"));
    return new VendorBrandDetails(link, BrandName.from("Tradex"));
  }

  @Test
  void listOwnVendorBrands_shouldListTheSessionVendorsOffers() {
    authenticateVendor();
    when(getUseCase.execute(VENDOR)).thenReturn(List.of(details(false, null)));

    var response = controller.listOwnVendorBrands();

    assertThat(response.getBody()).extracting("brandName").containsExactly("Tradex");
  }

  @Test
  void setOwnVendorBrandAvailability_shouldPassTheSessionVendorAndAMissingEndAsNull() {
    authenticateVendor();
    var id = VendorBrandId.generate();
    when(availabilityUseCase.execute(VENDOR, id, true, null)).thenReturn(details(true, UNTIL));
    var request = new VendorBrandAvailabilityDTO(true);

    var response = controller.setOwnVendorBrandAvailability(id.value(), request);

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().getAvailableUntil())
        .isEqualTo(LocalDateTime.parse("2026-11-25T23:00:00"));
  }

  @Test
  void setOwnVendorBrandAvailability_shouldReadAnExplicitEndAsUtc() {
    authenticateVendor();
    var id = VendorBrandId.generate();
    when(availabilityUseCase.execute(VENDOR, id, true, UNTIL)).thenReturn(details(true, UNTIL));
    var request = new VendorBrandAvailabilityDTO(true);
    request.setAvailableUntil(LocalDateTime.parse("2026-11-25T23:00:00"));

    var response = controller.setOwnVendorBrandAvailability(id.value(), request);

    assertThat(response.getBody().getIsAvailable()).isTrue();
  }

  @Test
  void setVendorOpenStatus_shouldToggleTheSessionVendor() {
    authenticateVendor();
    when(openStatusUseCase.execute(VENDOR, true)).thenReturn(true);

    var response = controller.setVendorOpenStatus(new VendorOpenStatusDTO(true));

    assertThat(response.getBody().getIsOpenNow()).isTrue();
  }

  @Test
  void everyOperation_shouldRefuseARequestWithoutAVendorSession() {
    var request = new VendorOpenStatusDTO(true);

    assertThatThrownBy(() -> controller.setVendorOpenStatus(request))
        .isInstanceOf(InvalidVendorSessionException.class);
    assertThatThrownBy(controller::listOwnVendorBrands)
        .isInstanceOf(InvalidVendorSessionException.class);
    verifyNoInteractions(openStatusUseCase, getUseCase);
  }
}
