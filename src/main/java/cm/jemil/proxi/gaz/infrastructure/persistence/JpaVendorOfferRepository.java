/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.views.VendorOfferView.VendorOfferView1;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferNotFoundException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@RequiredArgsConstructor
class JpaVendorOfferRepository implements VendorOfferRepository {

  static final String UNIQUE_CURRENT_OFFER_INDEX = "uq_vendor_brands_current_offer";

  /** Stands for "exclude nothing": random ids never collide with it in practice. */
  private static final UUID NO_EXCLUSION = new UUID(0L, 0L);

  private final VendorOfferSpringRepository vendorOfferSpringRepository;
  private final JpaMapper jpaMapper;

  /** Flushes so a concurrent duplicate surfaces here as a domain exception, not at commit. */
  @Override
  public void insert(VendorOffer vendorOffer) {
    saveAndFlush(jpaMapper.toJpa(vendorOffer));
  }

  /** Same flush as {@link #insert}: moving onto a brand and size already sold is a 409. */
  @Override
  public void update(VendorOffer vendorOffer) {
    var row = currentRow(vendorOffer);
    jpaMapper.fromDomain(vendorOffer, row);
    saveAndFlush(row);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean existsOffer(
      VendorId vendorId, BrandId brandId, BottleSize size, @Nullable VendorOfferId except) {
    return vendorOfferSpringRepository.existsCurrentOffer(
        vendorId.value(),
        brandId.value(),
        size.kg(),
        except == null ? NO_EXCLUSION : except.value());
  }

  @Override
  @Transactional(readOnly = true)
  public VendorOffer findCurrent(VendorId vendorId, VendorOfferId id) {
    return vendorOfferSpringRepository
        .findCurrent(vendorId.value(), id.value())
        .map(jpaMapper::toDomain)
        .orElseThrow(VendorOfferNotFoundException::new);
  }

  @Override
  @Transactional(readOnly = true)
  public VendorOffer findCurrentById(VendorOfferId id) {
    return vendorOfferSpringRepository
        .findCurrentById(id.value())
        .map(jpaMapper::toDomain)
        .orElseThrow(VendorOfferNotFoundException::new);
  }

  @Override
  public void remove(VendorOffer vendorOffer) {
    var row = currentRow(vendorOffer);
    jpaMapper.fromDomain(vendorOffer, row);
    vendorOfferSpringRepository.saveAndFlush(row);
  }

  @Override
  @Transactional(readOnly = true)
  public List<VendorOfferView1> findCurrentByVendor(VendorId vendorId) {
    return vendorOfferSpringRepository.findCurrentByVendor(vendorId.value());
  }

  /** The stored row of a current offer of this vendor; a removed one is never written again. */
  private VendorOfferJpa currentRow(VendorOffer vendorOffer) {
    return vendorOfferSpringRepository
        .findCurrent(vendorOffer.vendorId().value(), vendorOffer.id().value())
        .orElseThrow(VendorOfferNotFoundException::new);
  }

  private void saveAndFlush(VendorOfferJpa row) {
    try {
      vendorOfferSpringRepository.saveAndFlush(row);
    } catch (DataIntegrityViolationException e) {
      if (JpaBrandRepository.violates(e, UNIQUE_CURRENT_OFFER_INDEX)) {
        throw new VendorOfferAlreadyExistsException();
      }
      throw e;
    }
  }
}
