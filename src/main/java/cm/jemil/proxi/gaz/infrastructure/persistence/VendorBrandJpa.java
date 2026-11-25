/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Row of {@code t_vendor_brands}. {@code c_is_open_now} is deliberately unmapped: it moves to
 * {@code t_vendors} in PXG-065 (ADR 0012) and keeps its column default meanwhile.
 */
@SuppressWarnings("JpaDataSourceORMInspection")
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_vendor_brands")
class VendorBrandJpa {

  @Id
  @Column(name = "c_id", nullable = false)
  private UUID id;

  @Column(name = "c_vendor_id", nullable = false)
  private UUID vendorId;

  @Column(name = "c_brand_id", nullable = false)
  private UUID brandId;

  @Column(name = "c_size_kg", nullable = false, precision = 6, scale = 2)
  private BigDecimal sizeKg;

  @Column(name = "c_price_with_exchange", nullable = false)
  private int priceWithExchange;

  @Column(name = "c_price_without_exchange", nullable = false)
  private int priceWithoutExchange;

  @Column(name = "c_is_available", nullable = false)
  private boolean available;

  @Column(name = "c_available_until")
  private Instant availableUntil;

  @Column(name = "c_created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "c_updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "c_deleted_at")
  private Instant deletedAt;
}
