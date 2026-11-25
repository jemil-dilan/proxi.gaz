/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.UserRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorOnboardingRepository;
import cm.jemil.proxi.gaz.application.usecase.AddVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.RemoveVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorOfferUseCase;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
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
import cm.jemil.proxi.gaz.domain.vendor.VendorSessionTokenHash;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferNotFoundException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@Tag("data")
@SpringBootTest
@ActiveProfiles("data_test")
class VendorOfferRepositoryDataTest {

  private static final String INSERT_ROW =
      """
      INSERT INTO t_vendor_brands (c_id, c_vendor_id, c_brand_id, c_size_kg,
        c_price_with_exchange, c_price_without_exchange)
      VALUES (?, ?, ?, ?, 'XAF;' || ?, 'XAF;' || ?)
      """;

  @Autowired private VendorOfferRepository vendorOfferRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private VendorOnboardingRepository onboardingRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private UnitOfWork unitOfWork;
  @Autowired private AddVendorOfferUseCase addVendorOffer;
  @Autowired private UpdateVendorOfferUseCase updateVendorOffer;
  @Autowired private RemoveVendorOfferUseCase removeVendorOffer;
  @Autowired private JdbcTemplate jdbc;

  private VendorId vendor;
  private Brand alpha;
  private Brand bravo;

  @BeforeEach
  void setUp() {
    vendor = persistVendor();
    var suffix = UUID.randomUUID().toString().substring(0, 8);
    bravo = persistBrand("pxg016-" + suffix + " bravo");
    alpha = persistBrand("PXG016-" + suffix + " Alpha");
  }

  @Test
  void schema_shouldLinkOffersToTheCatalogueAndNoLongerStoreAFreeTextName() {
    var columns =
        jdbc.queryForList(
            "SELECT column_name FROM information_schema.columns WHERE table_name ="
                + " 't_vendor_brands'",
            String.class);

    assertThat(columns)
        .contains("c_brand_id", "c_created_at", "c_updated_at", "c_deleted_at")
        .doesNotContain("c_brand_name");
    var unknownBrand = UUID.randomUUID();
    assertThatThrownBy(() -> insertRow(unknownBrand, "6", 3000, 15000))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("fk_vendor_brands_brand");
  }

  @Test
  void checks_shouldRejectNonPositivePricesAndOutOfRangeSizes() {
    var brand = alpha.id().value();

    assertThatThrownBy(() -> insertRow(brand, "6", 0, 15000))
        .hasMessageContaining("ck_vendor_brands_prices_positive");
    assertThatThrownBy(() -> insertRow(brand, "6", 3000, -1))
        .hasMessageContaining("ck_vendor_brands_prices_format");
    assertThatThrownBy(() -> insertText(brand, "XAF;3000", "EUR;15000"))
        .hasMessageContaining("ck_vendor_brands_prices_same_currency");
    assertThatThrownBy(() -> insertText(brand, "XAF;3000", "15000"))
        .hasMessageContaining("ck_vendor_brands_prices_format");
    assertThatThrownBy(() -> insertRow(brand, "0", 3000, 15000))
        .hasMessageContaining("ck_vendor_brands_size_range");
    assertThatThrownBy(() -> insertRow(brand, "50.5", 3000, 15000))
        .hasMessageContaining("ck_vendor_brands_size_range");
  }

  @Test
  void uniqueIndex_shouldApplyToCurrentOffersOnly() {
    var brand = alpha.id().value();
    var first = insertRow(brand, "12.5", 6500, 25000);

    assertThatThrownBy(() -> insertRow(brand, "12.50", 7000, 26000))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining(JpaVendorOfferRepository.UNIQUE_CURRENT_OFFER_INDEX);
    jdbc.update("UPDATE t_vendor_brands SET c_deleted_at = NOW() WHERE c_id = ?", first);
    assertThat(insertRow(brand, "12.5", 7000, 26000)).isNotNull();
  }

  @Test
  void insert_shouldMapADuplicateThatSlipsPastTheExistenceCheckToTheDomainException() {
    var now = Instant.now();
    insertInTransaction(VendorOffer.create(vendor, offer(alpha, "6", 3000, 15000), now));
    var duplicate = VendorOffer.create(vendor, offer(alpha, "6.00", 3100, 15500), now);

    assertThatThrownBy(() -> insertInTransaction(duplicate))
        .isInstanceOf(VendorOfferAlreadyExistsException.class);
  }

  @Test
  void roundTrip_shouldKeepEveryFieldAndFindOnlyTheVendorsCurrentOffers() {
    var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    var link = VendorOffer.create(vendor, offer(alpha, "12.5", 6500, 25000), now);
    insertInTransaction(link);

    assertThat(vendorOfferRepository.findCurrent(vendor, link.id())).isEqualTo(link);
    assertThat(vendorOfferRepository.findCurrentById(link.id())).isEqualTo(link);
    var otherVendor = persistVendor();
    assertThatThrownBy(() -> vendorOfferRepository.findCurrent(otherVendor, link.id()))
        .isInstanceOf(VendorOfferNotFoundException.class);
    assertThat(vendorOfferRepository.existsOffer(vendor, alpha.id(), link.terms().size(), null))
        .isTrue();
    assertThat(
            vendorOfferRepository.existsOffer(vendor, alpha.id(), link.terms().size(), link.id()))
        .isFalse();

    var stored = vendorOfferRepository.findCurrent(vendor, link.id());
    assertThat(stored.terms()).isEqualTo(link.terms());
    assertThat(stored.createdAt()).isEqualTo(link.createdAt());
    assertThat(stored.deletedAt()).isEmpty();

    removeInTransaction(stored, now.plusSeconds(1));

    assertThatThrownBy(() -> vendorOfferRepository.findCurrentById(link.id()))
        .isInstanceOf(VendorOfferNotFoundException.class);
    assertThat(vendorOfferRepository.existsOffer(vendor, alpha.id(), link.terms().size(), null))
        .isFalse();
    assertThat(
            jdbc.queryForObject(
                "SELECT c_is_available FROM t_vendor_brands WHERE c_id = ?",
                Boolean.class,
                link.id().value()))
        .isFalse();
    assertThatThrownBy(() -> vendorOfferRepository.findCurrent(vendor, link.id()))
        .isInstanceOf(VendorOfferNotFoundException.class);
  }

  @Test
  void roundTrip_shouldKeepTheCurrencyAndItsDecimals() {
    var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    var terms =
        new OfferTerms(
            alpha.id(),
            BottleSize.of(new BigDecimal("6")),
            Price.of(new BigDecimal("4.50"), Currency.EUR),
            Price.of(new BigDecimal("22"), Currency.EUR),
            false,
            null);
    var link = VendorOffer.create(vendor, terms, now);
    insertInTransaction(link);

    var stored = vendorOfferRepository.findCurrent(vendor, link.id());

    assertThat(stored.terms()).isEqualTo(terms);
    assertThat(stored.terms().priceWithoutExchange().amount()).isEqualByComparingTo("22.00");
  }

  @Test
  void update_shouldMapADuplicateThatSlipsPastTheExistenceCheckToTheDomainException() {
    var now = Instant.now();
    insertInTransaction(VendorOffer.create(vendor, offer(alpha, "6", 3000, 15000), now));
    var other = VendorOffer.create(vendor, offer(alpha, "12.5", 6500, 25000), now);
    insertInTransaction(other);
    other.replace(offer(alpha, "6", 3100, 15500), now);

    assertThatThrownBy(
            () ->
                unitOfWork.inTransaction(
                    () -> {
                      vendorOfferRepository.update(other);
                      return other;
                    }))
        .isInstanceOf(VendorOfferAlreadyExistsException.class);
  }

  @Test
  void findCurrentByVendor_shouldSortByBrandNameIgnoringCaseThenSizeAndCarryTheName() {
    var now = Instant.now();
    insertInTransaction(VendorOffer.create(vendor, offer(bravo, "6", 3000, 15000), now));
    insertInTransaction(VendorOffer.create(vendor, offer(alpha, "12.5", 6500, 25000), now));
    insertInTransaction(VendorOffer.create(vendor, offer(alpha, "6", 3000, 15000), now));
    var removed = VendorOffer.create(vendor, offer(bravo, "12.5", 6500, 25000), now);
    insertInTransaction(removed);
    removeInTransaction(removed, now.plusSeconds(1));

    var listed = vendorOfferRepository.findCurrentByVendor(vendor);

    assertThat(listed)
        .extracting(
            details ->
                details.getBrandName()
                    + " "
                    + details.getSize().stripTrailingZeros().toPlainString())
        .containsExactly(
            alpha.name().value() + " 6",
            alpha.name().value() + " 12.5",
            bravo.name().value() + " 6");
  }

  @Test
  void useCases_shouldCommitEachChangeWithItsAuditRow() {
    var admin = persistAdmin();
    var added = addVendorOffer.execute(admin, vendor, offer(alpha, "12.5", 6500, 25000));
    updateVendorOffer.execute(
        admin, vendor, VendorOfferId.from(added), offer(alpha, "12.5", 7000, 25000));
    removeVendorOffer.execute(admin, vendor, VendorOfferId.from(added));

    var actions =
        jdbc.queryForList(
            "SELECT c_action FROM t_admin_audit_log WHERE c_target_type = 'VENDOR_BRAND'"
                + " AND c_target_id = ? ORDER BY c_created_at, c_seq",
            String.class,
            added);
    assertThat(actions)
        .containsExactly("VENDOR_BRAND_ADDED", "VENDOR_BRAND_UPDATED", "VENDOR_BRAND_REMOVED");
    var price =
        jdbc.queryForObject(
            "SELECT c_metadata ->> 'previousPriceWithExchange' FROM t_admin_audit_log"
                + " WHERE c_target_id = ? AND c_action = 'VENDOR_BRAND_UPDATED'",
            String.class,
            added);
    assertThat(price).isEqualTo("6500");
    assertThat(vendorOfferRepository.findCurrentByVendor(vendor)).isEmpty();
  }

  private UUID insertRow(UUID brandId, String sizeKg, int withExchange, int withoutExchange) {
    var id = UUID.randomUUID();
    jdbc.update(
        INSERT_ROW,
        id,
        vendor.value(),
        brandId,
        new BigDecimal(sizeKg),
        withExchange,
        withoutExchange);
    return id;
  }

  private UUID insertText(UUID brandId, String withExchange, String withoutExchange) {
    var id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO t_vendor_brands (c_id, c_vendor_id, c_brand_id, c_size_kg,
          c_price_with_exchange, c_price_without_exchange)
        VALUES (?, ?, ?, 6, ?, ?)
        """,
        id,
        vendor.value(),
        brandId,
        withExchange,
        withoutExchange);
    return id;
  }

  private void insertInTransaction(VendorOffer vendorOffer) {
    unitOfWork.inTransaction(
        () -> {
          vendorOfferRepository.insert(vendorOffer);
          return vendorOffer;
        });
  }

  private void removeInTransaction(VendorOffer vendorOffer, Instant at) {
    vendorOffer.remove(at);
    unitOfWork.inTransaction(
        () -> {
          vendorOfferRepository.remove(vendorOffer);
          return vendorOffer;
        });
  }

  private static OfferTerms offer(
      Brand brand, String sizeKg, int withExchange, int withoutExchange) {
    return new OfferTerms(
        brand.id(),
        BottleSize.of(new BigDecimal(sizeKg)),
        Price.fcfa(withExchange),
        Price.fcfa(withoutExchange),
        true,
        Instant.now().plus(Duration.ofHours(4)).truncatedTo(ChronoUnit.MICROS));
  }

  private Brand persistBrand(String name) {
    var brand = Brand.create(BrandName.from(name), CreatedAt.from(Instant.now()));
    unitOfWork.inTransaction(
        () -> {
          brandRepository.insert(brand);
          return brand;
        });
    return brand;
  }

  private UserId persistAdmin() {
    var admin =
        User.createAdmin(
            Email.from("vendor-brand-" + UUID.randomUUID() + "@example.test"),
            PasswordHash.from("{noop}irrelevant"),
            CreatedAt.from(Instant.now()));
    userRepository.insert(admin);
    return admin.getId();
  }

  private VendorId persistVendor() {
    var createdAt = CreatedAt.from(Instant.now());
    var user = User.createVendor(null, createdAt);
    var phone = "+237698" + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    var vendorEntity =
        Vendor.of(
            user.getId(),
            VendorName.from("Vendor Brand Data Vendor"),
            PhoneNumber.from(phone),
            GeoPoint.of(4.051, 9.702),
            AddressText.from("Akwa"),
            false,
            DeliveryFeeType.from("flat"),
            Money.fcfa(500),
            true);
    onboardingRepository.insert(
        user,
        vendorEntity,
        VendorSession.of(
            vendorEntity.getId(),
            new VendorSessionTokenHash("vendor-brand-hash-" + UUID.randomUUID()),
            createdAt));
    return vendorEntity.getId();
  }
}
