/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.CreateDemoUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateVendorUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAllVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.LoginAdminUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateDemoUseCase.Command;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorUseCase;
import cm.jemil.proxi.gaz.application.views.AuditLogView;
import cm.jemil.proxi.gaz.application.views.DemoView;
import cm.jemil.proxi.gaz.application.views.DemoView.DemoView1;
import cm.jemil.proxi.gaz.application.views.DemoView.DemoView2;
import cm.jemil.proxi.gaz.application.views.VendorView;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.shared.Email;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PageData;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AdminLoginDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AdminProfileDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AuditLogEntryDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AuditLogPaginationDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.BrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreateVendorDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreationResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoCreateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoUpdateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.LoginResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOnboardingResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorPaginationDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorSessionIdentityDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorUpdateDTO;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.mapstruct.BeanMapping;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(
    componentModel = "spring",
    injectionStrategy = InjectionStrategy.CONSTRUCTOR,
    unmappedTargetPolicy = ReportingPolicy.IGNORE)
interface RestMapper {

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "email", source = "email")
  @Mapping(target = "name.value", source = "name")
  @Mapping(target = "phone.value", source = "phone")
  @Mapping(target = "location.latitude", source = "latitude")
  @Mapping(target = "location.longitude", source = "longitude")
  @Mapping(target = "addressText.value", source = "addressText")
  @Mapping(target = "isStation", source = "isStation")
  @Mapping(target = "deliveryFeeType", source = "deliveryFeeType")
  @Mapping(target = "deliveryFeeAmount", source = "deliveryFeeAmount")
  @Mapping(target = "isActive", constant = "true")
  CreateVendorUseCase.Command toCommand(CreateVendorDTO createVendorDTO);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "vendorId.value", source = "vendorId")
  @Mapping(target = "name.value", source = "createVendorDTO.name")
  @Mapping(target = "phone.value", source = "createVendorDTO.phone")
  @Mapping(target = "geoPoint.latitude", source = "createVendorDTO.latitude")
  @Mapping(target = "geoPoint.longitude", source = "createVendorDTO.longitude")
  @Mapping(target = "addressText.value", source = "createVendorDTO.addressText")
  @Mapping(target = "isStation", source = "createVendorDTO.isStation")
  @Mapping(target = "deliveryFeeType", source = "createVendorDTO.deliveryFeeType")
  @Mapping(target = "deliveryFeeAmount", source = "createVendorDTO.deliveryFeeAmount")
  UpdateVendorUseCase.Command toCommand(UUID vendorId, VendorUpdateDTO createVendorDTO);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "vendorId", source = "vendorId.value")
  @Mapping(target = "sessionToken", source = "sessionToken")
  VendorOnboardingResponseDTO fromDomain(CreateVendorUseCase.Response response);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "email.value", source = "email")
  @Mapping(target = "password", source = "password")
  LoginAdminUseCase.Command toCommand(AdminLoginDTO request);

  default LoginAdminUseCase.Command toCommand(AdminLoginDTO request, String clientIp) {
    return new LoginAdminUseCase.Command(
        Email.from(request.getEmail()), request.getPassword(), clientIp);
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "accessToken", source = "accessToken")
  @Mapping(target = "tokenType", expression = "java(LoginResponseDTO.TokenTypeEnum.BEARER)")
  @Mapping(target = "expiresIn", source = "expiresInSeconds")
  LoginResponseDTO fromDomain(LoginAdminUseCase.Response response);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "userId.value")
  @Mapping(target = "email", source = "email.value")
  @Mapping(target = "roles", source = "roles")
  AdminProfileDTO fromDomain(UserId userId, Email email, List<String> roles);

  default AdminProfileDTO fromDomain(UserId userId, Email email) {
    return fromDomain(userId, email, List.of());
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "name")
  @Mapping(target = "description")
  CreateDemoUseCase.Command toCommand(DemoCreateDTO demoCreateDTO);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "newId", source = "value")
  CreationResponseDTO fromDomain(UUID value);

  default CreationResponseDTO fromDomain(UserId value) {
    return fromDomain(value.value());
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "demoId")
  @Mapping(target = "name", source = "name")
  @Mapping(target = "reference", source = "reference")
  DemoDTO fromDomain(DemoView1 value);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "demoId")
  @Mapping(target = "name", source = "name")
  @Mapping(target = "reference", source = "reference")
  @Mapping(target = "description", source = "description")
  DemoDTO fromDomain(DemoView2 value);

  default DemoDTO fromDomain(DemoView demoView) {
    return switch (demoView) {
      case DemoView1 value -> fromDomain(value);
      case DemoView2 value -> fromDomain(value);
      default -> null;
    };
  }

  default Email toEmail(String email) {
    return email == null ? null : Email.from(email);
  }

  default DeliveryFeeType toDeliveryFeeType(String deliveryFeeType) {
    return deliveryFeeType == null ? null : DeliveryFeeType.from(deliveryFeeType);
  }

  default Money toDeliveryFeeAmount(BigDecimal deliveryFeeAmount) {
    return deliveryFeeAmount == null ? null : Money.fcfa(deliveryFeeAmount.intValue());
  }

  default UUID map(VendorId vendorId) {
    return vendorId != null ? vendorId.value() : null;
  }

  default UUID map(UserId userId) {
    return userId != null ? userId.value() : null;
  }

  @Named("mapInstantToLocalDateTime")
  default LocalDateTime mapInstantToLocalDateTime(Instant instant) {
    return instant == null ? null : LocalDateTime.ofInstant(instant, java.time.ZoneOffset.UTC);
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "demoId", source = "demoId")
  @Mapping(target = "name", source = "dto.name")
  @Mapping(target = "description", source = "dto.description")
  Command toCommand(UUID demoId, DemoUpdateDTO dto);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "content", source = "vendors")
  @Mapping(target = "page", source = "pageNumber")
  @Mapping(target = "size", source = "pageSize")
  @Mapping(target = "totalElements", source = "totalElements")
  @Mapping(target = "totalPages", source = "totalPages")
  VendorPaginationDTO fromDomain(GetAllVendorsUseCase.Response response);

  default BrandDTO fromBrand(Brand brand) {
    return new BrandDTO(
        brand.id().value(),
        brand.name().value(),
        brand.active(),
        mapInstantToLocalDateTime(brand.createdAt().value()));
  }

  default VendorBrandDTO fromVendorBrand(VendorBrandDetails details) {
    var vendorBrand = details.vendorBrand();
    var offer = vendorBrand.offer();
    var dto =
        new VendorBrandDTO(
            vendorBrand.id().value(),
            vendorBrand.vendorId().value(),
            offer.brandId().value(),
            details.brandName().value(),
            offer.size().kg(),
            offer.priceWithExchange().amountFcfa(),
            offer.priceWithoutExchange().amountFcfa(),
            offer.available(),
            mapInstantToLocalDateTime(vendorBrand.createdAt().value()),
            mapInstantToLocalDateTime(vendorBrand.updatedAt()),
            offer.warnings().stream().map(Enum::name).toList());
    dto.setAvailableUntil(mapInstantToLocalDateTime(offer.availableUntil()));
    return dto;
  }

  default AuditLogPaginationDTO fromAuditLog(PageData<AuditLogView> page) {
    var content =
        page.stream()
            .map(
                view -> {
                  var entry = view.entry();
                  var dto =
                      new AuditLogEntryDTO(
                          entry.id().value(),
                          entry.adminUserId().value(),
                          entry.action().name(),
                          entry.targetType().name(),
                          entry.targetId(),
                          new java.util.LinkedHashMap<>(entry.metadata().values()),
                          mapInstantToLocalDateTime(entry.createdAt().value()));
                  dto.setAdminEmail(view.adminEmail());
                  return dto;
                })
            .toList();
    return new AuditLogPaginationDTO(
        content, page.pageNumber(), page.pageSize(), page.total(), page.totalPages());
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "vendorId", source = "vendorId")
  @Mapping(target = "name", source = "name.value")
  @Mapping(target = "isActive", constant = "true")
  VendorSessionIdentityDTO fromDomain(GetVendorSessionUseCase.Response response);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "vendorId", source = "vendorId")
  @Mapping(target = "addressText", source = "addressText")
  @Mapping(target = "deliveryFeeAmount", source = "deliveryFeeAmount")
  @Mapping(target = "deliveryFeeType", source = "deliveryFeeType")
  @Mapping(target = "isActive", source = "isActive")
  @Mapping(target = "isStation", source = "isStation")
  @Mapping(
      target = "latitude",
      expression =
          "java(vendorDetailView.getLocation() != null ? vendorDetailView.getLocation().getY() :"
              + " null)")
  @Mapping(
      target = "longitude",
      expression =
          "java(vendorDetailView.getLocation() != null ? vendorDetailView.getLocation().getX() :"
              + " null)")
  @Mapping(target = "phone", source = "phone")
  @Mapping(target = "name", source = "name")
  @Mapping(target = "email", source = "email")
  @Mapping(
      target = "createdAt",
      source = "createdAt",
      qualifiedByName = "mapInstantToLocalDateTime")
  @Mapping(
      target = "updatedAt",
      source = "updatedAt",
      qualifiedByName = "mapInstantToLocalDateTime")
  @Mapping(target = "hasActiveSession", source = "hasActiveSession")
  @Mapping(
      target = "sessionCreatedAt",
      source = "sessionCreatedAt",
      qualifiedByName = "mapInstantToLocalDateTime")
  @Mapping(
      target = "sessionLastUsedAt",
      source = "sessionLastUsedAt",
      qualifiedByName = "mapInstantToLocalDateTime")
  VendorDTO toDTO(VendorView.VendorView1 vendorDetailView);
}
