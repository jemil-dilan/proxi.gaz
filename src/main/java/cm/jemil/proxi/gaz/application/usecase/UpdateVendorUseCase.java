/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.AuditLogPort;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.UserRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.audit.AuditAction;
import cm.jemil.proxi.gaz.domain.audit.AuditEntry;
import cm.jemil.proxi.gaz.domain.audit.AuditMetadata;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.Email;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.user.EmailAlreadyUsedException;
import cm.jemil.proxi.gaz.domain.user.User;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import java.util.ArrayList;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
public class UpdateVendorUseCase {
  private final VendorRepository repository;
  private final UserRepository userRepository;
  private final AuditLogPort auditLog;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public void execute(UserId adminUserId, Command command) {
    unitOfWork.inTransaction(
        () -> {
          var vendor = repository.findById(command.vendorId());
          var user = owningUser(vendor);
          var updatedVendor =
              Vendor.reconstitute(
                  vendor.getId(),
                  vendor.getUserId(),
                  command.name(),
                  command.phone(),
                  command.geoPoint(),
                  command.addressText(),
                  command.isStation(),
                  command.deliveryFeeType(),
                  command.deliveryFeeAmount(),
                  vendor.isActive());

          var emailChanged = !Objects.equals(user.email().orElse(null), command.email());
          if (emailChanged) {
            requireEmailAvailableTo(user, command.email());
            user.changeEmail(command.email());
            userRepository.update(user);
          }

          updatedVendor.changeOpenStatus(vendor.isOpenNow());
          repository.update(updatedVendor);

          var changedFields = new ArrayList<>(vendor.profileChangesTo(updatedVendor));
          if (emailChanged) {
            changedFields.add("email");
          }
          auditLog.record(
              AuditEntry.vendor(
                  adminUserId,
                  AuditAction.VENDOR_UPDATED,
                  vendor.id(),
                  AuditMetadata.updated(changedFields),
                  CreatedAt.from(clock.now())));
          return updatedVendor;
        });
  }

  private User owningUser(Vendor vendor) {
    return userRepository.findById(vendor.getUserId());
  }

  /** A new email must not already identify another account. */
  private void requireEmailAvailableTo(User user, @Nullable Email email) {
    if (email == null) {
      return;
    }
    userRepository
        .findByEmail(email)
        .filter(existing -> !existing.getId().equals(user.getId()))
        .ifPresent(
            _ -> {
              throw new EmailAlreadyUsedException();
            });
  }

  public record Command(
      VendorId vendorId,
      @Nullable Email email,
      VendorName name,
      PhoneNumber phone,
      GeoPoint geoPoint,
      AddressText addressText,
      Boolean isStation,
      DeliveryFeeType deliveryFeeType,
      Money deliveryFeeAmount) {}
}
