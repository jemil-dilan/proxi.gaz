/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuditMetadataTest {

  @Test
  void empty_shouldHaveNoEntries() {
    assertThat(AuditMetadata.empty().values()).isEmpty();
  }

  @Test
  void created_shouldRecordActivationFlag() {
    assertThat(AuditMetadata.created(true).values()).containsExactly(Map.entry("isActive", true));
  }

  @Test
  void statusChanged_shouldRecordPreviousFlag() {
    assertThat(AuditMetadata.statusChanged(false).values())
        .containsExactly(Map.entry("previousActive", false));
  }

  @Test
  void updated_shouldRecordChangedFieldNamesInOrder() {
    assertThat(AuditMetadata.updated(List.of("name", "phone")).values())
        .containsExactly(Map.entry("changedFields", List.of("name", "phone")));
  }

  @Test
  void updated_shouldCopyTheFieldList() {
    var fields = new ArrayList<>(List.of("name"));
    var metadata = AuditMetadata.updated(fields);

    fields.add("phone");

    assertThat(metadata.values()).containsEntry("changedFields", List.of("name"));
  }

  @Test
  void of_shouldRejectKeysOutsideTheAllowlist() {
    var values = Map.<String, Object>of("sessionToken", "secret");
    assertThatThrownBy(() -> AuditMetadata.of(values))
        .isInstanceOf(InvalidDomainValueException.class)
        .hasMessageContaining("sessionToken");
  }

  @Test
  void of_shouldRejectValuesOfTheWrongType() {
    var values = Map.<String, Object>of("isActive", "yes");
    assertThatThrownBy(() -> AuditMetadata.of(values))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void of_shouldRejectUnknownChangedFieldNames() {
    var values = Map.<String, Object>of("changedFields", List.of("password"));
    assertThatThrownBy(() -> AuditMetadata.of(values))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void of_shouldAcceptStoredMetadata() {
    var values = Map.<String, Object>of("changedFields", List.of("name"), "isActive", true);

    assertThat(AuditMetadata.of(values).values()).isEqualTo(values);
  }

  private static final UUID VENDOR = UUID.randomUUID();
  private static final UUID BRAND = UUID.randomUUID();

  @Test
  void vendorBrandAdded_shouldRecordTheOfferWithoutPersonalData() {
    var values = AuditMetadata.vendorBrandAdded(VENDOR, BRAND, "12.5", 6500, 25000, true).values();

    assertThat(values)
        .containsOnly(
            Map.entry("vendorId", VENDOR.toString()),
            Map.entry("brandId", BRAND.toString()),
            Map.entry("sizeKg", "12.5"),
            Map.entry("priceWithExchange", 6500),
            Map.entry("priceWithoutExchange", 25000),
            Map.entry("isAvailable", true));
  }

  @Test
  void vendorBrandUpdated_shouldRecordChangedFieldsAndPreviousAndNewPrices() {
    var values =
        AuditMetadata.vendorBrandUpdated(
                VENDOR, List.of("priceWithExchange", "availableUntil"), 6500, 25000, 7000, 25000)
            .values();

    assertThat(values)
        .containsOnly(
            Map.entry("vendorId", VENDOR.toString()),
            Map.entry("changedFields", List.of("priceWithExchange", "availableUntil")),
            Map.entry("previousPriceWithExchange", 6500),
            Map.entry("previousPriceWithoutExchange", 25000),
            Map.entry("priceWithExchange", 7000),
            Map.entry("priceWithoutExchange", 25000));
  }

  @Test
  void vendorBrandRemoved_shouldRecordWhatWasRemoved() {
    assertThat(AuditMetadata.vendorBrandRemoved(VENDOR, BRAND, "6").values())
        .containsOnly(
            Map.entry("vendorId", VENDOR.toString()),
            Map.entry("brandId", BRAND.toString()),
            Map.entry("sizeKg", "6"));
  }

  @Test
  void of_shouldRejectMalformedVendorBrandValues() {
    var notAnId = Map.<String, Object>of("vendorId", "+237690000000");
    var notASize = Map.<String, Object>of("sizeKg", "twelve");
    var notAPrice = Map.<String, Object>of("priceWithExchange", "6500");
    var notAField = Map.<String, Object>of("changedFields", List.of("clientPhone"));

    assertThatThrownBy(() -> AuditMetadata.of(notAnId))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> AuditMetadata.of(notASize))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> AuditMetadata.of(notAPrice))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> AuditMetadata.of(notAField))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void of_shouldAcceptStoredVendorBrandMetadata() {
    var values = AuditMetadata.vendorBrandUpdated(VENDOR, List.of("sizeKg"), 1, 2, 3, 4).values();

    assertThat(AuditMetadata.of(values).values()).isEqualTo(values);
  }

  @Test
  void values_shouldBeImmutable() {
    var values = AuditMetadata.created(true).values();
    assertThatThrownBy(() -> values.put("isActive", false))
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
