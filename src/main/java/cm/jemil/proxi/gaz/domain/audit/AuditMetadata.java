/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.audit;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Details of an audited action. Only allowlisted keys and value types are accepted, so credentials,
 * session tokens, hashes or personal values can never reach the audit log by accident.
 */
public record AuditMetadata(Map<String, Object> values) {

  static final String IS_ACTIVE = "isActive";
  static final String PREVIOUS_ACTIVE = "previousActive";
  static final String CHANGED_FIELDS = "changedFields";
  static final String VENDOR_ID = "vendorId";
  static final String BRAND_ID = "brandId";
  static final String SIZE_KG = "sizeKg";
  static final String IS_AVAILABLE = "isAvailable";
  static final String PRICE_WITH_EXCHANGE = "priceWithExchange";
  static final String PRICE_WITHOUT_EXCHANGE = "priceWithoutExchange";
  static final String PREVIOUS_PRICE_WITH_EXCHANGE = "previousPriceWithExchange";
  static final String PREVIOUS_PRICE_WITHOUT_EXCHANGE = "previousPriceWithoutExchange";
  static final String CURRENCY = "currency";
  static final String PREVIOUS_CURRENCY = "previousCurrency";

  private static final Pattern UUID_TEXT =
      Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
  private static final Pattern DECIMAL_TEXT = Pattern.compile("^\\d{1,4}(\\.\\d{1,2})?$");

  /** Vendor profile fields an update may report as changed (names only, never values). */
  public static final Set<String> VENDOR_FIELDS =
      Set.of(
          "name",
          "email",
          "phone",
          "location",
          "addressText",
          "isStation",
          "deliveryFeeType",
          "deliveryFeeAmount");

  /**
   * Vendor brand offer fields an update may report as changed. Prices are business data, not
   * personal data, so their values are recorded too (AC3: price changes are traceable).
   */
  public static final Set<String> VENDOR_BRAND_FIELDS =
      Set.of(
          "brandId",
          "sizeKg",
          "priceWithExchange",
          "priceWithoutExchange",
          "isAvailable",
          "availableUntil");

  public AuditMetadata {
    if (values == null) {
      throw new InvalidDomainValueException("audit metadata must not be null");
    }
    values.forEach(AuditMetadata::validate);
    values = Map.copyOf(values);
  }

  public static AuditMetadata of(Map<String, Object> values) {
    return new AuditMetadata(values);
  }

  public static AuditMetadata empty() {
    return new AuditMetadata(Map.of());
  }

  public static AuditMetadata created(boolean isActive) {
    return new AuditMetadata(Map.of(IS_ACTIVE, isActive));
  }

  public static AuditMetadata statusChanged(boolean previousActive) {
    return new AuditMetadata(Map.of(PREVIOUS_ACTIVE, previousActive));
  }

  public static AuditMetadata updated(List<String> changedFields) {
    var values = new LinkedHashMap<String, Object>();
    values.put(CHANGED_FIELDS, List.copyOf(changedFields));
    return new AuditMetadata(values);
  }

  /** Ids and size are text: jsonb would turn a decimal into a double when read back. */
  public static AuditMetadata vendorBrandAdded(
      UUID vendorId,
      UUID brandId,
      String sizeKg,
      Price priceWithExchange,
      Price priceWithoutExchange,
      boolean isAvailable) {
    var values = new LinkedHashMap<String, Object>();
    values.put(VENDOR_ID, vendorId.toString());
    values.put(BRAND_ID, brandId.toString());
    values.put(SIZE_KG, sizeKg);
    values.put(PRICE_WITH_EXCHANGE, priceWithExchange.minorUnits());
    values.put(PRICE_WITHOUT_EXCHANGE, priceWithoutExchange.minorUnits());
    values.put(CURRENCY, priceWithExchange.currency().name());
    values.put(IS_AVAILABLE, isAvailable);
    return new AuditMetadata(values);
  }

  public static AuditMetadata vendorBrandUpdated(
      UUID vendorId,
      List<String> changedFields,
      Price previousPriceWithExchange,
      Price previousPriceWithoutExchange,
      Price priceWithExchange,
      Price priceWithoutExchange) {
    var values = new LinkedHashMap<String, Object>();
    values.put(VENDOR_ID, vendorId.toString());
    values.put(CHANGED_FIELDS, List.copyOf(changedFields));
    values.put(PREVIOUS_PRICE_WITH_EXCHANGE, previousPriceWithExchange.minorUnits());
    values.put(PREVIOUS_PRICE_WITHOUT_EXCHANGE, previousPriceWithoutExchange.minorUnits());
    values.put(PRICE_WITH_EXCHANGE, priceWithExchange.minorUnits());
    values.put(PRICE_WITHOUT_EXCHANGE, priceWithoutExchange.minorUnits());
    values.put(CURRENCY, priceWithExchange.currency().name());
    values.put(PREVIOUS_CURRENCY, previousPriceWithExchange.currency().name());
    return new AuditMetadata(values);
  }

  public static AuditMetadata vendorBrandRemoved(UUID vendorId, UUID brandId, String sizeKg) {
    var values = new LinkedHashMap<String, Object>();
    values.put(VENDOR_ID, vendorId.toString());
    values.put(BRAND_ID, brandId.toString());
    values.put(SIZE_KG, sizeKg);
    return new AuditMetadata(values);
  }

  private static void validate(String key, Object value) {
    var valid =
        switch (key) {
          case IS_ACTIVE, PREVIOUS_ACTIVE, IS_AVAILABLE -> value instanceof Boolean;
          case CHANGED_FIELDS ->
              value instanceof List<?> fields
                  && fields.stream()
                      .allMatch(
                          field ->
                              field instanceof String name
                                  && (VENDOR_FIELDS.contains(name)
                                      || VENDOR_BRAND_FIELDS.contains(name)));
          case VENDOR_ID, BRAND_ID ->
              value instanceof String text && UUID_TEXT.matcher(text).matches();
          case SIZE_KG -> value instanceof String text && DECIMAL_TEXT.matcher(text).matches();
          case CURRENCY, PREVIOUS_CURRENCY ->
              value instanceof String text && text.matches("[A-Z]{3}");
          case PRICE_WITH_EXCHANGE,
              PRICE_WITHOUT_EXCHANGE,
              PREVIOUS_PRICE_WITH_EXCHANGE,
              PREVIOUS_PRICE_WITHOUT_EXCHANGE ->
              value instanceof Integer;
          case null, default -> false;
        };
    if (!valid) {
      throw new InvalidDomainValueException("audit metadata entry not allowed: " + key);
    }
  }
}
