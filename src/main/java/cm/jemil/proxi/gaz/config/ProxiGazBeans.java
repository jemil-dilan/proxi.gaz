/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.config;

import cm.jemil.proxi.gaz.application.outbound.AccessTokenIssuer;
import cm.jemil.proxi.gaz.application.outbound.AuditLogPort;
import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.DemoRepository;
import cm.jemil.proxi.gaz.application.outbound.DomainEventPublisher;
import cm.jemil.proxi.gaz.application.outbound.GeoQueryPort;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.PasswordVerifier;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import cm.jemil.proxi.gaz.application.outbound.ReferenceGenerator;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.UserRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorOnboardingRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorSessionRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorSessionTokenGenerator;
import cm.jemil.proxi.gaz.application.outbound.VendorSessionTokenHasher;
import cm.jemil.proxi.gaz.application.usecase.AcceptVendorOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.AddVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.CancelOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.ConfirmReceptionUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateBrandUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateDemoUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateVendorUseCase;
import cm.jemil.proxi.gaz.application.usecase.DeleteDemoUseCase;
import cm.jemil.proxi.gaz.application.usecase.ExpireProposedOffersUseCase;
import cm.jemil.proxi.gaz.application.usecase.FallbackDispatcher;
import cm.jemil.proxi.gaz.application.usecase.FindNearbyVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAllDemoUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAllVendorsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetAuditLogUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetBrandsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetDemoByIdUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetSettingsUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorByIdUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorOffersUseCase;
import cm.jemil.proxi.gaz.application.usecase.GetVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.HandOverOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.ListVendorOrdersUseCase;
import cm.jemil.proxi.gaz.application.usecase.LoginAdminUseCase;
import cm.jemil.proxi.gaz.application.usecase.QuoteUseCase;
import cm.jemil.proxi.gaz.application.usecase.RefuseVendorOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.RemoveVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.RevokeVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.RotateVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetOwnVendorBrandAvailabilityUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorOpenStatusUseCase;
import cm.jemil.proxi.gaz.application.usecase.SetVendorStatusUseCase;
import cm.jemil.proxi.gaz.application.usecase.StartVendorOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.TrackOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateDemoUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorOfferUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorSessionUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateVendorUseCase;
import cm.jemil.proxi.gaz.application.usecase.ValidateVendorSessionUseCase;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProxiGazBeans {

  @Bean
  public LoginAdminUseCase loginAdminUseCase(
      UserRepository userRepository,
      PasswordVerifier passwordVerifier,
      AccessTokenIssuer accessTokenIssuer,
      RateLimiter rateLimiter) {
    return new LoginAdminUseCase(userRepository, passwordVerifier, accessTokenIssuer, rateLimiter);
  }

  @Bean
  public CreateVendorUseCase createVendorUseCase(
      VendorOnboardingRepository onboardingRepository,
      VendorSessionTokenGenerator tokenGenerator,
      VendorSessionTokenHasher tokenHasher,
      Clock clock,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork) {
    return new CreateVendorUseCase(
        onboardingRepository, tokenGenerator, tokenHasher, clock, auditLog, unitOfWork);
  }

  @Bean
  public UpdateVendorUseCase updateVendorUseCase(
      VendorRepository vendorRepository,
      UserRepository userRepository,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new UpdateVendorUseCase(vendorRepository, userRepository, auditLog, unitOfWork, clock);
  }

  @Bean
  public SetVendorStatusUseCase setVendorStatusUseCase(
      VendorRepository vendorRepository,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new SetVendorStatusUseCase(vendorRepository, auditLog, unitOfWork, clock);
  }

  @Bean
  public CreateBrandUseCase createBrandUseCase(
      BrandRepository brandRepository, AuditLogPort auditLog, UnitOfWork unitOfWork, Clock clock) {
    return new CreateBrandUseCase(brandRepository, auditLog, unitOfWork, clock);
  }

  @Bean
  public GetBrandsUseCase getBrandsUseCase(BrandRepository brandRepository) {
    return new GetBrandsUseCase(brandRepository);
  }

  @Bean
  public AddVendorOfferUseCase addVendorOfferUseCase(
      VendorRepository vendorRepository,
      BrandRepository brandRepository,
      VendorOfferRepository vendorOfferRepository,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new AddVendorOfferUseCase(
        vendorRepository, brandRepository, vendorOfferRepository, auditLog, unitOfWork, clock);
  }

  @Bean
  public UpdateVendorOfferUseCase updateVendorOfferUseCase(
      VendorRepository vendorRepository,
      BrandRepository brandRepository,
      VendorOfferRepository vendorOfferRepository,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new UpdateVendorOfferUseCase(
        vendorRepository, brandRepository, vendorOfferRepository, auditLog, unitOfWork, clock);
  }

  @Bean
  public RemoveVendorOfferUseCase removeVendorOfferUseCase(
      VendorRepository vendorRepository,
      VendorOfferRepository vendorOfferRepository,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new RemoveVendorOfferUseCase(
        vendorRepository, vendorOfferRepository, auditLog, unitOfWork, clock);
  }

  @Bean
  public GetVendorOffersUseCase getVendorOffersUseCase(
      VendorRepository vendorRepository, VendorOfferRepository vendorOfferRepository) {
    return new GetVendorOffersUseCase(vendorRepository, vendorOfferRepository);
  }

  @Bean
  public SetOwnVendorBrandAvailabilityUseCase setOwnVendorBrandAvailabilityUseCase(
      VendorOfferRepository vendorOfferRepository,
      VendorActivityLogPort activityLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new SetOwnVendorBrandAvailabilityUseCase(
        vendorOfferRepository, activityLog, unitOfWork, clock);
  }

  @Bean
  public SetVendorOpenStatusUseCase setVendorOpenStatusUseCase(
      VendorRepository vendorRepository,
      VendorActivityLogPort activityLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new SetVendorOpenStatusUseCase(vendorRepository, activityLog, unitOfWork, clock);
  }

  @Bean
  public GetAuditLogUseCase getAuditLogUseCase(AuditLogPort auditLog) {
    return new GetAuditLogUseCase(auditLog);
  }

  @Bean
  public GetAllVendorsUseCase listVendorsUseCase(VendorRepository vendorRepository) {
    return new GetAllVendorsUseCase(vendorRepository);
  }

  @Bean
  public ValidateVendorSessionUseCase validateVendorSessionUseCase(
      VendorSessionRepository repository,
      VendorSessionTokenHasher tokenHasher,
      VendorRepository vendorRepository) {
    return new ValidateVendorSessionUseCase(repository, tokenHasher, vendorRepository);
  }

  @Bean
  public RotateVendorSessionUseCase rotateVendorSessionUseCase(
      VendorRepository vendorRepository,
      VendorSessionRepository sessionRepository,
      VendorSessionTokenGenerator tokenGenerator,
      VendorSessionTokenHasher tokenHasher,
      Clock clock,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork) {
    return new RotateVendorSessionUseCase(
        vendorRepository,
        sessionRepository,
        tokenGenerator,
        tokenHasher,
        clock,
        auditLog,
        unitOfWork);
  }

  @Bean
  public RevokeVendorSessionUseCase revokeVendorSessionUseCase(
      VendorRepository vendorRepository,
      VendorSessionRepository sessionRepository,
      AuditLogPort auditLog,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new RevokeVendorSessionUseCase(
        vendorRepository, sessionRepository, auditLog, unitOfWork, clock);
  }

  @Bean
  public CreateDemoUseCase createDemoUseCase(
      ReferenceGenerator referenceGenerator,
      DemoRepository demoRepository,
      DomainEventPublisher domainEventPublisher) {
    return new CreateDemoUseCase(referenceGenerator, demoRepository, domainEventPublisher);
  }

  @Bean
  public UpdateDemoUseCase updateDemoUseCase(
      DemoRepository demoRepository, DomainEventPublisher domainEventPublisher) {
    return new UpdateDemoUseCase(demoRepository, domainEventPublisher);
  }

  @Bean
  public DeleteDemoUseCase deleteDemoUseCase(
      DemoRepository demoRepository, DomainEventPublisher domainEventPublisher) {
    return new DeleteDemoUseCase(demoRepository, domainEventPublisher);
  }

  @Bean
  public GetAllDemoUseCase getAllDemoUseCase(DemoRepository demoRepository) {
    return new GetAllDemoUseCase(demoRepository);
  }

  @Bean
  public GetDemoByIdUseCase getDemoByIdUseCase(DemoRepository demoRepository) {
    return new GetDemoByIdUseCase(demoRepository);
  }

  @Bean
  public GetVendorByIdUseCase getVendorUseCase(VendorRepository vendorRepository) {
    return new GetVendorByIdUseCase(vendorRepository);
  }

  @Bean
  public GetVendorSessionUseCase getVendorSessionUseCase(VendorRepository vendorRepository) {
    return new GetVendorSessionUseCase(vendorRepository);
  }

  @Bean
  public UpdateVendorSessionUseCase updateVendorSessionUseCase(
      VendorSessionRepository vendorSessionRepository, Clock clock) {
    return new UpdateVendorSessionUseCase(vendorSessionRepository, clock);
  }

  @Bean
  Configurations configurations(
      @Value("${proxigaz.security.jwt.access-token-ttl:15m}") Duration accessTokenTtl,
      @Value("${proxigaz.security.jwt.secret:}") String secret,
      @Value("${proxigaz.admin.bootstrap.enabled:false}") boolean bootstrapEnabled,
      @Value("${proxigaz.admin.bootstrap.email:}") String bootstrapEmail,
      @Value("${proxigaz.admin.bootstrap.password:}") String bootstrapPassword,
      @Value("${proxigaz.search.radius-meters:5000}") int searchRadiusMeters,
      @Value("${proxigaz.search.radius-max-meters:15000}") int searchRadiusMaxMeters,
      @Value("${proxigaz.nearby.rate-limit-per-minute:100}") int nearbyRateLimitPerMinute,
      @Value("${proxigaz.orders.offer-ttl-seconds:600}") long orderOfferTtlSeconds,
      @Value("${proxigaz.orders.create-rate-limit-per-ip-per-hour:10}")
          int orderCreateRateLimitPerIpPerHour,
      @Value("${proxigaz.orders.create-rate-limit-per-phone-per-hour:5}")
          int orderCreateRateLimitPerPhonePerHour) {
    if (nearbyRateLimitPerMinute < 1) {
      throw new IllegalStateException("PROXIGAZ_NEARBY_RATE_LIMIT_PER_MINUTE must be at least 1");
    }
    if (orderOfferTtlSeconds < 1
        || orderCreateRateLimitPerIpPerHour < 1
        || orderCreateRateLimitPerPhonePerHour < 1) {
      throw new IllegalStateException("order TTL and rate limits must be at least 1");
    }
    return new ConfigurationsImpl(
        accessTokenTtl,
        secret,
        bootstrapEnabled,
        bootstrapEmail,
        bootstrapPassword,
        searchRadiusMeters,
        searchRadiusMaxMeters,
        nearbyRateLimitPerMinute,
        orderOfferTtlSeconds,
        orderCreateRateLimitPerIpPerHour,
        orderCreateRateLimitPerPhonePerHour);
  }

  @Bean
  public QuoteUseCase quoteUseCase(
      VendorOfferRepository vendorOfferRepository,
      VendorRepository vendorRepository,
      Configurations configurations,
      RateLimiter rateLimiter,
      Clock clock) {
    return new QuoteUseCase(
        vendorOfferRepository, vendorRepository, configurations, rateLimiter, clock);
  }

  @Bean
  public CreateOrderUseCase createOrderUseCase(
      OrderRepository orderRepository,
      VendorOfferRepository vendorOfferRepository,
      VendorRepository vendorRepository,
      Configurations configurations,
      RateLimiter rateLimiter,
      Clock clock,
      UnitOfWork unitOfWork,
      DomainEventPublisher domainEventPublisher) {
    return new CreateOrderUseCase(
        orderRepository,
        vendorOfferRepository,
        vendorRepository,
        configurations,
        rateLimiter,
        clock,
        unitOfWork,
        domainEventPublisher);
  }

  @Bean
  public FindNearbyVendorsUseCase findNearbyVendorsUseCase(
      GeoQueryPort geoQueryPort,
      BrandRepository brandRepository,
      Configurations configurations,
      RateLimiter rateLimiter,
      Clock clock) {
    return new FindNearbyVendorsUseCase(
        geoQueryPort, brandRepository, configurations, rateLimiter, clock);
  }

  @Bean
  public TrackOrderUseCase trackOrderUseCase(
      OrderRepository orderRepository, VendorRepository vendorRepository) {
    return new TrackOrderUseCase(orderRepository, vendorRepository);
  }

  @Bean
  public CancelOrderUseCase cancelOrderUseCase(
      OrderRepository orderRepository, Clock clock, UnitOfWork unitOfWork) {
    return new CancelOrderUseCase(orderRepository, clock, unitOfWork);
  }

  @Bean
  public ConfirmReceptionUseCase confirmReceptionUseCase(
      OrderRepository orderRepository, Clock clock, UnitOfWork unitOfWork) {
    return new ConfirmReceptionUseCase(orderRepository, clock, unitOfWork);
  }

  @Bean
  public AcceptVendorOrderUseCase acceptVendorOrderUseCase(
      OrderRepository orderRepository, Clock clock, UnitOfWork unitOfWork) {
    return new AcceptVendorOrderUseCase(orderRepository, clock, unitOfWork);
  }

  @Bean
  public StartVendorOrderUseCase startVendorOrderUseCase(
      OrderRepository orderRepository, Clock clock, UnitOfWork unitOfWork) {
    return new StartVendorOrderUseCase(orderRepository, clock, unitOfWork);
  }

  @Bean
  public HandOverOrderUseCase handOverOrderUseCase(
      OrderRepository orderRepository, Clock clock, UnitOfWork unitOfWork) {
    return new HandOverOrderUseCase(orderRepository, clock, unitOfWork);
  }

  @Bean
  public ListVendorOrdersUseCase listVendorOrdersUseCase(OrderRepository orderRepository) {
    return new ListVendorOrdersUseCase(orderRepository);
  }

  @Bean
  public FallbackDispatcher fallbackDispatcher(
      OrderRepository orderRepository, Configurations configurations) {
    return new FallbackDispatcher(orderRepository, configurations);
  }

  @Bean
  public RefuseVendorOrderUseCase refuseVendorOrderUseCase(
      OrderRepository orderRepository,
      FallbackDispatcher fallbackDispatcher,
      Clock clock,
      UnitOfWork unitOfWork) {
    return new RefuseVendorOrderUseCase(orderRepository, fallbackDispatcher, clock, unitOfWork);
  }

  @Bean
  public ExpireProposedOffersUseCase expireProposedOffersUseCase(
      OrderRepository orderRepository,
      FallbackDispatcher fallbackDispatcher,
      Clock clock,
      UnitOfWork unitOfWork) {
    return new ExpireProposedOffersUseCase(orderRepository, fallbackDispatcher, clock, unitOfWork);
  }

  @Bean
  public GetSettingsUseCase getSettingsUseCase(Configurations configurations) {
    return new GetSettingsUseCase(configurations);
  }
}
