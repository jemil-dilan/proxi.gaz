/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendorbrand.BottleSize;
import cm.jemil.proxi.gaz.domain.vendorbrand.Price;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandDetails;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandNotFoundException;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandOffer;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@RequiredArgsConstructor
class JpaVendorBrandRepository implements VendorBrandRepository {

  static final String UNIQUE_CURRENT_OFFER_INDEX = "uq_vendor_brands_current_offer";

  /** Stands for "exclude nothing": random ids never collide with it in practice. */
  private static final UUID NO_EXCLUSION = new UUID(0L, 0L);

  private final VendorBrandSpringRepository springRepository;

  /** Flushes so a concurrent duplicate surfaces here as a domain exception, not at commit. */
  @Override
  public void insert(VendorBrand vendorBrand) {
    save(toJpa(vendorBrand, new VendorBrandJpa()));
  }

  @Override
  public void update(VendorBrand vendorBrand) {
    var row =
        springRepository
            .findCurrent(vendorBrand.vendorId().value(), vendorBrand.id().value())
            .orElseThrow(VendorBrandNotFoundException::new);
    save(toJpa(vendorBrand, row));
  }

  @Override
  @Transactional(readOnly = true)
  public boolean existsOffer(
      VendorId vendorId, BrandId brandId, BottleSize size, @Nullable VendorBrandId except) {
    return springRepository.existsCurrentOffer(
        vendorId.value(),
        brandId.value(),
        size.kg(),
        except == null ? NO_EXCLUSION : except.value());
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<VendorBrand> findCurrent(VendorId vendorId, VendorBrandId id) {
    return springRepository
        .findCurrent(vendorId.value(), id.value())
        .map(JpaVendorBrandRepository::toDomain);
  }

  @Override
  public void remove(VendorBrand vendorBrand, Instant removedAt) {
    var row =
        springRepository
            .findCurrent(vendorBrand.vendorId().value(), vendorBrand.id().value())
            .orElseThrow(VendorBrandNotFoundException::new);
    row.setAvailable(false);
    row.setAvailableUntil(null);
    row.setDeletedAt(removedAt);
    row.setUpdatedAt(removedAt);
    springRepository.saveAndFlush(row);
  }

  @Override
  @Transactional(readOnly = true)
  public List<VendorBrandDetails> findCurrentByVendor(VendorId vendorId) {
    return springRepository.findCurrentByVendor(vendorId.value()).stream()
        .map(row -> new VendorBrandDetails(toDomain(row.offer()), BrandName.from(row.brandName())))
        .toList();
  }

  private void save(VendorBrandJpa row) {
    try {
      springRepository.saveAndFlush(row);
    } catch (DataIntegrityViolationException e) {
      if (JpaBrandRepository.violates(e, UNIQUE_CURRENT_OFFER_INDEX)) {
        throw new VendorBrandAlreadyExistsException();
      }
      throw e;
    }
  }

  private static VendorBrandJpa toJpa(VendorBrand vendorBrand, VendorBrandJpa row) {
    var offer = vendorBrand.offer();
    row.setId(vendorBrand.id().value());
    row.setVendorId(vendorBrand.vendorId().value());
    row.setBrandId(offer.brandId().value());
    row.setSizeKg(offer.size().kg());
    row.setPriceWithExchange(offer.priceWithExchange().amountFcfa());
    row.setPriceWithoutExchange(offer.priceWithoutExchange().amountFcfa());
    row.setAvailable(offer.available());
    row.setAvailableUntil(offer.availableUntil());
    row.setCreatedAt(vendorBrand.createdAt().value());
    row.setUpdatedAt(vendorBrand.updatedAt());
    return row;
  }

  private static VendorBrand toDomain(VendorBrandJpa row) {
    return new VendorBrand(
        VendorBrandId.from(row.getId()),
        VendorId.from(row.getVendorId()),
        new VendorBrandOffer(
            BrandId.from(row.getBrandId()),
            BottleSize.of(row.getSizeKg()),
            Price.fcfa(row.getPriceWithExchange()),
            Price.fcfa(row.getPriceWithoutExchange()),
            row.isAvailable(),
            row.getAvailableUntil()),
        CreatedAt.from(row.getCreatedAt()),
        row.getUpdatedAt());
  }
}
