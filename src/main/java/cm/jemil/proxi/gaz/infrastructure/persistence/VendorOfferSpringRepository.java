/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Every query reads current offers only ({@code deletedAt IS NULL}). */
interface VendorOfferSpringRepository extends JpaRepository<VendorOfferJpa, UUID> {

  @Query(
      "SELECT v FROM VendorOfferJpa v"
          + " WHERE v.id = :id AND v.vendorId = :vendorId AND v.deletedAt IS NULL")
  Optional<VendorOfferJpa> findCurrent(@Param("vendorId") UUID vendorId, @Param("id") UUID id);

  @Query("SELECT v FROM VendorOfferJpa v WHERE v.id = :id AND v.deletedAt IS NULL")
  Optional<VendorOfferJpa> findCurrentById(@Param("id") UUID id);

  /** {@code except} is never a real id when nothing is excluded (see the adapter). */
  @Query(
      "SELECT COUNT(v) > 0 FROM VendorOfferJpa v"
          + " WHERE v.vendorId = :vendorId AND v.brandId = :brandId AND v.sizeKg = :sizeKg"
          + " AND v.id <> :except AND v.deletedAt IS NULL")
  boolean existsCurrentOffer(
      @Param("vendorId") UUID vendorId,
      @Param("brandId") UUID brandId,
      @Param("sizeKg") BigDecimal sizeKg,
      @Param("except") UUID except);

  @Query(
      value =
          """
              SELECT v.id                           AS id,
                     v.vendorId                     AS vendorId,
                     v.brandId                      AS brandId,
                     b.name                         AS brandName,
                     v.sizeKg                       AS size,
                     v.priceWithExchange            AS priceWithExchange,
                     v.priceWithoutExchange         AS priceWithoutExchange,
                     v.available                    AS available,
                     v.availableUntil               AS availableUntil,
                     v.createdAt                    AS createdAt,
                     v.updatedAt                    AS updatedAt,
                     v.deletedAt                    AS deletedAt
              FROM VendorOfferJpa v
              JOIN BrandJpa b ON b.id = v.brandId
              WHERE v.vendorId = :vendorId AND v.deletedAt IS NULL
              ORDER BY LOWER(b.name), b.name, v.sizeKg
          """)
  List<VendorOfferView1> findCurrentByVendor(@Param("vendorId") UUID vendorId);
}
