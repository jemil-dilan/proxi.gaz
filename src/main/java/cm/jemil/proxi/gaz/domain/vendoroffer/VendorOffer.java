/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.shared.BusinessDay;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * A vendor's offer of one catalogue brand and bottle size (PXG-016). An entity: two instances are
 * the same offer when they share an id, whatever their terms. Its terms change only through {@link
 * #replace}, {@link #switchAvailability} and {@link #remove}; removal is soft, and the repository
 * never loads a removed offer again.
 */
public final class VendorOffer {

  private final VendorOfferId id;
  private final VendorId vendorId;
  private final CreatedAt createdAt;
  private OfferTerms terms;
  private Instant updatedAt;
  private @Nullable Instant deletedAt;

  private VendorOffer(
      VendorOfferId id,
      VendorId vendorId,
      OfferTerms terms,
      CreatedAt createdAt,
      Instant updatedAt,
      @Nullable Instant deletedAt) {
    if (id == null || vendorId == null || terms == null || createdAt == null || updatedAt == null) {
      throw new InvalidDomainValueException("vendor offer fields must not be null");
    }
    this.id = id;
    this.vendorId = vendorId;
    this.terms = terms;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.deletedAt = deletedAt;
  }

  /** A new offer; its terms must be sellable at {@code now}. */
  public static VendorOffer create(VendorId vendorId, OfferTerms terms, Instant now) {
    terms.requireSellableAt(now);
    return new VendorOffer(
        VendorOfferId.generate(), vendorId, terms, CreatedAt.from(now), now, null);
  }

  /** Rebuilds a stored offer as it was saved; no time-based rule is checked again. */
  public static VendorOffer reconstitute(
      VendorOfferId id,
      VendorId vendorId,
      OfferTerms terms,
      CreatedAt createdAt,
      Instant updatedAt,
      @Nullable Instant deletedAt) {
    return new VendorOffer(id, vendorId, terms, createdAt, updatedAt, deletedAt);
  }

  /** Full replacement of the terms; identity, vendor and creation time are kept. */
  public void replace(OfferTerms newTerms, Instant now) {
    requireNotRemoved();
    newTerms.requireSellableAt(now);
    this.terms = newTerms;
    this.updatedAt = now;
  }

  /**
   * The vendor switches the offer on or off (PXG-065); brand, size and prices are kept. Switched on
   * without an end, the offer stays sellable until the end of the business day in Africa/Douala.
   */
  public void switchAvailability(boolean available, @Nullable Instant availableUntil, Instant now) {
    var until = available && availableUntil == null ? BusinessDay.endOfDay(now) : availableUntil;
    replace(terms.withAvailability(available, until), now);
  }

  /** Soft delete: the offer is switched off and stamped with {@code removedAt}. */
  public void remove(Instant removedAt) {
    requireNotRemoved();
    this.terms = terms.deactivated();
    this.updatedAt = removedAt;
    this.deletedAt = removedAt;
  }

  public boolean isRemoved() {
    return deletedAt != null;
  }

  public VendorOfferId id() {
    return id;
  }

  public VendorId vendorId() {
    return vendorId;
  }

  public OfferTerms terms() {
    return terms;
  }

  public boolean isAvailable() {
    return terms.available();
  }

  public CreatedAt createdAt() {
    return createdAt;
  }

  public Instant updatedAt() {
    return updatedAt;
  }

  public Optional<Instant> deletedAt() {
    return Optional.ofNullable(deletedAt);
  }

  private void requireNotRemoved() {
    if (isRemoved()) {
      throw new InvalidDomainValueException("a removed vendor offer cannot change");
    }
  }

  @Override
  public boolean equals(Object o) {
    if (o == null || getClass() != o.getClass()) return false;
    VendorOffer that = (VendorOffer) o;
    return Objects.equals(id, that.id);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }
}
