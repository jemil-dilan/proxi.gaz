/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static cm.jemil.proxi.gaz.application.usecase.VendorBrandFixtures.NOW;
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
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.audit.AuditTargetType;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorNotFoundException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandNotFoundException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RemoveVendorBrandUseCaseTest {

  private static final UserId ADMIN = UserId.generate();
  private static final VendorId VENDOR = VendorId.generate();
  private static final Instant LATER = NOW.plusSeconds(600);

  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final VendorBrandRepository vendorBrandRepository = mock(VendorBrandRepository.class);
  private final AuditLogPort auditLog = mock(AuditLogPort.class);
  private final Clock clock = mock(Clock.class);
  private final RemoveVendorBrandUseCase useCase =
      new RemoveVendorBrandUseCase(
          vendorRepository, vendorBrandRepository, auditLog, UnitOfWorkStubs.runningWork(), clock);

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(LATER);
    when(vendorRepository.findById(VENDOR)).thenReturn(mock(Vendor.class));
  }

  @Test
  void execute_shouldSoftDeleteTheOfferAndAuditIt() {
    var brandId = BrandId.generate();
    var current = VendorBrand.create(VENDOR, offer(brandId, "6", 3000, 15000), NOW);
    when(vendorBrandRepository.findCurrent(VENDOR, current.id())).thenReturn(Optional.of(current));

    useCase.execute(ADMIN, VENDOR, current.id());

    verify(vendorBrandRepository).remove(current, LATER);
    var captor = ArgumentCaptor.forClass(AuditEntry.class);
    verify(auditLog).record(captor.capture());
    var entry = captor.getValue();
    assertThat(entry.action()).isEqualTo(AuditAction.VENDOR_BRAND_REMOVED);
    assertThat(entry.targetType()).isEqualTo(AuditTargetType.VENDOR_BRAND);
    assertThat(entry.targetId()).isEqualTo(current.id().value());
    assertThat(entry.createdAt().value()).isEqualTo(LATER);
    assertThat(entry.metadata())
        .isEqualTo(AuditMetadata.vendorBrandRemoved(VENDOR.value(), brandId.value(), "6"));
  }

  @Test
  void execute_shouldReturn404WhenTheOfferIsNotCurrent() {
    var id = VendorBrandId.generate();

    assertThatThrownBy(() -> useCase.execute(ADMIN, VENDOR, id))
        .isInstanceOf(VendorBrandNotFoundException.class);
    verify(vendorBrandRepository, never()).remove(any(), any());
    verifyNoInteractions(auditLog);
  }

  @Test
  void execute_shouldReturn404ForAnUnknownVendor() {
    var unknown = VendorId.generate();
    when(vendorRepository.findById(unknown)).thenThrow(new VendorNotFoundException());
    var id = VendorBrandId.generate();

    assertThatThrownBy(() -> useCase.execute(ADMIN, unknown, id))
        .isInstanceOf(VendorNotFoundException.class);
    verifyNoInteractions(vendorBrandRepository, auditLog);
  }
}
