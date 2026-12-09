/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.AuditLogPort;
import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.DemoRepository;
import cm.jemil.proxi.gaz.application.outbound.GeoQueryPort;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.UserRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorOnboardingRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorSessionRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@EntityScan(basePackages = {"cm.jemil.proxi.gaz.infrastructure.persistence"})
@EnableJpaRepositories(basePackages = {"cm.jemil.proxi.gaz.infrastructure.persistence"})
@Configuration
public class PersistenceBeans {

  @Bean
  DemoRepository demoRepository(DemoSpringRepository demoSpringRepository, JpaMapper jpaMapper) {
    return new JpaDemoRepository(demoSpringRepository, jpaMapper);
  }

  @Bean
  UserRepository userRepository(UserSpringRepository userSpringRepository, JpaMapper jpaMapper) {
    return new JpaUserRepository(userSpringRepository, jpaMapper);
  }

  @Bean
  VendorRepository vendorRepository(
      VendorSpringRepository vendorSpringRepository, JpaMapper jpaMapper) {
    return new JpaVendorRepository(vendorSpringRepository, jpaMapper);
  }

  @Bean
  VendorOnboardingRepository vendorOnboardingRepository(
      UserSpringRepository userSpringRepository,
      VendorSpringRepository vendorSpringRepository,
      VendorSessionSpringRepository vendorSessionSpringRepository,
      JpaMapper jpaMapper) {
    return new JpaVendorOnboardingRepository(
        userSpringRepository, vendorSpringRepository, vendorSessionSpringRepository, jpaMapper);
  }

  @Bean
  VendorSessionRepository vendorSessionRepository(
      VendorSessionSpringRepository vendorSessionSpringRepository, JpaMapper jpaMapper) {
    return new JpaVendorSessionRepository(vendorSessionSpringRepository, jpaMapper);
  }

  @Bean
  BrandRepository brandRepository(
      BrandSpringRepository brandSpringRepository, JpaMapper jpaMapper) {
    return new JpaBrandRepository(brandSpringRepository, jpaMapper);
  }

  @Bean
  VendorOfferRepository vendorOfferRepository(
      VendorOfferSpringRepository vendorOfferSpringRepository, JpaMapper jpaMapper) {
    return new JpaVendorOfferRepository(vendorOfferSpringRepository, jpaMapper);
  }

  @Bean
  VendorActivityLogPort vendorActivityLogPort(
      VendorActivityLogSpringRepository vendorActivityLogSpringRepository) {
    return new JpaVendorActivityLogRepository(vendorActivityLogSpringRepository);
  }

  @Bean
  GeoQueryPort geoQueryPort(NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
    return new PostgisGeoQueryAdapter(namedParameterJdbcTemplate);
  }

  @Bean
  OrderRepository orderRepository(NamedParameterJdbcTemplate jdbcTemplate) {
    return new JdbcOrderRepository(jdbcTemplate);
  }

  @Bean
  AuditLogPort auditLogPort(
      AdminAuditLogSpringRepository auditSpringRepository,
      UserSpringRepository userSpringRepository,
      JpaMapper jpaMapper) {
    return new JpaAuditLogRepository(auditSpringRepository, userSpringRepository, jpaMapper);
  }

  @Bean
  UnitOfWork unitOfWork(PlatformTransactionManager transactionManager) {
    return new SpringUnitOfWork(new TransactionTemplate(transactionManager));
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "proxigaz.admin.bootstrap",
      name = "enabled",
      havingValue = "true")
  ApplicationRunner adminUserBootstrapRunner(
      UserRepository userRepository,
      Configurations configurations,
      PasswordEncoder passwordEncoder,
      Clock clock) {
    return new AdminUserBootstrapRunner(userRepository, configurations, passwordEncoder, clock);
  }
}
