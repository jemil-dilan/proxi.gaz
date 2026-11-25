/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.AddVendorBrandUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorBrandsUseCase;
import cm.jemil.proxi.gaz.application.usecase.RemoveVendorBrandUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorBrandUseCase;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BottleSize;
import cm.jemil.proxi.gaz.domain.vendorbrand.Price;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandOffer;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.VendorBrandApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandWriteDTO;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

/** Admin management of a vendor's offers (PXG-016); secured by the admin vendor path rule. */
@RestController
@RequiredArgsConstructor
@Validated
class VendorBrandController implements VendorBrandApi {

  private final RestMapper restMapper;
  private final AddVendorBrandUseCase addVendorBrandUseCase;
  private final GetVendorBrandsUseCase getVendorBrandsUseCase;
  private final UpdateVendorBrandUseCase updateVendorBrandUseCase;
  private final RemoveVendorBrandUseCase removeVendorBrandUseCase;

  @Override
  public ResponseEntity<VendorBrandDTO> createVendorBrand(
      UUID vendorId, VendorBrandWriteDTO request) {
    var offer = toOffer(request);
    var details =
        addVendorBrandUseCase.execute(
            AuthenticatedAdmin.currentAdminId(), VendorId.from(vendorId), offer);
    return ResponseEntity.status(HttpStatus.CREATED).body(restMapper.fromVendorBrand(details));
  }

  @Override
  public ResponseEntity<List<VendorBrandDTO>> listVendorBrands(UUID vendorId) {
    return ResponseEntity.ok(
        getVendorBrandsUseCase.execute(VendorId.from(vendorId)).stream()
            .map(restMapper::fromVendorBrand)
            .toList());
  }

  @Override
  public ResponseEntity<VendorBrandDTO> updateVendorBrand(
      UUID vendorId, UUID vendorBrandId, VendorBrandWriteDTO request) {
    var offer = toOffer(request);
    var details =
        updateVendorBrandUseCase.execute(
            AuthenticatedAdmin.currentAdminId(),
            VendorId.from(vendorId),
            VendorBrandId.from(vendorBrandId),
            offer);
    return ResponseEntity.ok(restMapper.fromVendorBrand(details));
  }

  @Override
  public ResponseEntity<Void> deleteVendorBrand(UUID vendorId, UUID vendorBrandId) {
    removeVendorBrandUseCase.execute(
        AuthenticatedAdmin.currentAdminId(),
        VendorId.from(vendorId),
        VendorBrandId.from(vendorBrandId));
    return ResponseEntity.noContent().build();
  }

  /** Date-times in the contract are UTC without an offset (ADR 0013 gap, see status.md). */
  private static VendorBrandOffer toOffer(VendorBrandWriteDTO request) {
    var until = request.getAvailableUntil();
    return new VendorBrandOffer(
        BrandId.from(request.getBrandId()),
        BottleSize.of(request.getSizeKg()),
        Price.fcfa(request.getPriceWithExchange()),
        Price.fcfa(request.getPriceWithoutExchange()),
        request.getIsAvailable(),
        until == null ? null : until.toInstant(ZoneOffset.UTC));
  }
}
