/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static java.time.ZoneOffset.UTC;

import cm.jemil.proxi.gaz.application.usecase.CreateDemoUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateVendorUseCase;
import cm.jemil.proxi.gaz.application.usecase.FindNearbyVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAllVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.LoginAdminUseCase;
import cm.jemil.proxi.gaz.application.usecase.QuoteUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateDemoUseCase.Command;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorUseCase;
import cm.jemil.proxi.gaz.application.views.AuditLogView;
import cm.jemil.proxi.gaz.application.views.DemoView;
import cm.jemil.proxi.gaz.application.views.DemoView.DemoView1;
import cm.jemil.proxi.gaz.application.views.DemoView.DemoView2;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.application.views.NearbyVendor.Offer;
import cm.jemil.proxi.gaz.application.views.TrackedOrder;
import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import cm.jemil.proxi.gaz.application.views.VendorOrderSummary;
import cm.jemil.proxi.gaz.application.views.VendorView;
import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.shared.Currency;
import cm.jemil.proxi.gaz.domain.shared.Email;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PageData;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.shared.SearchRadiusPolicy;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AdminLoginDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AdminProfileDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AuditLogEntryDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.AuditLogPaginationDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.BrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreateVendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreationResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoCreateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoUpdateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.GeoPointDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.LoginResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.MoneyDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbyBrandOfferDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbySearchResultDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbyVendorDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.OrderStatusDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.PhoneNumberDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteRequestDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.SettingsDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.TrackingOrderDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorBrandDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOnboardingResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOrderDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorOrderPageDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorPaginationDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorSessionIdentityDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorWriteDTO;
import cm.jemil.proxi.gaz.infrastructure.persistence.JpaPhoneNumber;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import javax.money.MonetaryAmount;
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
  @Mapping(target = "phone", source = "phone")
  @Mapping(target = "location.latitude", source = "latitude")
  @Mapping(target = "location.longitude", source = "longitude")
  @Mapping(target = "addressText.value", source = "addressText")
  @Mapping(target = "isStation", source = "isStation")
  @Mapping(target = "deliveryFeeType", source = "deliveryFeeType")
  @Mapping(target = "deliveryFeeAmount", source = "deliveryFeeAmount")
  @Mapping(target = "isActive", constant = "true")
  CreateVendorUseCase.Command toCommand(VendorWriteDTO vendorWriteDTO);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "vendorId.value", source = "vendorId")
  @Mapping(target = "email", source = "dto.email")
  @Mapping(target = "name.value", source = "dto.name")
  @Mapping(target = "phone", source = "dto.phone")
  @Mapping(target = "geoPoint.latitude", source = "dto.latitude")
  @Mapping(target = "geoPoint.longitude", source = "dto.longitude")
  @Mapping(target = "addressText.value", source = "dto.addressText")
  @Mapping(target = "isStation", source = "dto.isStation")
  @Mapping(target = "deliveryFeeType", source = "dto.deliveryFeeType")
  @Mapping(target = "deliveryFeeAmount", source = "dto.deliveryFeeAmount")
  UpdateVendorUseCase.Command toCommand(UUID vendorId, VendorWriteDTO dto);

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

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "searchRadiusMeters", source = "defaultMeters")
  @Mapping(target = "searchRadiusMaxMeters", source = "maxMeters")
  SettingsDTO toDTO(SearchRadiusPolicy searchRadiusPolicy);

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

  default Money toMoney(MoneyDTO money) {
    if (money == null) {
      return null;
    }
    return Money.of(amount(money), currency(money));
  }

  default Price toPrice(MoneyDTO money) {
    if (money == null) {
      return null;
    }
    return Price.of(amount(money), currency(money));
  }

  default MoneyDTO toMoneyDTO(Money money) {
    return money == null
        ? null
        : new MoneyDTO(money.amount(), MoneyDTO.CurrencyEnum.fromValue(money.currency().name()));
  }

  default MoneyDTO toMoneyDTO(Price price) {
    return price == null ? null : toMoneyDTO(price.money());
  }

  /**
   * A stored amount goes back through domain {@link Money}, so it is limited to the supported
   * currencies and carries their scale: XAF 3100 leaves the API as {@code 3100}.
   */
  default MoneyDTO toMoneyDTO(MonetaryAmount amount) {
    return amount == null ? null : toMoneyDTO(toDomainMoney(amount));
  }

  private static Money toDomainMoney(MonetaryAmount amount) {
    return Money.of(
        amount.getNumber().numberValueExact(BigDecimal.class),
        Currency.from(amount.getCurrency().getCurrencyCode()));
  }

  /** Same idea for sizes: {@code 6.00} in the column is {@code 6} in the contract. */
  @Named("toSizeKg")
  default BigDecimal toSizeKg(BigDecimal sizeKg) {
    return sizeKg == null ? null : BottleSize.of(sizeKg).kg();
  }

  default List<String> warnings(VendorOfferView1 details) {
    return OfferTerms.warningsFor(
            new Price(toDomainMoney(details.getPriceWithExchange())),
            new Price(toDomainMoney(details.getPriceWithoutExchange())))
        .stream()
        .map(Enum::name)
        .toList();
  }

  private static BigDecimal amount(MoneyDTO money) {
    if (money.getValue() == null) {
      throw new InvalidDomainValueException("money value is required");
    }
    return money.getValue();
  }

  private static Currency currency(MoneyDTO money) {
    if (money.getCurrency() == null) {
      throw new InvalidDomainValueException("money currency is required");
    }
    return Currency.from(money.getCurrency().getValue());
  }

  default PhoneNumber toPhoneNumber(PhoneNumberDTO phone) {
    if (phone == null) {
      return null;
    }
    if (phone.getCountryCode() == null || phone.getNumber() == null) {
      throw new InvalidDomainValueException("phone countryCode and number are required");
    }
    return PhoneNumber.of(phone.getCountryCode(), phone.getNumber());
  }

  /** A stored phone goes back through the domain, which re-checks the supported country codes. */
  default PhoneNumberDTO toPhoneNumberDTO(JpaPhoneNumber phone) {
    return phone == null
        ? null
        : toPhoneNumberDTO(PhoneNumber.of(phone.countryCode(), phone.number()));
  }

  default PhoneNumberDTO toPhoneNumberDTO(PhoneNumber phone) {
    return phone == null ? null : new PhoneNumberDTO(phone.countryCode(), phone.nationalNumber());
  }

  default OfferTerms toOffer(CreateVendorBrandDTO request) {
    var until = request.getAvailableUntil();
    return new OfferTerms(
        BrandId.from(request.getBrandId()),
        BottleSize.of(request.getSizeKg()),
        toPrice(request.getPriceWithExchange()),
        toPrice(request.getPriceWithoutExchange()),
        request.getIsAvailable(),
        until == null ? null : until.toInstant());
  }

  default UUID map(VendorId vendorId) {
    return vendorId != null ? vendorId.value() : null;
  }

  default UUID map(UserId userId) {
    return userId != null ? userId.value() : null;
  }

  @Named("mapInstantToOffsetDateTime")
  default OffsetDateTime mapInstantToOffsetDateTime(Instant instant) {
    return instant == null ? null : OffsetDateTime.ofInstant(instant, UTC);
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
        mapInstantToOffsetDateTime(brand.createdAt().value()));
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id")
  @Mapping(target = "vendorId", source = "vendorId")
  @Mapping(target = "brandId", source = "brandId")
  @Mapping(target = "brandName", source = "brandName")
  @Mapping(target = "sizeKg", expression = "java(toSizeKg(details.getSize()))")
  @Mapping(target = "isAvailable", source = "available")
  @Mapping(
      target = "availableUntil",
      source = "availableUntil",
      qualifiedByName = "mapInstantToOffsetDateTime")
  @Mapping(
      target = "priceWithExchange",
      expression = "java(toMoneyDTO(details.getPriceWithExchange()))")
  @Mapping(
      target = "priceWithoutExchange",
      expression = "java(toMoneyDTO(details.getPriceWithoutExchange()))")
  @Mapping(target = "warnings", expression = "java(warnings(details))")
  @Mapping(
      target = "createdAt",
      source = "createdAt",
      qualifiedByName = "mapInstantToOffsetDateTime")
  @Mapping(
      target = "updatedAt",
      source = "updatedAt",
      qualifiedByName = "mapInstantToOffsetDateTime")
  VendorBrandDTO fromDomain(VendorOfferView1 details);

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
                          mapInstantToOffsetDateTime(entry.createdAt().value()));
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
  @Mapping(target = "isOpenNow", source = "openNow")
  VendorSessionIdentityDTO fromDomain(GetVendorSessionUseCase.Response response);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "vendorId", source = "vendorId")
  @Mapping(target = "addressText", source = "addressText")
  @Mapping(target = "deliveryFeeAmount", source = "deliveryFeeAmount")
  @Mapping(target = "deliveryFeeType", source = "deliveryFeeType")
  @Mapping(target = "isActive", source = "isActive")
  @Mapping(target = "isOpenNow", source = "isOpenNow")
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
      qualifiedByName = "mapInstantToOffsetDateTime")
  @Mapping(
      target = "updatedAt",
      source = "updatedAt",
      qualifiedByName = "mapInstantToOffsetDateTime")
  @Mapping(target = "hasActiveSession", source = "hasActiveSession")
  @Mapping(
      target = "sessionCreatedAt",
      source = "sessionCreatedAt",
      qualifiedByName = "mapInstantToOffsetDateTime")
  @Mapping(
      target = "sessionLastUsedAt",
      source = "sessionLastUsedAt",
      qualifiedByName = "mapInstantToOffsetDateTime")
  VendorDTO toDTO(VendorView.VendorView1 vendorDetailView);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "vendorId", source = "vendorId.value")
  @Mapping(target = "name", source = "name")
  @Mapping(target = "isStation", source = "isStation")
  @Mapping(target = "distanceMeters", source = "distanceMeters")
  @Mapping(target = "latitude", source = "latitude")
  @Mapping(target = "longitude", source = "longitude")
  @Mapping(target = "deliveryFeeType", source = "deliveryFeeType")
  @Mapping(target = "deliveryFeeAmount", source = "deliveryFeeAmount")
  @Mapping(target = "addressText", source = "addressText")
  @Mapping(target = "brands", source = "offers")
  NearbyVendorDTO fromDomain(NearbyVendor nearbyVendor);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "sizeKg", source = "sizeKg")
  @Mapping(target = "brandLinkId", source = "brandId")
  @Mapping(target = "brandName", source = "brandName")
  @Mapping(target = "priceWithExchange", source = "priceWithExchange")
  @Mapping(target = "priceWithoutExchange", source = "priceWithoutExchange")
  NearbyBrandOfferDTO fromDomain(Offer offer);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "radiusMeters", source = "radiusMeters")
  @Mapping(target = "vendors", source = "vendors")
  NearbySearchResultDTO toDTO(FindNearbyVendorsUseCase.Response response);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "brandLinkId.value", source = "quoteRequestDTO.brandLinkId")
  @Mapping(target = "hasEmptyBottle", source = "quoteRequestDTO.hasEmptyBottle")
  @Mapping(target = "isPickup", source = "quoteRequestDTO.isPickup")
  @Mapping(target = "clientIp", source = "remoteAddr")
  QuoteUseCase.Query toDomain(QuoteRequestDTO quoteRequestDTO, String remoteAddr);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "brandLinkId", source = "brandLinkId.value")
  @Mapping(target = "hasEmptyBottle", source = "hasEmptyBottle")
  @Mapping(target = "isPickup", source = "isPickup")
  @Mapping(target = "deliveryFee", source = "deliveryFee")
  @Mapping(target = "unitPrice", source = "unitPrice")
  @Mapping(target = "total", source = "total")
  @Mapping(target = "quotedAt", source = "quotedAt")
  QuoteDTO toDTO(QuoteUseCase.Response response);

  default OffsetDateTime toOffsetDateTime(Instant instant) {
    return instant == null ? null : OffsetDateTime.ofInstant(instant, UTC);
  }

  default OrderStatusDTO toOrderStatusDTO(OrderStatus status) {
    return status == null ? null : OrderStatusDTO.fromValue(status.name());
  }

  default TrackingOrderDTO toDTO(TrackedOrder order) {
    if (order == null) {
      return null;
    }
    return new TrackingOrderDTO()
        .publicRef(order.publicRef())
        .status(toOrderStatusDTO(order.status()))
        .sizeKg(order.sizeKg())
        .unitPrice(toMoneyDTO(order.unitPrice()))
        .deliveryFee(toMoneyDTO(order.deliveryFee()))
        .total(toMoneyDTO(order.total()))
        .isPickup(order.isPickup())
        .vendorName(order.vendorName())
        .createdAt(toOffsetDateTime(order.createdAt()))
        .confirmedAt(toOffsetDateTime(order.confirmedAt()))
        .startedAt(toOffsetDateTime(order.startedAt()))
        .deliveredAt(toOffsetDateTime(order.deliveredAt()))
        .clientConfirmedAt(toOffsetDateTime(order.clientConfirmedAt()))
        .attemptCount(order.attemptCount())
        .offerExpiresAt(toOffsetDateTime(order.offerExpiresAt()));
  }

  default GeoPointDTO toGeoPointDTO(GeoPoint point) {
    return point == null ? null : new GeoPointDTO(point.latitude(), point.longitude());
  }

  default VendorOrderDTO toDTO(VendorOrderSummary summary) {
    if (summary == null) {
      return null;
    }
    return new VendorOrderDTO()
        .publicRef(summary.publicRef())
        .status(toOrderStatusDTO(summary.status()))
        .brandName(summary.brandName())
        .sizeKg(summary.sizeKg().doubleValue())
        .total(toMoneyDTO(summary.total()))
        .isPickup(summary.isPickup())
        .clientLandmark(summary.clientLandmark())
        .clientLocation(toGeoPointDTO(summary.clientLocation()))
        .createdAt(toOffsetDateTime(summary.createdAt()))
        .expiresAt(toOffsetDateTime(summary.offerExpiresAt()));
  }

  default VendorOrderPageDTO toVendorOrderPageDTO(PageData<VendorOrderSummary> page) {
    if (page == null) {
      return null;
    }
    return new VendorOrderPageDTO()
        .content(page.stream().map(this::toDTO).toList())
        .page(page.pageNumber())
        .size(page.pageSize())
        .totalElements(page.total())
        .totalPages(page.totalPages());
  }
}
