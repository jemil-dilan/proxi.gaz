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
import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.audit.AuditTargetType;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BrandNotUsableException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandNotFoundException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class UpdateVendorBrandUseCaseTest {

  private static final UserId ADMIN = UserId.generate();
  private static final VendorId VENDOR = VendorId.generate();
  private static final Instant LATER = NOW.plus(Duration.ofMinutes(10));

  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final BrandRepository brandRepository = mock(BrandRepository.class);
  private final VendorBrandRepository vendorBrandRepository = mock(VendorBrandRepository.class);
  private final AuditLogPort auditLog = mock(AuditLogPort.class);
  private final Clock clock = mock(Clock.class);
  private final UpdateVendorBrandUseCase useCase =
      new UpdateVendorBrandUseCase(
          vendorRepository,
          brandRepository,
          vendorBrandRepository,
          auditLog,
          UnitOfWorkStubs.runningWork(),
          clock);

  private Brand tradex;
  private VendorBrand current;

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(LATER);
    when(vendorRepository.findById(VENDOR)).thenReturn(mock(Vendor.class));
    tradex = brand("Tradex", true);
    when(brandRepository.findById(tradex.id())).thenReturn(Optional.of(tradex));
    current = VendorBrand.create(VENDOR, offer(tradex.id(), "12.5", 6500, 25000), NOW);
    when(vendorBrandRepository.findCurrent(VENDOR, current.id())).thenReturn(Optional.of(current));
  }

  @Test
  void execute_shouldReplaceTheOfferAndAuditThePriceChange() {
    var newOffer = offer(tradex.id(), "12.5", 7000, 25000);

    var details = useCase.execute(ADMIN, VENDOR, current.id(), newOffer);

    var updated = details.vendorBrand();
    assertThat(updated.id()).isEqualTo(current.id());
    assertThat(updated.offer()).isEqualTo(newOffer);
    assertThat(updated.updatedAt()).isEqualTo(LATER);
    assertThat(details.brandName()).isEqualTo(tradex.name());
    verify(vendorBrandRepository).update(updated);
    var captor = ArgumentCaptor.forClass(AuditEntry.class);
    verify(auditLog).record(captor.capture());
    var entry = captor.getValue();
    assertThat(entry.action()).isEqualTo(AuditAction.VENDOR_BRAND_UPDATED);
    assertThat(entry.targetType()).isEqualTo(AuditTargetType.VENDOR_BRAND);
    assertThat(entry.targetId()).isEqualTo(current.id().value());
    assertThat(entry.metadata())
        .isEqualTo(
            AuditMetadata.vendorBrandUpdated(
                VENDOR.value(), List.of("priceWithExchange"), 6500, 25000, 7000, 25000));
  }

  @Test
  void execute_shouldReturn404ForAnOfferOfAnotherVendorOrARemovedOne() {
    var unknown = VendorBrandId.generate();
    var newOffer = offer(tradex.id(), "12.5", 7000, 25000);

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, unknown, newOffer))
        .isInstanceOf(VendorBrandNotFoundException.class);
    verifyNoWrite();
  }

  @Test
  void execute_shouldRejectSwitchingToAnUnusableBrand() {
    var inactive = brand("Old Gas", false);
    when(brandRepository.findById(inactive.id())).thenReturn(Optional.of(inactive));
    var newOffer = offer(inactive.id(), "12.5", 7000, 25000);
    var id = current.id();

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, id, newOffer))
        .isInstanceOf(BrandNotUsableException.class);
    verifyNoWrite();
  }

  @Test
  void execute_shouldKeepEditingAnOfferWhoseBrandWasDeactivatedSinceItWasAdded() {
    var deactivated = new Brand(tradex.id(), tradex.name(), false, tradex.createdAt());
    when(brandRepository.findById(tradex.id())).thenReturn(Optional.of(deactivated));

    var details =
        useCase.execute(ADMIN, VENDOR, current.id(), offer(tradex.id(), "12.5", 6000, 25000));

    assertThat(details.vendorBrand().offer().priceWithExchange().amountFcfa()).isEqualTo(6000);
  }

  @Test
  void execute_shouldRejectMovingOntoABrandAndSizeTheVendorAlreadySells() {
    var newOffer = offer(tradex.id(), "6", 3000, 15000);
    when(vendorBrandRepository.existsOffer(VENDOR, tradex.id(), newOffer.size(), current.id()))
        .thenReturn(true);
    var id = current.id();

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, id, newOffer))
        .isInstanceOf(VendorBrandAlreadyExistsException.class);
    verifyNoWrite();
  }

  @Test
  void execute_shouldNotLookForDuplicatesWhenBrandAndSizeAreUnchanged() {
    useCase.execute(ADMIN, VENDOR, current.id(), offer(tradex.id(), "12.50", 6000, 25000));

    verify(vendorBrandRepository, never()).existsOffer(any(), any(), any(), any());
  }

  private void verifyNoWrite() {
    verify(vendorBrandRepository, never()).update(any(VendorBrand.class));
    verifyNoInteractions(auditLog);
  }
}
