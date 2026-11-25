/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoractivity;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One self-service action of a vendor (ADR 0026). Append-only; read later for freshness KPIs, so a
 * re-confirmation of an unchanged value is recorded too.
 */
public record VendorActivityEntry(
    UUID id,
    VendorId vendorId,
    VendorActivityAction action,
    @Nullable UUID targetId,
    VendorActivityMetadata metadata,
    CreatedAt createdAt) {

  public VendorActivityEntry {
    if (id == null || vendorId == null || action == null || metadata == null || createdAt == null) {
      throw new InvalidDomainValueException("vendor activity entry fields must not be null");
    }
  }

  public static VendorActivityEntry openStatus(
      VendorId vendorId, boolean previousOpenNow, boolean openNow, CreatedAt createdAt) {
    var values = new LinkedHashMap<String, Object>();
    values.put(VendorActivityMetadata.IS_OPEN_NOW, openNow);
    values.put(VendorActivityMetadata.PREVIOUS_OPEN_NOW, previousOpenNow);
    return new VendorActivityEntry(
        UUID.randomUUID(),
        vendorId,
        VendorActivityAction.VENDOR_OPEN_STATUS_CHANGED,
        null,
        VendorActivityMetadata.of(values),
        createdAt);
  }

  /** {@code defaulted}: the vendor switched on without an end and got the end of the day. */
  public static VendorActivityEntry availability(
      VendorId vendorId,
      UUID vendorBrandId,
      boolean previousAvailable,
      boolean available,
      @Nullable Instant availableUntil,
      boolean defaulted,
      CreatedAt createdAt) {
    var values = new LinkedHashMap<String, Object>();
    values.put(VendorActivityMetadata.IS_AVAILABLE, available);
    values.put(VendorActivityMetadata.PREVIOUS_AVAILABLE, previousAvailable);
    if (availableUntil != null) {
      values.put(VendorActivityMetadata.AVAILABLE_UNTIL, availableUntil.toString());
    }
    values.put(VendorActivityMetadata.DEFAULTED, defaulted);
    return new VendorActivityEntry(
        UUID.randomUUID(),
        vendorId,
        VendorActivityAction.VENDOR_AVAILABILITY_CHANGED,
        vendorBrandId,
        VendorActivityMetadata.of(values),
        createdAt);
  }
}
