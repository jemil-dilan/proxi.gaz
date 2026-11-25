/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static cm.jemil.proxi.gaz.application.usecase.VendorOfferFixtures.NOW;
import static cm.jemil.proxi.gaz.application.usecase.VendorOfferFixtures.brand;
import static cm.jemil.proxi.gaz.application.usecase.VendorOfferFixtures.offer;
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
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.audit.AuditTargetType;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BrandNotUsableException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferNotFoundException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class UpdateVendorOfferUseCaseTest {

  private static final UserId ADMIN = UserId.generate();
  private static final VendorId VENDOR = VendorId.generate();
  private static final Instant LATER = NOW.plus(Duration.ofMinutes(10));

  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final BrandRepository brandRepository = mock(BrandRepository.class);
  private final VendorOfferRepository vendorOfferRepository = mock(VendorOfferRepository.class);
  private final AuditLogPort auditLog = mock(AuditLogPort.class);
  private final Clock clock = mock(Clock.class);
  private final UpdateVendorOfferUseCase useCase =
      new UpdateVendorOfferUseCase(
          vendorRepository,
          brandRepository,
          vendorOfferRepository,
          auditLog,
          UnitOfWorkStubs.runningWork(),
          clock);

  private Brand tradex;
  private VendorOffer current;

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(LATER);
    Vendor vendor = mock(Vendor.class);
    when(vendorRepository.findById(VENDOR)).thenReturn(vendor);
    tradex = brand("Tradex", true);
    when(brandRepository.findById(tradex.id())).thenReturn(Optional.of(tradex));
    current = VendorOffer.create(VENDOR, offer(tradex.id(), "12.5", 6500, 25000), NOW);
    when(vendorOfferRepository.findCurrent(VENDOR, current.id())).thenReturn((current));
  }

  @Test
  void execute_shouldReplaceTheOfferAndAuditThePriceChange() {
    var newOffer = offer(tradex.id(), "12.5", 7000, 25000);
    var previous = current.terms();

    useCase.execute(ADMIN, VENDOR, current.id(), newOffer);

    verify(vendorOfferRepository).update(current);
    assertThat(current.terms()).isEqualTo(newOffer);
    assertThat(current.updatedAt()).isEqualTo(LATER);

    var captor = ArgumentCaptor.forClass(AuditEntry.class);
    verify(auditLog).record(captor.capture());
    var entry = captor.getValue();
    assertThat(entry.action()).isEqualTo(AuditAction.VENDOR_BRAND_UPDATED);
    assertThat(entry.targetType()).isEqualTo(AuditTargetType.VENDOR_BRAND);
    assertThat(entry.targetId()).isEqualTo(current.id().value());
    assertThat(entry.metadata())
        .isEqualTo(
            AuditMetadata.vendorBrandUpdated(
                VENDOR.value(),
                List.of("priceWithExchange"),
                previous.priceWithExchange(),
                previous.priceWithoutExchange(),
                newOffer.priceWithExchange(),
                newOffer.priceWithoutExchange()));
  }

  @Test
  void execute_shouldReturn404ForAnOfferOfAnotherVendorOrARemovedOne() {
    var unknown = VendorOfferId.generate();
    var newOffer = offer(tradex.id(), "12.5", 7000, 25000);
    when(vendorOfferRepository.findCurrent(VENDOR, unknown))
        .thenThrow(new VendorOfferNotFoundException());

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, unknown, newOffer))
        .isInstanceOf(VendorOfferNotFoundException.class);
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
  void execute_shouldRejectMovingOntoABrandAndSizeTheVendorAlreadySells() {
    var newOffer = offer(tradex.id(), "6", 3000, 15000);
    when(vendorOfferRepository.existsOffer(VENDOR, tradex.id(), newOffer.size(), current.id()))
        .thenReturn(true);
    var id = current.id();

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, id, newOffer))
        .isInstanceOf(VendorOfferAlreadyExistsException.class);
    verifyNoWrite();
  }

  @Test
  void execute_shouldNotLookForDuplicatesWhenBrandAndSizeAreUnchanged() {
    useCase.execute(ADMIN, VENDOR, current.id(), offer(tradex.id(), "12.50", 6000, 25000));

    verify(vendorOfferRepository, never()).existsOffer(any(), any(), any(), any());
  }

  private void verifyNoWrite() {
    verify(vendorOfferRepository, never()).update(any(VendorOffer.class));
    verifyNoInteractions(auditLog);
  }
}
