/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.application.usecase.CreateVendorUseCase;
import cm.jemil.proxi.gaz.application.usecase.FindNearbyVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAllVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorByIdUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorOffersUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.QuoteUseCase;
import cm.jemil.proxi.gaz.application.usecase.RevokeVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.RotateVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetOwnVendorBrandAvailabilityUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorOpenStatusUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorStatusUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorUseCase;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import cm.jemil.proxi.gaz.application.views.VendorView;
import cm.jemil.proxi.gaz.config.VendorPrincipal;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.user.InvalidAdminTokenException;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendor.InvalidVendorSessionException;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.MoneyDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbyBrandOfferDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbySearchResultDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbyVendorDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteRequestDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandAvailabilityDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOnboardingResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOpenStatusDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorPaginationDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorStatusUpdateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorWriteDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class VendorControllerTest {
  @Mock private RestMapper restMapper;
  @Mock private CreateVendorUseCase createVendorUseCase;
  @Mock private GetVendorByIdUseCase getVendorByIdUseCase;
  @Mock private UpdateVendorUseCase updateVendorUseCase;
  @Mock private SetVendorStatusUseCase setVendorStatusUseCase;
  @Mock private GetAllVendorsUseCase getAllVendorsUseCase;
  @Mock private RotateVendorSessionUseCase rotateVendorSessionUseCase;
  @Mock private RevokeVendorSessionUseCase revokeVendorSessionUseCase;
  @Mock private VendorRepository vendorRepository;
  @Mock private GetVendorSessionUseCase getVendorSessionUseCase;
  @Mock private GetVendorOffersUseCase getVendorOffersUseCase;
  @Mock private SetOwnVendorBrandAvailabilityUseCase setOwnVendorBrandAvailabilityUseCase;
  @Mock private SetVendorOpenStatusUseCase setVendorOpenStatusUseCase;
  @Mock private FindNearbyVendorsUseCase findNearbyVendorsUseCase;
  @Mock private HttpServletRequest httpServletRequest;
  @Mock private QuoteUseCase quoteUseCase;

  @InjectMocks private VendorController controller;

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void setVendorStatus_shouldPassTheAuthenticatedAdminToTheUseCase() {
    var adminId = UUID.randomUUID();
    var vendorId = UUID.randomUUID();
    authenticateAdmin(adminId.toString());

    var response =
        controller.setVendorStatus(vendorId, new VendorStatusUpdateDTO().isActive(false));

    assertThat(response.getStatusCode().value()).isEqualTo(204);
    verify(setVendorStatusUseCase).execute(UserId.from(adminId), vendorId, false);
  }

  @Test
  void adminWrites_shouldRejectATokenWhoseSubjectIsNotAUserId() {
    authenticateAdmin("not-a-uuid");
    var vendorId = UUID.randomUUID();

    assertThatThrownBy(() -> controller.revokeVendorSession(vendorId))
        .isInstanceOf(InvalidAdminTokenException.class);
    verifyNoInteractions(revokeVendorSessionUseCase);
  }

  @Test
  void adminWrites_shouldRejectARequestWithoutAnAdminToken() {
    var vendorId = UUID.randomUUID();

    assertThatThrownBy(() -> controller.rotateVendorSession(vendorId))
        .isInstanceOf(InvalidAdminTokenException.class);
    verifyNoInteractions(rotateVendorSessionUseCase);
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

  @Test
  void createVendor_shouldReturnOneTimeSessionTokenWithoutCaching() {
    var result = new CreateVendorUseCase.Response(VendorId.generate(), "one-time-token");
    var responseBody =
        new VendorOnboardingResponseDTO()
            .vendorId(result.vendorId().value())
            .sessionToken(result.sessionToken());
    when(restMapper.toCommand(any(VendorWriteDTO.class)))
        .thenReturn(
            new CreateVendorUseCase.Command(
                null,
                VendorName.from("Vendor"),
                PhoneNumber.from("+237699002001"),
                GeoPoint.of(4.05, 9.70),
                AddressText.from("Akwa"),
                false,
                DeliveryFeeType.from("flat"),
                Money.fcfa(1200),
                true));
    var adminId = UUID.randomUUID();
    authenticateAdmin(adminId.toString());
    when(createVendorUseCase.execute(eq(UserId.from(adminId)), any())).thenReturn(result);
    when(restMapper.fromDomain(result)).thenReturn(responseBody);

    var response = controller.createVendor(new VendorWriteDTO());

    assertThat(response.getStatusCode().value()).isEqualTo(201);
    assertThat(response.getBody().getSessionToken()).isEqualTo("one-time-token");
    assertThat(response.getHeaders().getCacheControl()).contains("no-store");
  }

  @Test
  void listVendors_shouldReturnPaginatedVendors() {
    var vendorView = mock(VendorView.VendorView1.class);
    var useCaseResponse = new GetAllVendorsUseCase.Response(List.of(vendorView), 15L, 2, 10, 1);
    var vendorDTO = new VendorDTO().vendorId(UUID.randomUUID()).name("Test Vendor");
    var paginationDTO =
        new VendorPaginationDTO()
            .content(List.of(vendorDTO))
            .page(1)
            .size(10)
            .totalElements(15L)
            .totalPages(2);

    when(getAllVendorsUseCase.execute(any(GetAllVendorsUseCase.Query.class)))
        .thenReturn(useCaseResponse);
    when(restMapper.fromDomain(useCaseResponse)).thenReturn(paginationDTO);

    var response = controller.listVendors(1, 10, false, "Akwa", "name,desc");

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().getPage()).isEqualTo(1);
    assertThat(response.getBody().getSize()).isEqualTo(10);
    assertThat(response.getBody().getTotalElements()).isEqualTo(15);
    assertThat(response.getBody().getTotalPages()).isEqualTo(2);
    assertThat(response.getBody().getContent()).hasSize(1);

    verify(getAllVendorsUseCase)
        .execute(
            argThat(
                q ->
                    q.page() == 1
                        && q.size() == 10
                        && q.isActive() == false
                        && q.name().equals("Akwa")
                        && q.sort().equals("name,desc")));
    verify(restMapper).fromDomain(useCaseResponse);
  }

  @Test
  void listVendors_withDefaults_shouldUseDefaultPageAndSize() {
    var useCaseResponse = new GetAllVendorsUseCase.Response(List.of(), 0L, 0, 20, 0);
    var paginationDTO =
        new VendorPaginationDTO()
            .content(List.of())
            .page(0)
            .size(20)
            .totalElements(0L)
            .totalPages(0);

    when(getAllVendorsUseCase.execute(any(GetAllVendorsUseCase.Query.class)))
        .thenReturn(useCaseResponse);
    when(restMapper.fromDomain(useCaseResponse)).thenReturn(paginationDTO);

    var response = controller.listVendors(null, null, null, null, null);

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().getPage()).isZero();
    assertThat(response.getBody().getSize()).isEqualTo(20);

    verify(getAllVendorsUseCase)
        .execute(
            argThat(
                q ->
                    q.page() == 0
                        && q.size() == 20
                        && q.isActive() == null
                        && q.name() == null
                        && q.sort() == null));
  }

  @Test
  void listVendors_withActiveTrue_shouldPassActiveFilter() {
    var useCaseResponse = new GetAllVendorsUseCase.Response(List.of(), 5L, 1, 20, 0);
    var paginationDTO =
        new VendorPaginationDTO()
            .content(List.of())
            .page(0)
            .size(20)
            .totalElements(5L)
            .totalPages(1);

    when(getAllVendorsUseCase.execute(any(GetAllVendorsUseCase.Query.class)))
        .thenReturn(useCaseResponse);
    when(restMapper.fromDomain(useCaseResponse)).thenReturn(paginationDTO);

    var response = controller.listVendors(0, 20, true, null, "createdAt,asc");

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().getTotalElements()).isEqualTo(5);

    verify(getAllVendorsUseCase)
        .execute(
            argThat(
                q -> q.isActive() == true && q.name() == null && q.sort().equals("createdAt,asc")));
  }

  // --- vendor self-service (PXG-065), formerly VendorSelfServiceControllerTest ---

  private static final VendorId SESSION_VENDOR = VendorId.generate();

  private static void authenticateVendor() {
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                new VendorPrincipal(SESSION_VENDOR.value()),
                null,
                List.of(new SimpleGrantedAuthority("vendor"))));
  }

  @Test
  void listOwnVendorBrands_shouldListTheSessionVendorsOffers() {
    authenticateVendor();
    var view = mock(VendorOfferView1.class);
    var dto = new VendorBrandDTO();
    dto.setBrandName("Tradex");
    when(getVendorOffersUseCase.execute(SESSION_VENDOR)).thenReturn(List.of(view));
    when(restMapper.fromDomain(view)).thenReturn(dto);

    var response = controller.listOwnVendorBrands();

    assertThat(response.getBody()).extracting("brandName").containsExactly("Tradex");
  }

  @Test
  void setOwnVendorBrandAvailability_shouldPassTheSessionVendorAndAMissingEndAsNull() {
    authenticateVendor();
    var id = VendorOfferId.generate();

    var response =
        controller.setOwnVendorBrandAvailability(id.value(), new VendorBrandAvailabilityDTO(true));

    assertThat(response.getStatusCode().value()).isEqualTo(204);
    verify(setOwnVendorBrandAvailabilityUseCase).execute(SESSION_VENDOR, id, true, null);
  }

  @Test
  void setOwnVendorBrandAvailability_shouldReadAnExplicitEndAsUtc() {
    authenticateVendor();
    var id = VendorOfferId.generate();
    var request = new VendorBrandAvailabilityDTO(true);
    request.setAvailableUntil(OffsetDateTime.parse("2026-11-26T01:00:00+02:00"));

    controller.setOwnVendorBrandAvailability(id.value(), request);

    verify(setOwnVendorBrandAvailabilityUseCase)
        .execute(SESSION_VENDOR, id, true, Instant.parse("2026-11-25T23:00:00Z"));
  }

  @Test
  void setVendorOpenStatus_shouldToggleTheSessionVendor() {
    authenticateVendor();

    var response = controller.setVendorOpenStatus(new VendorOpenStatusDTO(true));

    assertThat(response.getStatusCode().value()).isEqualTo(204);
    verify(setVendorOpenStatusUseCase).execute(SESSION_VENDOR, true);
  }

  @Test
  void everySelfServiceOperation_shouldRefuseARequestWithoutAVendorSession() {
    var openRequest = new VendorOpenStatusDTO(true);
    var availabilityRequest = new VendorBrandAvailabilityDTO(true);
    var offerId = UUID.randomUUID();

    assertThatThrownBy(() -> controller.setVendorOpenStatus(openRequest))
        .isInstanceOf(InvalidVendorSessionException.class);
    assertThatThrownBy(controller::listOwnVendorBrands)
        .isInstanceOf(InvalidVendorSessionException.class);
    assertThatThrownBy(() -> controller.setOwnVendorBrandAvailability(offerId, availabilityRequest))
        .isInstanceOf(InvalidVendorSessionException.class);
    verifyNoInteractions(
        setVendorOpenStatusUseCase, getVendorOffersUseCase, setOwnVendorBrandAvailabilityUseCase);
  }

  private static final NearbyVendor VENDOR =
      new NearbyVendor(
          VendorId.generate(),
          "Depot Akwa",
          "Rue Joss",
          false,
          "flat",
          Money.fcfa(500),
          1234.56,
          4.0483,
          9.7048,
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
    var value = new FindNearbyVendorsUseCase.Response(6000, List.of(VENDOR));
    var offer = VENDOR.offers().getFirst();
    var brandOffer =
        new NearbyBrandOfferDTO(
            offer.vendorBrandId(),
            offer.brandName(),
            new BigDecimal("12.5"),
            new MoneyDTO(BigDecimal.valueOf(6500), MoneyDTO.CurrencyEnum.XAF),
            new MoneyDTO(BigDecimal.valueOf(25000), MoneyDTO.CurrencyEnum.XAF));
    var nearbyVendorDTO =
        new NearbyVendorDTO()
            .vendorId(VENDOR.vendorId().value())
            .name(VENDOR.name())
            .addressText(VENDOR.addressText())
            .isStation(false)
            .deliveryFeeType(VENDOR.deliveryFeeType())
            .deliveryFeeAmount(new MoneyDTO(BigDecimal.valueOf(500), MoneyDTO.CurrencyEnum.XAF))
            .distanceMeters((int) 1234.56)
            .brands(List.of(brandOffer));
    var nearbySearchResultDTO =
        new NearbySearchResultDTO(value.radiusMeters(), List.of(nearbyVendorDTO));

    when(httpServletRequest.getRemoteAddr()).thenReturn("198.51.100.7");
    when(findNearbyVendorsUseCase.execute(any())).thenReturn(value);
    when(restMapper.toDTO(value)).thenReturn(nearbySearchResultDTO);

    var response = controller.findNearbyVendors(4.05, 9.70, "Tradex", new BigDecimal("12.5"), 6000);

    assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
    var body = response.getBody();
    assertThat(body.getRadiusMeters()).isEqualTo(6000);
    var vendor = body.getVendors().getFirst();
    assertThat(vendor.getVendorId()).isEqualTo(VENDOR.vendorId().value());
    assertThat(vendor.getDistanceMeters()).isEqualTo(1234);
    assertThat(vendor.getRatingAverage()).isNull();
    var brand = vendor.getBrands().getFirst();
    assertThat(brand.getBrandLinkId()).isEqualTo(VENDOR.offers().getFirst().vendorBrandId());
    assertThat(brand.getSizeKg()).isEqualByComparingTo("12.5");
    assertThat(brand.getPriceWithExchange().getValue()).isEqualByComparingTo("6500");
    assertThat(brand.getPriceWithExchange().getCurrency()).isEqualTo(MoneyDTO.CurrencyEnum.XAF);
    assertThat(vendor.getDeliveryFeeAmount().getValue()).isEqualByComparingTo("500");
  }

  @Test
  void findNearbyVendors_shouldPassTheConnectionAddressNotAForwardedHeader() {
    when(httpServletRequest.getRemoteAddr()).thenReturn("198.51.100.7");
    when(findNearbyVendorsUseCase.execute(any()))
        .thenReturn(new FindNearbyVendorsUseCase.Response(5000, List.of()));

    controller.findNearbyVendors(4.05, 9.70, null, null, null);

    var captor = ArgumentCaptor.forClass(FindNearbyVendorsUseCase.Query.class);
    verify(findNearbyVendorsUseCase).execute(captor.capture());
    assertThat(captor.getValue().clientIp()).isEqualTo("198.51.100.7");
    assertThat(captor.getValue().centre()).isEqualTo(GeoPoint.of(4.05, 9.70));
    assertThat(captor.getValue().radiusMeters()).isNull();
  }

  @Test
  void quoteOrder_shouldMapTheBreakdownInXafAndForbidCaching() {
    var id = VendorOfferId.generate();

    when(httpServletRequest.getRemoteAddr()).thenReturn("198.51.100.7");
    QuoteUseCase.Response value =
        new QuoteUseCase.Response(
            VendorOfferId.from(id.value()),
            true,
            false,
            Money.fcfa(6500),
            Money.fcfa(500),
            Money.fcfa(7000),
            Instant.parse("2026-11-25T12:00:00Z"));
    var quoteDTO =
        new QuoteDTO()
            .brandLinkId(id.value())
            .hasEmptyBottle(true)
            .isPickup(false)
            .unitPrice(new MoneyDTO(BigDecimal.valueOf(6500), MoneyDTO.CurrencyEnum.XAF))
            .deliveryFee(new MoneyDTO(BigDecimal.valueOf(500), MoneyDTO.CurrencyEnum.XAF))
            .total(new MoneyDTO(BigDecimal.valueOf(7000), MoneyDTO.CurrencyEnum.XAF))
            .quotedAt(OffsetDateTime.parse("2026-11-25T12:00:00Z"));

    QuoteRequestDTO quoteRequestDTO = new QuoteRequestDTO(id.value(), true, false);
    QuoteUseCase.Query query =
        new QuoteUseCase.Query(
            httpServletRequest.getRemoteAddr(), VendorOfferId.from(id.value()), true, false);

    when(quoteUseCase.execute(query)).thenReturn(value);
    when(restMapper.toDomain(quoteRequestDTO, httpServletRequest.getRemoteAddr()))
        .thenReturn(query);
    when(restMapper.toDTO(value)).thenReturn(quoteDTO);
    var response = controller.quoteOrder(new QuoteRequestDTO(id.value(), true, false));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
    var body = response.getBody();
    assertThat(body.getBrandLinkId()).isEqualTo(id.value());
    assertThat(body.getHasEmptyBottle()).isTrue();
    assertThat(body.getIsPickup()).isFalse();
    assertThat(body.getUnitPrice().getValue()).isEqualByComparingTo("6500");
    assertThat(body.getDeliveryFee().getValue()).isEqualByComparingTo("500");
    assertThat(body.getTotal().getValue()).isEqualByComparingTo("7000");
    assertThat(body.getTotal().getCurrency()).isEqualTo(MoneyDTO.CurrencyEnum.XAF);
    assertThat(body.getQuotedAt()).isEqualTo(OffsetDateTime.parse("2026-11-25T12:00:00Z"));
    var captor = ArgumentCaptor.forClass(QuoteUseCase.Query.class);
    verify(quoteUseCase).execute(captor.capture());
    assertThat(captor.getValue())
        .isEqualTo(new QuoteUseCase.Query("198.51.100.7", id, true, false));
  }
}
