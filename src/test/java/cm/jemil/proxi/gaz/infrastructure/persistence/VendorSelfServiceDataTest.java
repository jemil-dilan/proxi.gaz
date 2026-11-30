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
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorOnboardingRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.application.usecase.AddVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetOwnVendorBrandAvailabilityUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorOpenStatusUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorUseCase;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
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
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;

@Tag("data")
@SpringBootTest
@ActiveProfiles("data_test")
class VendorSelfServiceDataTest {

  @Autowired private VendorOnboardingRepository onboardingRepository;
  @Autowired private VendorRepository vendorRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private UnitOfWork unitOfWork;
  @Autowired private VendorActivityLogPort activityLog;
  @Autowired private AddVendorOfferUseCase addVendorOffer;
  @Autowired private SetOwnVendorBrandAvailabilityUseCase setAvailability;
  @Autowired private SetVendorOpenStatusUseCase setOpenStatus;
  @Autowired private UpdateVendorUseCase updateVendor;
  @Autowired private JdbcTemplate jdbc;

  private Vendor vendor;

  @BeforeEach
  void setUp() {
    vendor = persistVendor();
  }

  @Test
  void schema_shouldKeepOpenNowOnTheVendorOnly() {
    assertThat(columns("t_vendors")).contains("c_is_open_now");
    assertThat(columns("t_vendor_brands")).doesNotContain("c_is_open_now");
    assertThat(
            jdbc.queryForObject(
                "SELECT c_is_open_now FROM t_vendors WHERE c_id = ?",
                Boolean.class,
                vendor.getId().value()))
        .isFalse();
  }

  @Test
  void openStatus_shouldPersistWithItsActivityRowAndSurviveAnAdminProfileUpdate() {
    setOpenStatus.execute(vendor.getId(), true);

    assertThat(vendorRepository.findById(vendor.getId()).isOpenNow()).isTrue();
    assertThat(activity(vendor.getId()))
        .isEqualTo("VENDOR_OPEN_STATUS_CHANGED {\"isOpenNow\": true, \"previousOpenNow\": false}");

    updateVendor.execute(
        persistAdmin(),
        new UpdateVendorUseCase.Command(
            vendor.getId(),
            null,
            VendorName.from("Renamed Self Service Vendor"),
            vendor.getPhone(),
            vendor.getLocation(),
            vendor.getAddressText(),
            vendor.isStation(),
            vendor.getDeliveryFeeType(),
            vendor.getDeliveryFeeAmount()));

    assertThat(vendorRepository.findById(vendor.getId()).isOpenNow()).isTrue();
    assertThat(vendorRepository.findViewById(vendor.getId()).getIsOpenNow()).isTrue();
  }

  @Test
  void availability_shouldChangeOnlyTheSwitchAndLogItWithTheOffer() {
    var brand = Brand.create(BrandName.from("PXG065 " + UUID.randomUUID()), now());
    unitOfWork.inTransaction(
        () -> {
          brandRepository.insert(brand);
          return brand;
        });
    var offer =
        new OfferTerms(
            brand.id(),
            BottleSize.of(new BigDecimal("6")),
            Price.fcfa(3000),
            Price.fcfa(15000),
            false,
            null);
    var added = VendorOfferId.from(addVendorOffer.execute(persistAdmin(), vendor.getId(), offer));

    setAvailability.execute(vendor.getId(), added, true, null);

    var row =
        jdbc.queryForMap(
            "SELECT c_is_available, c_available_until, c_price_with_exchange,"
                + " c_price_without_exchange FROM t_vendor_brands WHERE c_id = ?",
            added.value());
    assertThat(row.get("c_is_available")).isEqualTo(true);
    assertThat(row.get("c_available_until")).isNotNull();
    assertThat(row.get("c_price_with_exchange")).isEqualTo("XAF;3000");
    assertThat(row.get("c_price_without_exchange")).isEqualTo("XAF;15000");
    assertThat(((java.sql.Timestamp) row.get("c_available_until")).toInstant())
        .isAfter(Instant.now());
    assertThat(
            jdbc.queryForObject(
                "SELECT c_target_id FROM t_vendor_activity_log WHERE c_vendor_id = ?"
                    + " AND c_action = 'VENDOR_AVAILABILITY_CHANGED'",
                UUID.class,
                vendor.getId().value()))
        .isEqualTo(added.value());
  }

  @Test
  void record_shouldRefuseToWriteOutsideABusinessTransaction() {
    var entry = VendorActivityEntry.openStatus(vendor.getId(), false, true, now());

    assertThatThrownBy(() -> activityLog.record(entry))
        .isInstanceOf(IllegalTransactionStateException.class);
  }

  private String activity(VendorId vendorId) {
    return jdbc.queryForObject(
        "SELECT c_action || ' ' || c_metadata::text FROM t_vendor_activity_log"
            + " WHERE c_vendor_id = ? ORDER BY c_seq DESC LIMIT 1",
        String.class,
        vendorId.value());
  }

  private java.util.List<String> columns(String table) {
    return jdbc.queryForList(
        "SELECT column_name FROM information_schema.columns WHERE table_name = ?",
        String.class,
        table);
  }

  private static CreatedAt now() {
    return CreatedAt.from(Instant.now());
  }

  private UserId persistAdmin() {
    var admin =
        User.createAdmin(
            Email.from("self-service-" + UUID.randomUUID() + "@example.test"),
            PasswordHash.from("{noop}irrelevant"),
            now());
    userRepository.insert(admin);
    return admin.getId();
  }

  private Vendor persistVendor() {
    var createdAt = now();
    var user = User.createVendor(null, createdAt);
    var phone = "+237697" + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    var created =
        Vendor.of(
            user.getId(),
            VendorName.from("Self Service Vendor"),
            PhoneNumber.from(phone),
            GeoPoint.of(4.051, 9.702),
            AddressText.from("Akwa"),
            false,
            DeliveryFeeType.from("flat"),
            Money.fcfa(500),
            true);
    onboardingRepository.insert(
        user,
        created,
        VendorSession.of(
            created.getId(),
            new VendorSessionTokenHash("self-service-hash-" + UUID.randomUUID()),
            createdAt));
    return created;
  }
}
