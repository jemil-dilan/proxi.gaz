/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandAlreadyExistsException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@RequiredArgsConstructor
class JpaBrandRepository implements BrandRepository {

  static final String UNIQUE_NAME_INDEX = "uq_brands_name_lower";

  private final BrandSpringRepository brandSpringRepository;
  private final JpaMapper jpaMapper;

  /**
   * Flushes immediately so a concurrent duplicate surfaces here, as a domain exception, rather than
   * at commit time.
   */
  @Override
  public void insert(Brand brand) {
    try {
      brandSpringRepository.saveAndFlush(jpaMapper.fromDomain(brand));
    } catch (DataIntegrityViolationException e) {
      if (violates(e, UNIQUE_NAME_INDEX)) {
        throw new BrandAlreadyExistsException();
      }
      throw e;
    }
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Brand> findById(BrandId id) {
    return brandSpringRepository.findById(id.value()).map(jpaMapper::toDomain);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Brand> findByName(BrandName name, @Nullable Boolean isActive) {
    var brandJpa =
        isActive == null
            ? brandSpringRepository.findByNameKey(name.key())
            : brandSpringRepository.findByNameKey(name.key(), isActive);
    return brandJpa.map(jpaMapper::toDomain);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Brand> findByName(BrandName name) {
    return brandSpringRepository.findByNameKey(name.key()).map(JpaBrandRepository::toDomain);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean existsByName(BrandName name) {
    return brandSpringRepository.existsByNameKey(name.key());
  }

  @Override
  @Transactional(readOnly = true)
  public List<Brand> findAll(@Nullable Boolean active) {
    var rows =
        active == null
            ? brandSpringRepository.findAllSorted()
            : brandSpringRepository.findAllSorted(active);
    return rows.stream().map(jpaMapper::toDomain).toList();
  }

  static boolean violates(Throwable error, String constraint) {
    for (var cause = error; cause != null; cause = cause.getCause()) {
      var message = cause.getMessage();
      if (message != null && message.toLowerCase(Locale.ROOT).contains(constraint)) {
        return true;
      }
    }
    return false;
  }
}
