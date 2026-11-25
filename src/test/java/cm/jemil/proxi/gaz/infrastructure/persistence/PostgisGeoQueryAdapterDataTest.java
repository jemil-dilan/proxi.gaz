/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.GeoQueryPort;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorOnboardingRepository;
import cm.jemil.proxi.gaz.application.views.NearbySearch;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.user.User;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import cm.jemil.proxi.gaz.domain.vendor.VendorSession;
import cm.jemil.proxi.gaz.domain.vendor.VendorSessionTokenHash;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.test.context.ActiveProfiles;

/**
 * Every test searches around its own random centre, far from Douala, and with its own brand, so
 * vendors written by other data tests can never appear in the results.
 */
@Tag("data")
@SpringBootTest
@ActiveProfiles("data_test")
class PostgisGeoQueryAdapterDataTest {

  /** About 1 km: 1 km / 111.32 km per degree of latitude (also of longitude near the equator). */
  private static final double ONE_KM_IN_DEGREES = 1.0 / 111.32;

  private static final Instant NOW = Instant.parse("2026-11-25T12:00:00Z");
  private static final Instant LATER = NOW.plus(Duration.ofHours(4));

  @Autowired private GeoQueryPort geoQueryPort;
  @Autowired private VendorOnboardingRepository onboardingRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private UnitOfWork unitOfWork;
  @Autowired private JdbcTemplate jdbc;

  private GeoPoint centre;
  private Brand brand;

  @BeforeEach
  void setUp() {
    var random = ThreadLocalRandom.current();
    centre = GeoPoint.of(random.nextDouble(-30, 30), random.nextDouble(-150, 150));
    brand = persistBrand("PXG020 " + UUID.randomUUID());
  }

  @Test
  void findNearby_shouldMeasureMetresWithLongitudeFirst() {
    var north = vendorAt(offset(1, 0), "North");
    var east = vendorAt(offset(0, 1.003), "East");
    sellable(north, brand, "12.5");
    sellable(east, brand, "12.5");

    var found = search(5000, brand.id(), null, 30);

    assertThat(found).extracting(NearbyVendor::vendorId).containsExactlyInAnyOrder(north, east);
    found.forEach(v -> assertThat(v.distanceMeters()).isCloseTo(1000, within(15.0)));
  }

  @Test
  void findNearby_shouldIncludeTheExactRadiusAndNothingBeyondIt() {
    var vendor = vendorAt(offset(0.5, 0.5), "Edge");
    sellable(vendor, brand, "6");
    var distance =
        jdbc.queryForObject(
            "SELECT ST_Distance(c_location, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography)"
                + " FROM t_vendors WHERE c_id = ?",
            Double.class,
            centre.longitude(),
            centre.latitude(),
            vendor.value());

    assertThat(search((int) Math.ceil(distance), brand.id(), null, 30)).hasSize(1);
    assertThat(search((int) Math.floor(distance), brand.id(), null, 30)).isEmpty();
  }

  @Test
  void findNearby_shouldOnlyReturnVendorsWithASellableMatchingOffer() {
    var match = vendorAt(offset(0.1, 0), "Match");
    sellable(match, brand, "12.5");
    sellable(match, brand, "6");
    var inactive = vendorAt(offset(0.2, 0), "Inactive");
    sellable(inactive, brand, "12.5");
    jdbc.update("UPDATE t_vendors SET c_is_active = false WHERE c_id = ?", inactive.value());
    var closed = vendorAt(offset(0.3, 0), "Closed");
    sellable(closed, brand, "12.5");
    jdbc.update("UPDATE t_vendors SET c_is_open_now = false WHERE c_id = ?", closed.value());
    var switchedOff = vendorAt(offset(0.4, 0), "Off");
    offer(switchedOff, brand, "12.5", false, null, false);
    var expired = vendorAt(offset(0.5, 0), "Expired");
    offer(expired, brand, "12.5", true, NOW.minusSeconds(1), false);
    var removed = vendorAt(offset(0.6, 0), "Removed");
    offer(removed, brand, "12.5", true, LATER, true);
    var otherBrand = persistBrand("PXG020 other " + UUID.randomUUID());
    var wrongBrand = vendorAt(offset(0.7, 0), "Wrong brand");
    sellable(wrongBrand, otherBrand, "12.5");
    var wrongSize = vendorAt(offset(0.8, 0), "Wrong size");
    sellable(wrongSize, brand, "6");

    var found = search(5000, brand.id(), BottleSize.of(new BigDecimal("12.50")), 30);

    assertThat(found).extracting(NearbyVendor::vendorId).containsExactly(match);
    assertThat(found.getFirst().offers())
        .singleElement()
        .satisfies(
            offer -> {
              assertThat(offer.brandName()).isEqualTo(brand.name().value());
              assertThat(offer.sizeKg()).isEqualByComparingTo("12.5");
              assertThat(offer.priceWithExchange()).isEqualTo(Price.fcfa(3000));
              assertThat(offer.priceWithoutExchange()).isEqualTo(Price.fcfa(15000));
            });
    var unfiltered = search(5000, null, null, 30);
    assertThat(unfiltered)
        .extracting(NearbyVendor::vendorId)
        .contains(match, wrongBrand, wrongSize);
    assertThat(unfiltered)
        .extracting(NearbyVendor::vendorId)
        .doesNotContain(inactive, closed, switchedOff, expired, removed);
  }

  @Test
  void findNearby_shouldSortByDistanceThenIdLimitVendorsAndSortOffers() {
    var same = offset(0.2, 0);
    var first = vendorAt(same, "Twin A");
    var second = vendorAt(same, "Twin B");
    var nearest = vendorAt(offset(0.1, 0), "Nearest");
    var far = vendorAt(offset(0.9, 0), "Far");
    for (var vendor : List.of(first, second, nearest, far)) {
      sellable(vendor, brand, "12.5");
      sellable(vendor, brand, "6");
    }
    var twins =
        List.of(first, second).stream()
            // Postgres orders uuid bytewise, which is the order of the lowercase text form
            // (java.util.UUID#compareTo compares signed longs and can disagree).
            .sorted(java.util.Comparator.comparing(id -> id.value().toString()))
            .toList();

    var found = search(5000, brand.id(), null, 3);

    assertThat(found)
        .extracting(NearbyVendor::vendorId)
        .containsExactly(nearest, twins.get(0), twins.get(1));
    assertThat(found.getFirst().offers())
        .extracting(offer -> offer.sizeKg().stripTrailingZeros().toPlainString())
        .containsExactly("6", "12.5");
    assertThat(found.getFirst().name()).isEqualTo("PXG020 Nearest");
    assertThat(found.getFirst().addressText()).isEqualTo("PXG-020 test address");
    assertThat(found.getFirst().deliveryFeeAmount()).isEqualTo(Money.fcfa(500));
  }

  @Test
  void findNearby_shouldDependOnTheGivenNowOnly() {
    var vendor = vendorAt(offset(0.1, 0), "Timed");
    offer(vendor, brand, "6", true, LATER, false);

    assertThat(geoQueryPort.findNearby(criteria(5000, brand.id(), null, 30), NOW)).hasSize(1);
    assertThat(geoQueryPort.findNearby(criteria(5000, brand.id(), null, 30), LATER)).isEmpty();
  }

  @Test
  void findNearby_shouldBeServedByTheGistIndexOnVendorLocations() {
    var plan = explainVendorStepOverBulkVendors(criteria(2000, brand.id(), null, 30));

    assertThat(plan).contains("idx_vendors_location");
  }

  /**
   * Inserts 1 000 open vendors that all sell (so only the radius is selective, as in production),
   * then plans the vendor step with sequential scans disabled: on a small table the planner may
   * prefer a scan, but the index must at least be usable by the query. Everything happens in one
   * transaction that is rolled back, so the bulk rows never reach the other data tests.
   */
  private String explainVendorStepOverBulkVendors(NearbySearch search) {
    return jdbc.execute(
        (ConnectionCallback<String>)
            connection -> {
              var autoCommit = connection.getAutoCommit();
              connection.setAutoCommit(false);
              try {
                var single = new SingleConnectionDataSource(connection, true);
                var local = new JdbcTemplate(single);
                local.update(
                    """
                    WITH users AS (
                      INSERT INTO t_users (c_id, c_created_at)
                      SELECT gen_random_uuid(), NOW() FROM generate_series(1, 1000)
                      RETURNING c_id
                    ), vendors AS (
                      INSERT INTO t_vendors (c_id, c_user_id, c_name, c_phone, c_location,
                        c_is_station, c_is_active, c_is_open_now, c_reliability_score)
                      SELECT gen_random_uuid(), c_id, 'PXG020 bulk',
                        '237;6' || lpad((row_number() OVER ())::text, 8, '0'),
                        ST_SetSRID(ST_MakePoint(? + random() / 10, ? + random() / 10), 4326)
                          ::geography,
                        false, true, true, 0
                      FROM users
                      RETURNING c_id
                    )
                    INSERT INTO t_vendor_brands (c_id, c_vendor_id, c_brand_id, c_size_kg,
                      c_price_with_exchange, c_price_without_exchange, c_is_available,
                      c_available_until)
                    SELECT gen_random_uuid(), c_id, ?, 12.5, 'XAF;6500', 'XAF;25000', true, ?
                    FROM vendors
                    """,
                    centre.longitude(),
                    centre.latitude(),
                    brand.id().value(),
                    Timestamp.from(LATER));
                local.execute("ANALYZE t_vendors");
                local.execute("ANALYZE t_vendor_brands");
                local.execute("SET LOCAL enable_seqscan = off");
                var rows =
                    new NamedParameterJdbcTemplate(single)
                        .queryForList(
                            "EXPLAIN " + PostgisGeoQueryAdapter.VENDOR_STEP,
                            PostgisGeoQueryAdapter.parameters(search, NOW),
                            String.class);
                return String.join("\n", rows);
              } finally {
                connection.rollback();
                connection.setAutoCommit(autoCommit);
              }
            });
  }

  private List<NearbyVendor> search(int radius, BrandId brandId, BottleSize size, int limit) {
    return geoQueryPort.findNearby(criteria(radius, brandId, size, limit), NOW);
  }

  private NearbySearch criteria(int radius, BrandId brandId, BottleSize size, int limit) {
    return new NearbySearch(centre, radius, brandId, size, limit);
  }

  /** A point {@code northKm} north and {@code eastKm} east of the centre (east scaled by lat). */
  private GeoPoint offset(double northKm, double eastKm) {
    var cos = Math.cos(Math.toRadians(centre.latitude()));
    return GeoPoint.of(
        centre.latitude() + northKm * ONE_KM_IN_DEGREES,
        centre.longitude() + eastKm * ONE_KM_IN_DEGREES / cos);
  }

  private void sellable(VendorId vendor, Brand offered, String sizeKg) {
    offer(vendor, offered, sizeKg, true, LATER, false);
  }

  private void offer(
      VendorId vendor,
      Brand offered,
      String sizeKg,
      boolean available,
      Instant until,
      boolean removed) {
    jdbc.update(
        """
        INSERT INTO t_vendor_brands (c_id, c_vendor_id, c_brand_id, c_size_kg,
          c_price_with_exchange, c_price_without_exchange, c_is_available, c_available_until,
          c_deleted_at)
        VALUES (?, ?, ?, ?, 'XAF;3000', 'XAF;15000', ?, ?, ?)
        """,
        UUID.randomUUID(),
        vendor.value(),
        offered.id().value(),
        new BigDecimal(sizeKg),
        available,
        until == null ? null : Timestamp.from(until),
        removed ? Timestamp.from(NOW.minusSeconds(60)) : null);
  }

  private Brand persistBrand(String name) {
    var created = Brand.create(BrandName.from(name), CreatedAt.from(Instant.now()));
    unitOfWork.inTransaction(
        () -> {
          brandRepository.insert(created);
          return created;
        });
    return created;
  }

  /** An active, open vendor at {@code location}. */
  private VendorId vendorAt(GeoPoint location, String name) {
    var createdAt = CreatedAt.from(Instant.now());
    var user = User.createVendor(null, createdAt);
    var phone = "+237695" + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    var vendor =
        Vendor.of(
            user.getId(),
            VendorName.from("PXG020 " + name),
            PhoneNumber.from(phone),
            location,
            AddressText.from("PXG-020 test address"),
            false,
            DeliveryFeeType.from("flat"),
            Money.fcfa(500),
            true);
    onboardingRepository.insert(
        user,
        vendor,
        VendorSession.of(
            vendor.getId(),
            new VendorSessionTokenHash("geo-hash-" + UUID.randomUUID()),
            createdAt));
    jdbc.update("UPDATE t_vendors SET c_is_open_now = true WHERE c_id = ?", vendor.getId().value());
    return vendor.getId();
  }
}
