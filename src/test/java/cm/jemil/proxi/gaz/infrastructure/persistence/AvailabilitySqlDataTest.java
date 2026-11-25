/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import static cm.jemil.proxi.gaz.domain.vendoroffer.AvailabilityCases.NOW;
import static org.assertj.core.api.Assertions.assertThat;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorOnboardingRepository;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.user.User;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import cm.jemil.proxi.gaz.domain.vendor.VendorSession;
import cm.jemil.proxi.gaz.domain.vendor.VendorSessionTokenHash;
import cm.jemil.proxi.gaz.domain.vendoroffer.Availability;
import cm.jemil.proxi.gaz.domain.vendoroffer.AvailabilityCases;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Guards the SQL twin against divergence: the same truth table as {@code AvailabilityTest}, stored
 * in Postgres and filtered by {@link AvailabilitySql}, must select exactly the offers the domain
 * rule accepts. Removed copies of every offer must never be selected.
 */
@Tag("data")
@SpringBootTest
@ActiveProfiles("data_test")
class AvailabilitySqlDataTest {

  @Autowired private VendorOnboardingRepository onboardingRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private UnitOfWork unitOfWork;
  @Autowired private JdbcTemplate jdbc;

  @Test
  void sqlTwin_shouldSelectExactlyTheOffersTheDomainRuleAccepts() {
    var brand = persistBrand();
    var vendors = new HashMap<String, UUID>();
    var expected = new HashSet<UUID>();
    var size = new HashMap<UUID, Integer>();

    for (var c : AvailabilityCases.all()) {
      var vendorId =
          vendors.computeIfAbsent(
              c.vendorActive() + "/" + c.vendorOpenNow(),
              key -> persistVendor(c.vendorActive(), c.vendorOpenNow()));
      var sizeKg = size.merge(vendorId, 1, Integer::sum);
      var live = insertOffer(vendorId, brand, sizeKg, c, false);
      insertOffer(vendorId, brand, sizeKg, c, true);
      var domain =
          new Availability(
              c.vendorActive(), c.vendorOpenNow(), c.offerAvailable(), c.until().value());
      if (domain.isCurrentlyAvailable(NOW)) {
        expected.add(live);
      }
    }

    var selected = selectAvailable(vendors.values(), NOW);

    assertThat(expected).hasSize(1);
    assertThat(selected).containsExactlyInAnyOrderElementsOf(expected);
  }

  @Test
  void sqlTwin_shouldUseTheGivenNowRatherThanTheDatabaseClock() {
    var brand = persistBrand();
    var vendor = persistVendor(true, true);
    var future = new AvailabilityCases.Case(true, true, true, AvailabilityCases.Until.AFTER);
    var offer = insertOffer(vendor, brand, 1, future, false);
    var end = AvailabilityCases.Until.AFTER.value();

    assertThat(selectAvailable(List.of(vendor), end.minusSeconds(1))).containsExactly(offer);
    assertThat(selectAvailable(List.of(vendor), end)).isEmpty();
  }

  private Set<UUID> selectAvailable(Iterable<UUID> vendorIds, Instant now) {
    var named = new NamedParameterJdbcTemplate(jdbc);
    var ids = new java.util.ArrayList<UUID>();
    vendorIds.forEach(ids::add);
    return new HashSet<>(
        named.queryForList(
            "SELECT vb.c_id FROM t_vendor_brands vb JOIN t_vendors v ON v.c_id = vb.c_vendor_id"
                + " WHERE vb.c_vendor_id IN (:vendorIds) AND "
                + AvailabilitySql.CURRENTLY_AVAILABLE,
            Map.of("vendorIds", ids, AvailabilitySql.NOW_PARAMETER, Timestamp.from(now)),
            UUID.class));
  }

  private UUID insertOffer(
      UUID vendorId, Brand brand, int sizeKg, AvailabilityCases.Case c, boolean removed) {
    var id = UUID.randomUUID();
    var until = c.until().value();
    jdbc.update(
        """
        INSERT INTO t_vendor_brands (c_id, c_vendor_id, c_brand_id, c_size_kg,
          c_price_with_exchange, c_price_without_exchange, c_is_available, c_available_until,
          c_deleted_at)
        VALUES (?, ?, ?, ?, 'XAF;3000', 'XAF;15000', ?, ?, ?)
        """,
        id,
        vendorId,
        brand.id().value(),
        BigDecimal.valueOf(sizeKg),
        c.offerAvailable(),
        until == null ? null : Timestamp.from(until),
        removed ? Timestamp.from(NOW.minusSeconds(3600)) : null);
    return id;
  }

  private Brand persistBrand() {
    var brand =
        Brand.create(BrandName.from("PXG017 " + UUID.randomUUID()), CreatedAt.from(Instant.now()));
    unitOfWork.inTransaction(
        () -> {
          brandRepository.insert(brand);
          return brand;
        });
    return brand;
  }

  private UUID persistVendor(boolean active, boolean openNow) {
    var createdAt = CreatedAt.from(Instant.now());
    var user = User.createVendor(null, createdAt);
    var phone = "+237696" + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    var vendor =
        Vendor.of(
            user.getId(),
            VendorName.from("Availability Twin Vendor"),
            PhoneNumber.from(phone),
            GeoPoint.of(4.051, 9.702),
            AddressText.from("Akwa"),
            false,
            null,
            null,
            active);
    onboardingRepository.insert(
        user,
        vendor,
        VendorSession.of(
            vendor.getId(),
            new VendorSessionTokenHash("twin-hash-" + UUID.randomUUID()),
            createdAt));
    jdbc.update(
        "UPDATE t_vendors SET c_is_open_now = ? WHERE c_id = ?", openNow, vendor.getId().value());
    return vendor.getId().value();
  }
}
