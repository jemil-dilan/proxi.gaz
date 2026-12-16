/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.AcceptVendorOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateVendorUseCase;
import cm.jemil.proxi.gaz.application.usecase.FindNearbyVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAllVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAllVendorsUseCase.Query;
import cm.jemil.proxi.gaz.application.usecase.GetVendorByIdUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorOffersUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.HandOverOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.ListVendorOrdersUseCase;
import cm.jemil.proxi.gaz.application.usecase.QuoteUseCase;
import cm.jemil.proxi.gaz.application.usecase.RefuseVendorOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.RevokeVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.RotateVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetOwnVendorBrandAvailabilityUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorOpenStatusUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorStatusUseCase;
import cm.jemil.proxi.gaz.application.usecase.StartVendorOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorUseCase;
import cm.jemil.proxi.gaz.config.VendorPrincipal;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.vendor.InvalidVendorSessionException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.VendorApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.HandoverCodeRequestDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbySearchResultDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteRequestDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandAvailabilityDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOnboardingResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOpenStatusDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOrderPageDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorPaginationDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorSessionIdentityDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorSessionTokenDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorStatusUpdateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorWriteDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Validated
class VendorController implements VendorApi {

  private final RestMapper restMapper;
  private final CreateVendorUseCase createVendorUseCase;
  private final GetVendorByIdUseCase getVendorByIdUseCase;
  private final UpdateVendorUseCase updateVendorUseCase;
  private final SetVendorStatusUseCase setVendorStatusUseCase;
  private final GetAllVendorsUseCase getAllVendorsUseCase;
  private final RotateVendorSessionUseCase rotateVendorSessionUseCase;
  private final RevokeVendorSessionUseCase revokeVendorSessionUseCase;
  private final GetVendorSessionUseCase getVendorSessionUseCase;
  private final GetVendorOffersUseCase getVendorOffersUseCase;
  private final SetOwnVendorBrandAvailabilityUseCase setOwnVendorBrandAvailabilityUseCase;
  private final SetVendorOpenStatusUseCase setVendorOpenStatusUseCase;
  private final FindNearbyVendorsUseCase findNearbyVendorsUseCase;
  private final QuoteUseCase quoteUseCase;
  private final ListVendorOrdersUseCase listVendorOrdersUseCase;
  private final AcceptVendorOrderUseCase acceptVendorOrderUseCase;
  private final RefuseVendorOrderUseCase refuseVendorOrderUseCase;
  private final StartVendorOrderUseCase startVendorOrderUseCase;
  private final HandOverOrderUseCase handOverOrderUseCase;
  private final HttpServletRequest request;

  @Override
  public ResponseEntity<VendorOnboardingResponseDTO> createVendor(VendorWriteDTO request) {
    var result =
        createVendorUseCase.execute(
            AuthenticatedAdmin.currentAdminId(), restMapper.toCommand(request));
    return ResponseEntity.status(201)
        .cacheControl(CacheControl.noStore())
        .body(restMapper.fromDomain(result));
  }

  @Override
  public ResponseEntity<VendorPaginationDTO> listVendors(
      Integer page, Integer size, Boolean isActive, String name, String sort) {
    var result =
        getAllVendorsUseCase.execute(
            new Query(page == null ? 0 : page, size == null ? 20 : size, isActive, name, sort));
    return ResponseEntity.ok().body(restMapper.fromDomain(result));
  }

  @Override
  public ResponseEntity<VendorDTO> getVendor(UUID vendorId) {
    var result = getVendorByIdUseCase.execute(vendorId);
    return ResponseEntity.ok(restMapper.toDTO(result));
  }

  @Override
  public ResponseEntity<Void> updateVendor(UUID vendorId, VendorWriteDTO request) {
    updateVendorUseCase.execute(
        AuthenticatedAdmin.currentAdminId(), restMapper.toCommand(vendorId, request));
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<Void> setVendorStatus(UUID vendorId, VendorStatusUpdateDTO request) {
    setVendorStatusUseCase.execute(
        AuthenticatedAdmin.currentAdminId(), vendorId, request.getIsActive());
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<VendorSessionIdentityDTO> getVendorSession() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();

    var vendorId =
        authentication != null && authentication.getPrincipal() instanceof VendorPrincipal(UUID id)
            ? id
            : null;

    if (vendorId == null) {
      throw new InvalidVendorSessionException();
    }

    var response = getVendorSessionUseCase.execute(vendorId);

    return ResponseEntity.ok(restMapper.fromDomain(response));
  }

  @Override
  public ResponseEntity<Void> revokeVendorSession(UUID vendorId) {
    revokeVendorSessionUseCase.execute(AuthenticatedAdmin.currentAdminId(), vendorId);
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<VendorSessionTokenDTO> rotateVendorSession(UUID vendorId) {
    var token = rotateVendorSessionUseCase.execute(AuthenticatedAdmin.currentAdminId(), vendorId);
    return ResponseEntity.status(201)
        .cacheControl(CacheControl.noStore())
        .body(new VendorSessionTokenDTO(token));
  }

  /** Vendor session (PXG-065): the vendor's own current offers. */
  @Override
  public ResponseEntity<List<VendorBrandDTO>> listOwnVendorBrands() {
    return ResponseEntity.ok(
        getVendorOffersUseCase.execute(AuthenticatedVendor.currentVendorId()).stream()
            .map(restMapper::fromDomain)
            .toList());
  }

  @Override
  public ResponseEntity<VendorOrderPageDTO> listOwnVendorOrders(Integer page, Integer size) {
    var result =
        listVendorOrdersUseCase.execute(
            new ListVendorOrdersUseCase.Command(AuthenticatedVendor.currentVendorId(), page, size));
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(restMapper.toVendorOrderPageDTO(result));
  }

  @Override
  public ResponseEntity<Void> acceptOwnVendorOrder(String publicRef) {
    acceptVendorOrderUseCase.execute(
        new AcceptVendorOrderUseCase.Command(AuthenticatedVendor.currentVendorId(), publicRef));
    return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
  }

  @Override
  public ResponseEntity<Void> refuseOwnVendorOrder(String publicRef) {
    refuseVendorOrderUseCase.execute(
        new RefuseVendorOrderUseCase.Command(AuthenticatedVendor.currentVendorId(), publicRef));
    return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
  }

  @Override
  public ResponseEntity<Void> startOwnVendorOrder(String publicRef) {
    startVendorOrderUseCase.execute(
        new StartVendorOrderUseCase.Command(AuthenticatedVendor.currentVendorId(), publicRef));
    return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
  }

  @Override
  public ResponseEntity<Void> handOverOwnVendorOrder(
      String publicRef, HandoverCodeRequestDTO handoverCodeRequestDTO) {
    handOverOrderUseCase.execute(
        new HandOverOrderUseCase.Command(
            AuthenticatedVendor.currentVendorId(), publicRef, handoverCodeRequestDTO.getCode()));
    return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
  }

  /** Vendor session (PXG-065). Supplied offset-aware date-times are normalized to UTC instants. */
  @Override
  public ResponseEntity<Void> setOwnVendorBrandAvailability(
      UUID vendorBrandId, VendorBrandAvailabilityDTO request) {
    var until = request.getAvailableUntil();
    setOwnVendorBrandAvailabilityUseCase.execute(
        AuthenticatedVendor.currentVendorId(),
        VendorOfferId.from(vendorBrandId),
        request.getIsAvailable(),
        until == null ? null : until.toInstant());
    return ResponseEntity.noContent().build();
  }

  /** Vendor session (PXG-065): one toggle for the whole shop. */
  @Override
  public ResponseEntity<Void> setVendorOpenStatus(VendorOpenStatusDTO request) {
    setVendorOpenStatusUseCase.execute(
        AuthenticatedVendor.currentVendorId(), request.getIsOpenNow());
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<NearbySearchResultDTO> findNearbyVendors(
      Double lat,
      Double lng,
      @Nullable String brand,
      @Nullable BigDecimal sizeKg,
      @Nullable Integer radiusM) {
    // The connection address, as for the admin login: X-Forwarded-For is ignored until a trusted
    // proxy is configured (ADR 0017), so a client cannot pick its own rate-limit key.
    var result =
        findNearbyVendorsUseCase.execute(
            new FindNearbyVendorsUseCase.Query(
                request.getRemoteAddr(), GeoPoint.of(lat, lng), brand, sizeKg, radiusM));

    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(restMapper.toDTO(result));
  }

  @Override
  public ResponseEntity<QuoteDTO> quoteOrder(QuoteRequestDTO body) {
    // Connection address only, like the nearby search (ADR 0017).
    var quote = quoteUseCase.execute(restMapper.toDomain(body, request.getRemoteAddr()));

    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(restMapper.toDTO(quote));
  }
}
