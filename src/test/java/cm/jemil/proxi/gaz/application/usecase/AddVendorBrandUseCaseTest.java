/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static cm.jemil.proxi.gaz.application.usecase.VendorBrandFixtures.NOW;
import static cm.jemil.proxi.gaz.application.usecase.VendorBrandFixtures.brand;
import static cm.jemil.proxi.gaz.application.usecase.VendorBrandFixtures.offer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.AuditLogPort;
import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.audit.AuditTargetType;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorNotFoundException;
import cm.jemil.proxi.gaz.domain.vendorbrand.BottleSize;
import cm.jemil.proxi.gaz.domain.vendorbrand.BrandNotUsableException;
import cm.jemil.proxi.gaz.domain.vendorbrand.Price;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandOffer;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AddVendorBrandUseCaseTest {

  private static final UserId ADMIN = UserId.generate();
  private static final VendorId VENDOR = VendorId.generate();

  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final BrandRepository brandRepository = mock(BrandRepository.class);
  private final VendorBrandRepository vendorBrandRepository = mock(VendorBrandRepository.class);
  private final AuditLogPort auditLog = mock(AuditLogPort.class);
  private final Clock clock = mock(Clock.class);
  private final AddVendorBrandUseCase useCase =
      new AddVendorBrandUseCase(
          vendorRepository,
          brandRepository,
          vendorBrandRepository,
          auditLog,
          UnitOfWorkStubs.runningWork(),
          clock);

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(NOW);
    when(vendorRepository.findById(VENDOR)).thenReturn(mock(Vendor.class));
  }

  @Test
  void execute_shouldStoreTheOfferWithTheBrandNameAndAuditIt() {
    var tradex = brand("Tradex", true);
    when(brandRepository.findById(tradex.id())).thenReturn(Optional.of(tradex));
    var offer = offer(tradex.id(), "12.5", 6500, 25000);

    var details = useCase.execute(ADMIN, VENDOR, offer);

    var link = details.vendorBrand();
    assertThat(details.brandName()).isEqualTo(tradex.name());
    assertThat(link.vendorId()).isEqualTo(VENDOR);
    assertThat(link.offer()).isEqualTo(offer);
    assertThat(link.createdAt().value()).isEqualTo(NOW);
    verify(vendorBrandRepository).insert(link);
    var captor = ArgumentCaptor.forClass(AuditEntry.class);
    verify(auditLog).record(captor.capture());
    var entry = captor.getValue();
    assertThat(entry.adminUserId()).isEqualTo(ADMIN);
    assertThat(entry.action()).isEqualTo(AuditAction.VENDOR_BRAND_ADDED);
    assertThat(entry.targetType()).isEqualTo(AuditTargetType.VENDOR_BRAND);
    assertThat(entry.targetId()).isEqualTo(link.id().value());
    assertThat(entry.metadata())
        .isEqualTo(
            AuditMetadata.vendorBrandAdded(
                VENDOR.value(), tradex.id().value(), "12.5", 6500, 25000, true));
  }

  @Test
  void execute_shouldReturn404ForAnUnknownVendor() {
    var unknown = VendorId.generate();
    when(vendorRepository.findById(unknown)).thenThrow(new VendorNotFoundException());
    var offer = offer(BrandId.generate(), "6", 3000, 15000);

    assertThatThrownBy(() -> useCase.execute(ADMIN, unknown, offer))
        .isInstanceOf(VendorNotFoundException.class);
    verifyNoWrite();
  }

  @Test
  void execute_shouldRejectAnUnknownOrInactiveBrand() {
    var inactive = brand("Old Gas", false);
    when(brandRepository.findById(inactive.id())).thenReturn(Optional.of(inactive));
    var unknownOffer = offer(BrandId.generate(), "6", 3000, 15000);
    var inactiveOffer = offer(inactive.id(), "6", 3000, 15000);

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, unknownOffer))
        .isInstanceOf(BrandNotUsableException.class);
    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, inactiveOffer))
        .isInstanceOf(BrandNotUsableException.class);
    verifyNoWrite();
  }

  @Test
  void execute_shouldRejectABrandAndSizeTheVendorAlreadySells() {
    var tradex = brand("Tradex", true);
    when(brandRepository.findById(tradex.id())).thenReturn(Optional.of(tradex));
    var offer = offer(tradex.id(), "12.5", 6500, 25000);
    when(vendorBrandRepository.existsOffer(VENDOR, tradex.id(), offer.size(), null))
        .thenReturn(true);

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, offer))
        .isInstanceOf(VendorBrandAlreadyExistsException.class);
    verifyNoWrite();
  }

  @Test
  void execute_shouldRejectAnAvailableOfferWithoutAFutureEndBeforeAnyLookup() {
    var expired =
        new VendorBrandOffer(
            BrandId.generate(),
            BottleSize.of(BigDecimal.TEN),
            Price.fcfa(3000),
            Price.fcfa(15000),
            true,
            NOW);

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, expired))
        .isInstanceOf(InvalidDomainValueException.class);
    verifyNoInteractions(vendorRepository, brandRepository);
    verifyNoWrite();
  }

  private void verifyNoWrite() {
    verify(vendorBrandRepository, never()).insert(any(VendorBrand.class));
    verifyNoInteractions(auditLog);
  }
}
