/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.usecase.AddVendorBrandUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorBrandsUseCase;
import cm.jemil.proxi.gaz.application.usecase.RemoveVendorBrandUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorBrandUseCase;
import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BottleSize;
import cm.jemil.proxi.gaz.domain.vendorbrand.Price;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandOffer;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandWriteDTO;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class VendorBrandControllerTest {

  private static final UUID ADMIN = UUID.randomUUID();
  private static final VendorId VENDOR = VendorId.generate();
  private static final BrandId BRAND = BrandId.generate();
  private static final Instant CREATED = Instant.parse("2026-11-25T08:00:00Z");
  private static final Instant UNTIL = Instant.parse("2026-11-25T22:59:59Z");

  private final AddVendorBrandUseCase addUseCase = mock(AddVendorBrandUseCase.class);
  private final GetVendorBrandsUseCase getUseCase = mock(GetVendorBrandsUseCase.class);
  private final UpdateVendorBrandUseCase updateUseCase = mock(UpdateVendorBrandUseCase.class);
  private final RemoveVendorBrandUseCase removeUseCase = mock(RemoveVendorBrandUseCase.class);
  private final VendorBrandController controller =
      new VendorBrandController(
          new RestMapperImpl(), addUseCase, getUseCase, updateUseCase, removeUseCase);

  @BeforeEach
  void authenticate() {
    var jwt =
        Jwt.withTokenValue("token")
            .header("alg", "HS256")
            .subject(ADMIN.toString())
            .claim("scope", "admin")
            .build();
    SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
  }

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  private static VendorBrandOffer offer(int withExchange, int withoutExchange) {
    return new VendorBrandOffer(
        BRAND,
        BottleSize.of(new BigDecimal("12.5")),
        Price.fcfa(withExchange),
        Price.fcfa(withoutExchange),
        true,
        UNTIL);
  }

  private static VendorBrandWriteDTO request(int withExchange, int withoutExchange) {
    var request = new VendorBrandWriteDTO();
    request.setBrandId(BRAND.value());
    request.setSizeKg(new BigDecimal("12.50"));
    request.setPriceWithExchange(withExchange);
    request.setPriceWithoutExchange(withoutExchange);
    request.setIsAvailable(true);
    request.setAvailableUntil(LocalDateTime.parse("2026-11-25T22:59:59"));
    return request;
  }

  private static VendorBrandDetails details(VendorBrandOffer offer) {
    var link =
        new VendorBrand(VendorBrandId.generate(), VENDOR, offer, CreatedAt.from(CREATED), CREATED);
    return new VendorBrandDetails(link, BrandName.from("Tradex"));
  }

  @Test
  void createVendorBrand_shouldPassTheAdminAndTheOfferAndReturn201WithTheBrandName() {
    var offer = offer(6500, 25000);
    var details = details(offer);
    when(addUseCase.execute(UserId.from(ADMIN), VENDOR, offer)).thenReturn(details);

    var response = controller.createVendorBrand(VENDOR.value(), request(6500, 25000));

    assertThat(response.getStatusCode().value()).isEqualTo(201);
    var body = response.getBody();
    assertThat(body.getId()).isEqualTo(details.vendorBrand().id().value());
    assertThat(body.getVendorId()).isEqualTo(VENDOR.value());
    assertThat(body.getBrandId()).isEqualTo(BRAND.value());
    assertThat(body.getBrandName()).isEqualTo("Tradex");
    assertThat(body.getSizeKg()).isEqualByComparingTo("12.5");
    assertThat(body.getPriceWithExchange()).isEqualTo(6500);
    assertThat(body.getPriceWithoutExchange()).isEqualTo(25000);
    assertThat(body.getIsAvailable()).isTrue();
    assertThat(body.getAvailableUntil()).isEqualTo(LocalDateTime.parse("2026-11-25T22:59:59"));
    assertThat(body.getCreatedAt()).isEqualTo(LocalDateTime.parse("2026-11-25T08:00:00"));
    assertThat(body.getUpdatedAt()).isEqualTo(LocalDateTime.parse("2026-11-25T08:00:00"));
    assertThat(body.getWarnings()).isEmpty();
  }

  @Test
  void createVendorBrand_shouldReturnTheSoftPriceWarning() {
    var offer = offer(6500, 6500);
    when(addUseCase.execute(UserId.from(ADMIN), VENDOR, offer)).thenReturn(details(offer));

    var response = controller.createVendorBrand(VENDOR.value(), request(6500, 6500));

    assertThat(response.getBody().getWarnings())
        .containsExactly("PRICE_WITHOUT_EXCHANGE_NOT_HIGHER");
  }

  @Test
  void createVendorBrand_shouldRejectAThreeDecimalSizeBeforeCallingTheUseCase() {
    var request = request(6500, 25000);
    request.setSizeKg(new BigDecimal("12.505"));
    var vendorId = VENDOR.value();

    assertThatThrownBy(() -> controller.createVendorBrand(vendorId, request))
        .isInstanceOf(InvalidDomainValueException.class);
    verifyNoInteractions(addUseCase);
  }

  @Test
  void updateVendorBrand_shouldReplaceTheOfferAndReturn200() {
    var offer = offer(7000, 25000);
    var details = details(offer);
    var id = details.vendorBrand().id();
    when(updateUseCase.execute(UserId.from(ADMIN), VENDOR, id, offer)).thenReturn(details);

    var response = controller.updateVendorBrand(VENDOR.value(), id.value(), request(7000, 25000));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().getPriceWithExchange()).isEqualTo(7000);
  }

  @Test
  void deleteVendorBrand_shouldRemoveTheOfferAndReturn204() {
    var id = UUID.randomUUID();

    var response = controller.deleteVendorBrand(VENDOR.value(), id);

    assertThat(response.getStatusCode().value()).isEqualTo(204);
    verify(removeUseCase).execute(UserId.from(ADMIN), VENDOR, VendorBrandId.from(id));
  }

  @Test
  void listVendorBrands_shouldMapEveryOffer() {
    when(getUseCase.execute(VENDOR)).thenReturn(List.of(details(offer(6500, 25000))));

    var response = controller.listVendorBrands(VENDOR.value());

    assertThat(response.getBody()).extracting("brandName").containsExactly("Tradex");
  }
}
