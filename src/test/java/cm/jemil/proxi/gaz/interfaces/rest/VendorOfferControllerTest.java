/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.usecase.AddVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorOffersUseCase;
import cm.jemil.proxi.gaz.application.usecase.RemoveVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.user.InvalidAdminTokenException;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreateVendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreationResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class VendorOfferControllerTest {

  @Mock private RestMapper restMapper;
  @Mock private AddVendorOfferUseCase addVendorOfferUseCase;
  @Mock private GetVendorOffersUseCase getVendorOffersUseCase;
  @Mock private UpdateVendorOfferUseCase updateVendorOfferUseCase;
  @Mock private RemoveVendorOfferUseCase removeVendorOfferUseCase;

  @InjectMocks private VendorOfferController controller;

  private static final UUID BRAND_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  private static final OfferTerms OFFER_TERMS =
      new OfferTerms(
          BrandId.from(BRAND_ID),
          BottleSize.of(BigDecimal.valueOf(12.5)),
          Price.fcfa(6500),
          Price.fcfa(25000),
          false,
          null);

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void createVendorBrand_shouldPassAdminVendorAndTermsAndReturn201() {
    var adminId = UUID.randomUUID();
    var vendorId = UUID.randomUUID();
    authenticateAdmin(adminId.toString());
    var request = new CreateVendorBrandDTO();
    var offerId = UUID.randomUUID();
    var created = new CreationResponseDTO().newId(offerId);

    when(restMapper.toOffer(any(CreateVendorBrandDTO.class))).thenReturn(OFFER_TERMS);
    when(addVendorOfferUseCase.execute(
            eq(UserId.from(adminId)), eq(VendorId.from(vendorId)), eq(OFFER_TERMS)))
        .thenReturn(offerId);
    when(restMapper.fromDomain(eq(offerId))).thenReturn(created);

    var response = controller.createVendorBrand(vendorId, request);

    assertThat(response.getStatusCode().value()).isEqualTo(201);
    assertThat(response.getBody()).isEqualTo(created);
    verify(addVendorOfferUseCase)
        .execute(UserId.from(adminId), VendorId.from(vendorId), OFFER_TERMS);
  }

  @Test
  void listVendorBrands_shouldReturnMappedOffers() {
    var vendorId = UUID.randomUUID();
    var view = mock(VendorOfferView1.class);
    var dto = mock(VendorBrandDTO.class);

    when(getVendorOffersUseCase.execute(eq(VendorId.from(vendorId)))).thenReturn(List.of(view));
    when(restMapper.fromDomain(view)).thenReturn(dto);

    var response = controller.listVendorBrands(vendorId);

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody()).containsExactly(dto);
    verify(getVendorOffersUseCase).execute(VendorId.from(vendorId));
  }

  @Test
  void updateVendorBrand_shouldPassAdminVendorOfferAndTermsAndReturn204() {
    var adminId = UUID.randomUUID();
    var vendorId = UUID.randomUUID();
    var offerId = UUID.randomUUID();
    authenticateAdmin(adminId.toString());
    var request = new CreateVendorBrandDTO();

    when(restMapper.toOffer(any(CreateVendorBrandDTO.class))).thenReturn(OFFER_TERMS);

    var response = controller.updateVendorBrand(vendorId, offerId, request);

    assertThat(response.getStatusCode().value()).isEqualTo(204);
    verify(updateVendorOfferUseCase)
        .execute(
            UserId.from(adminId),
            VendorId.from(vendorId),
            VendorOfferId.from(offerId),
            OFFER_TERMS);
  }

  @Test
  void deleteVendorBrand_shouldPassAdminVendorOfferAndReturn204() {
    var adminId = UUID.randomUUID();
    var vendorId = UUID.randomUUID();
    var offerId = UUID.randomUUID();
    authenticateAdmin(adminId.toString());

    var response = controller.deleteVendorBrand(vendorId, offerId);

    assertThat(response.getStatusCode().value()).isEqualTo(204);
    verify(removeVendorOfferUseCase)
        .execute(UserId.from(adminId), VendorId.from(vendorId), VendorOfferId.from(offerId));
  }

  @Test
  void createVendorBrand_shouldRejectANonUuidAdminSubject() {
    authenticateAdmin("not-a-uuid");
    var vendorId = UUID.randomUUID();

    assertThatThrownBy(() -> controller.createVendorBrand(vendorId, new CreateVendorBrandDTO()))
        .isInstanceOf(InvalidAdminTokenException.class);
    verifyNoInteractions(addVendorOfferUseCase);
  }

  @Test
  void createVendorBrand_shouldRejectAMissingAdminToken() {
    var vendorId = UUID.randomUUID();

    assertThatThrownBy(() -> controller.createVendorBrand(vendorId, new CreateVendorBrandDTO()))
        .isInstanceOf(InvalidAdminTokenException.class);
    verifyNoInteractions(addVendorOfferUseCase);
  }

  private static void authenticateAdmin(String subject) {
    var jwt =
        Jwt.withTokenValue("token")
            .header("alg", "HS256")
            .subject(subject)
            .claim("scope", "admin")
            .build();
    SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
  }
}
