/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Every query reads current offers only ({@code deletedAt IS NULL}). */
interface VendorBrandSpringRepository extends JpaRepository<VendorBrandJpa, UUID> {

  /** An offer with the display name of its catalogue brand. */
  record WithBrandName(VendorBrandJpa offer, String brandName) {}

  @Query(
      "SELECT v FROM VendorBrandJpa v"
          + " WHERE v.id = :id AND v.vendorId = :vendorId AND v.deletedAt IS NULL")
  Optional<VendorBrandJpa> findCurrent(@Param("vendorId") UUID vendorId, @Param("id") UUID id);

  /** {@code except} is never a real id when nothing is excluded (see the adapter). */
  @Query(
      "SELECT COUNT(v) > 0 FROM VendorBrandJpa v"
          + " WHERE v.vendorId = :vendorId AND v.brandId = :brandId AND v.sizeKg = :sizeKg"
          + " AND v.id <> :except AND v.deletedAt IS NULL")
  boolean existsCurrentOffer(
      @Param("vendorId") UUID vendorId,
      @Param("brandId") UUID brandId,
      @Param("sizeKg") BigDecimal sizeKg,
      @Param("except") UUID except);

  @Query(
      "SELECT new cm.jemil.proxi.gaz.infrastructure.persistence"
          + ".VendorBrandSpringRepository$WithBrandName(v, b.name)"
          + " FROM VendorBrandJpa v JOIN BrandJpa b ON b.id = v.brandId"
          + " WHERE v.vendorId = :vendorId AND v.deletedAt IS NULL"
          + " ORDER BY LOWER(b.name), b.name, v.sizeKg")
  List<WithBrandName> findCurrentByVendor(@Param("vendorId") UUID vendorId);
}
