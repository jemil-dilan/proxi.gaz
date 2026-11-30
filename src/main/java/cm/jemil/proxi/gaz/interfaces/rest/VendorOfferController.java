/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.AddVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorOffersUseCase;
import cm.jemil.proxi.gaz.application.usecase.RemoveVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorOfferUseCase;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.VendorBrandApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreateVendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreationResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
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
class VendorOfferController implements VendorBrandApi {

  private final RestMapper restMapper;
  private final AddVendorOfferUseCase addVendorOfferUseCase;
  private final GetVendorOffersUseCase getVendorOffersUseCase;
  private final UpdateVendorOfferUseCase updateVendorOfferUseCase;
  private final RemoveVendorOfferUseCase removeVendorOfferUseCase;

  @Override
  public ResponseEntity<CreationResponseDTO> createVendorBrand(
      UUID vendorId, CreateVendorBrandDTO request) {
    var response =
        addVendorOfferUseCase.execute(
            AuthenticatedAdmin.currentAdminId(),
            VendorId.from(vendorId),
            restMapper.toOffer(request));
    return ResponseEntity.status(HttpStatus.CREATED).body(restMapper.fromDomain(response));
  }

  @Override
  public ResponseEntity<List<VendorBrandDTO>> listVendorBrands(UUID vendorId) {
    return ResponseEntity.ok(
        getVendorOffersUseCase.execute(VendorId.from(vendorId)).stream()
            .map(restMapper::fromDomain)
            .toList());
  }

  @Override
  public ResponseEntity<Void> updateVendorBrand(
      UUID vendorId, UUID vendorOfferId, CreateVendorBrandDTO request) {
    updateVendorOfferUseCase.execute(
        AuthenticatedAdmin.currentAdminId(),
        VendorId.from(vendorId),
        VendorOfferId.from(vendorOfferId),
        restMapper.toOffer(request));
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<Void> deleteVendorBrand(UUID vendorId, UUID vendorOfferId) {
    removeVendorOfferUseCase.execute(
        AuthenticatedAdmin.currentAdminId(),
        VendorId.from(vendorId),
        VendorOfferId.from(vendorOfferId));
    return ResponseEntity.noContent().build();
  }
}
