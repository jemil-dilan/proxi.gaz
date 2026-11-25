/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.GetVendorBrandsUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetOwnVendorBrandAvailabilityUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorOpenStatusUseCase;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.VendorSelfServiceApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandAvailabilityDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOpenStatusDTO;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

/** What a vendor does with its own session (PXG-065); secured by the vendor session chain. */
@RestController
@RequiredArgsConstructor
@Validated
class VendorSelfServiceController implements VendorSelfServiceApi {

  private final RestMapper restMapper;
  private final GetVendorBrandsUseCase getVendorBrandsUseCase;
  private final SetOwnVendorBrandAvailabilityUseCase setOwnVendorBrandAvailabilityUseCase;
  private final SetVendorOpenStatusUseCase setVendorOpenStatusUseCase;

  @Override
  public ResponseEntity<List<VendorBrandDTO>> listOwnVendorBrands() {
    return ResponseEntity.ok(
        getVendorBrandsUseCase.execute(AuthenticatedVendor.currentVendorId()).stream()
            .map(restMapper::fromVendorBrand)
            .toList());
  }

  /** Date-times in the contract are UTC without an offset (ADR 0013 gap, see status.md). */
  @Override
  public ResponseEntity<VendorBrandDTO> setOwnVendorBrandAvailability(
      UUID vendorBrandId, VendorBrandAvailabilityDTO request) {
    var until = request.getAvailableUntil();
    var details =
        setOwnVendorBrandAvailabilityUseCase.execute(
            AuthenticatedVendor.currentVendorId(),
            VendorBrandId.from(vendorBrandId),
            request.getIsAvailable(),
            until == null ? null : until.toInstant(ZoneOffset.UTC));
    return ResponseEntity.ok(restMapper.fromVendorBrand(details));
  }

  @Override
  public ResponseEntity<VendorOpenStatusDTO> setVendorOpenStatus(VendorOpenStatusDTO request) {
    var openNow =
        setVendorOpenStatusUseCase.execute(
            AuthenticatedVendor.currentVendorId(), request.getIsOpenNow());
    return ResponseEntity.ok(new VendorOpenStatusDTO(openNow));
  }
}
