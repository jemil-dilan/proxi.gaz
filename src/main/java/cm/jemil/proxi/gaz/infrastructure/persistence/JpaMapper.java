/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.audit.AuditTargetType;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.demo.Demo;
import cm.jemil.proxi.gaz.domain.demo.DemoDescription;
import cm.jemil.proxi.gaz.domain.demo.DemoId;
import cm.jemil.proxi.gaz.domain.demo.DemoName;
import cm.jemil.proxi.gaz.domain.demo.DemoReference;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.Currency;
import cm.jemil.proxi.gaz.domain.shared.Email;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PasswordHash;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.user.User;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import cm.jemil.proxi.gaz.domain.vendor.VendorSession;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import javax.money.Monetary;
import javax.money.MonetaryAmount;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.mapstruct.AfterMapping;
import org.mapstruct.BeanMapping;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(
    componentModel = "spring",
    injectionStrategy = InjectionStrategy.CONSTRUCTOR,
    unmappedTargetPolicy = ReportingPolicy.IGNORE)
interface JpaMapper {

  GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id.value")
  @Mapping(target = "email", source = "email.value")
  @Mapping(target = "passwordHash", source = "passwordHash.value")
  @Mapping(target = "createdAt", source = "createdAt.value")
  @Mapping(target = "roles", source = "roles")
  UserJpa toJpa(User user);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "email", source = "email.value")
  @Mapping(target = "passwordHash", source = "passwordHash.value")
  @Mapping(target = "roles", ignore = true)
  void fromDomain(User user, @MappingTarget UserJpa target);

  @AfterMapping
  default void syncRoles(User user, @MappingTarget UserJpa target) {
    target.getRoles().clear();
    target.getRoles().addAll(user.roles());
  }

  default User toDomain(UserJpa entity) {
    return User.reconstitute(
        UserId.from(entity.getId()),
        entity.getRoles(),
        Optional.ofNullable(entity.getEmail()).map(Email::from).orElse(null),
        Optional.ofNullable(entity.getPasswordHash()).map(PasswordHash::from).orElse(null),
        CreatedAt.from(entity.getCreatedAt()));
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id.value")
  @Mapping(target = "userId", source = "userId.value")
  @Mapping(target = "name", source = "name.value")
  @Mapping(target = "phone", source = "phone")
  @Mapping(target = "addressText", source = "addressText.value")
  @Mapping(target = "location", source = "location")
  @Mapping(target = "station", source = "station")
  @Mapping(target = "deliveryFeeType", source = "deliveryFeeType.value")
  @Mapping(target = "deliveryFeeAmount", source = "deliveryFeeAmount")
  @Mapping(target = "active", source = "active")
  @Mapping(target = "openNow", source = "openNow")
  @Mapping(target = "updatedAt", expression = "java(java.time.Instant.now())")
  VendorJpa toJpa(Vendor vendor);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id.value")
  @Mapping(target = "userId", source = "userId.value")
  @Mapping(target = "name", source = "name.value")
  @Mapping(target = "phone", source = "phone")
  @Mapping(target = "addressText", source = "addressText.value")
  @Mapping(target = "location", source = "location")
  @Mapping(target = "station", source = "station")
  @Mapping(target = "deliveryFeeType", source = "deliveryFeeType.value")
  @Mapping(target = "deliveryFeeAmount", source = "deliveryFeeAmount")
  @Mapping(target = "active", source = "active")
  @Mapping(target = "openNow", source = "openNow")
  @Mapping(target = "updatedAt", expression = "java(java.time.Instant.now())")
  void fromDomain(Vendor vendor, @MappingTarget VendorJpa target);

  default Vendor toDomain(VendorJpa entity) {
    Point location = entity.getLocation();
    var vendor =
        Vendor.reconstitute(
            VendorId.from(entity.getId()),
            UserId.from(entity.getUserId()),
            VendorName.from(entity.getName()),
            toPhoneNumber(entity.getPhone()),
            GeoPoint.of(location.getY(), location.getX()),
            AddressText.fromOptional(entity.getAddressText()).orElse(null),
            entity.isStation(),
            DeliveryFeeType.fromOptional(entity.getDeliveryFeeType()).orElse(null),
            toMoney(entity.getDeliveryFeeAmount()),
            entity.isActive());
    vendor.changeOpenStatus(entity.isOpenNow());
    return vendor;
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id.value")
  @Mapping(target = "vendorId", source = "vendorId.value")
  @Mapping(target = "tokenHash", source = "tokenHash.value")
  @Mapping(target = "createdAt", source = "createdAt.value")
  @Mapping(target = "lastUsedAt", source = "lastUsedAt.value")
  @Mapping(target = "revokedAt", source = "revokedAt.value")
  VendorSessionJpa toJpa(VendorSession session);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id.value", source = "id")
  @Mapping(target = "vendorId.value", source = "vendorId")
  @Mapping(target = "tokenHash.value", source = "tokenHash")
  @Mapping(target = "createdAt.value", source = "createdAt")
  @Mapping(target = "lastUsedAt.value", source = "lastUsedAt")
  @Mapping(target = "revokedAt.value", source = "revokedAt")
  VendorSession toDomain(VendorSessionJpa session);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id.value")
  @Mapping(target = "name", source = "name.value")
  @Mapping(target = "reference", source = "reference.value")
  @Mapping(target = "description", source = "description.value")
  DemoJpa fromDomain(Demo demo);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id.value")
  @Mapping(target = "name", source = "name.value")
  @Mapping(target = "active", source = "active")
  @Mapping(target = "createdAt", source = "createdAt.value")
  BrandJpa fromDomain(Brand brand);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id.value", source = "id")
  @Mapping(target = "name.value", source = "name")
  @Mapping(target = "active", source = "active")
  @Mapping(target = "createdAt.value", source = "createdAt")
  Brand toDomain(BrandJpa brand);

  default VendorOfferJpa toJpa(VendorOffer vendorOffer) {
    var row = new VendorOfferJpa();
    fromDomain(vendorOffer, row);
    return row;
  }

  default void fromDomain(VendorOffer vendorOffer, VendorOfferJpa row) {
    var terms = vendorOffer.terms();
    row.setId(vendorOffer.id().value());
    row.setVendorId(vendorOffer.vendorId().value());
    row.setBrandId(terms.brandId().value());
    row.setSizeKg(terms.size().kg());
    row.setPriceWithExchange(toMonetaryAmount(terms.priceWithExchange().money()));
    row.setPriceWithoutExchange(toMonetaryAmount(terms.priceWithoutExchange().money()));
    row.setAvailable(terms.available());
    row.setAvailableUntil(terms.availableUntil());
    row.setCreatedAt(vendorOffer.createdAt().value());
    row.setUpdatedAt(vendorOffer.updatedAt());
    row.setDeletedAt(vendorOffer.deletedAt().orElse(null));
  }

  default VendorOffer toDomain(VendorOfferJpa row) {
    return VendorOffer.reconstitute(
        VendorOfferId.from(row.getId()),
        VendorId.from(row.getVendorId()),
        new OfferTerms(
            BrandId.from(row.getBrandId()),
            BottleSize.of(row.getSizeKg()),
            new Price(toMoney(row.getPriceWithExchange())),
            new Price(toMoney(row.getPriceWithoutExchange())),
            row.isAvailable(),
            row.getAvailableUntil()),
        CreatedAt.from(row.getCreatedAt()),
        row.getUpdatedAt(),
        row.getDeletedAt());
  }

  default Demo toDomain(DemoJpa value) {
    return Demo.reconstitute(
        DemoId.from(value.getId()),
        DemoName.from(value.getName()),
        DemoReference.from(value.getReference()),
        DemoDescription.from(value.getDescription()));
  }

  /** Domain money to the JavaMoney type the {@link MoneyConverter} stores. */
  default MonetaryAmount toMonetaryAmount(Money money) {
    return money == null
        ? null
        : Monetary.getDefaultAmountFactory()
            .setCurrency(money.currency().name())
            .setNumber(money.amount())
            .create();
  }

  /**
   * A stored amount back to domain money, which re-applies the supported currencies and their
   * decimals; an unsupported or malformed stored value fails instead of loading.
   */
  default Money toMoney(MonetaryAmount amount) {
    return amount == null
        ? null
        : Money.of(
            amount.getNumber().numberValueExact(BigDecimal.class),
            Currency.from(amount.getCurrency().getCurrencyCode()));
  }

  default JpaPhoneNumber toJpaPhoneNumber(PhoneNumber phone) {
    return phone == null ? null : new JpaPhoneNumber(phone.countryCode(), phone.nationalNumber());
  }

  /** The domain re-checks the stored parts, as for every other value object read back. */
  default PhoneNumber toPhoneNumber(JpaPhoneNumber phone) {
    return phone == null ? null : PhoneNumber.of(phone.countryCode(), phone.number());
  }

  default Point toPoint(GeoPoint value) {
    return GEOMETRY_FACTORY.createPoint(new Coordinate(value.longitude(), value.latitude()));
  }

  @Named("auditActionToString")
  default String auditActionToString(AuditAction action) {
    return action == null ? null : action.name();
  }

  @Named("auditActionFromString")
  default AuditAction auditActionFromString(String action) {
    return action == null ? null : AuditAction.valueOf(action);
  }

  @Named("auditTargetTypeToString")
  default String auditTargetTypeToString(AuditTargetType targetType) {
    return targetType == null ? null : targetType.name();
  }

  @Named("auditTargetTypeFromString")
  default AuditTargetType auditTargetTypeFromString(String targetType) {
    return targetType == null ? null : AuditTargetType.valueOf(targetType);
  }

  @Named("mapToAuditMetadata")
  default AuditMetadata mapToAuditMetadata(Map<String, Object> values) {
    return values == null ? null : AuditMetadata.of(values);
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "entry.id.value")
  @Mapping(target = "adminUserId", source = "entry.adminUserId.value")
  @Mapping(target = "action", source = "entry.action", qualifiedByName = "auditActionToString")
  @Mapping(
      target = "targetType",
      source = "entry.targetType",
      qualifiedByName = "auditTargetTypeToString")
  @Mapping(target = "targetId", source = "entry.targetId")
  @Mapping(target = "metadata", source = "entry.metadata.values")
  @Mapping(target = "createdAt", source = "entry.createdAt.value")
  AdminAuditLogJpa toJpa(AuditEntry entry);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id.value", source = "id")
  @Mapping(target = "adminUserId.value", source = "adminUserId")
  @Mapping(target = "action", source = "action", qualifiedByName = "auditActionFromString")
  @Mapping(
      target = "targetType",
      source = "targetType",
      qualifiedByName = "auditTargetTypeFromString")
  @Mapping(target = "targetId", source = "targetId")
  @Mapping(target = "metadata", source = "metadata", qualifiedByName = "mapToAuditMetadata")
  @Mapping(target = "createdAt.value", source = "createdAt")
  AuditEntry toDomain(AdminAuditLogJpa row);
}
