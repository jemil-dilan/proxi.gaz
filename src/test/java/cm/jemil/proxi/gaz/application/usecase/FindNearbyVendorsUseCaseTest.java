/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.GeoQueryPort;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import cm.jemil.proxi.gaz.application.views.NearbySearch;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.domain.RateLimitedException;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FindNearbyVendorsUseCaseTest {

  private static final Instant NOW = Instant.parse("2026-11-25T12:00:00Z");
  private static final GeoPoint CLIENT = GeoPoint.of(4.05, 9.70);
  private static final String IP = "198.51.100.7";

  private final GeoQueryPort geoQueryPort = mock(GeoQueryPort.class);
  private final BrandRepository brandRepository = mock(BrandRepository.class);
  private final Configurations configurations = mock(Configurations.class);
  private final RateLimiter rateLimiter = mock(RateLimiter.class);
  private final Clock clock = mock(Clock.class);
  private final FindNearbyVendorsUseCase useCase =
      new FindNearbyVendorsUseCase(
          geoQueryPort, brandRepository, configurations, rateLimiter, clock);

  private final List<NearbyVendor> found = List.of(mock(NearbyVendor.class));

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(NOW);
    when(configurations.searchRadiusMeters()).thenReturn(5000);
    when(configurations.searchRadiusMaxMeters()).thenReturn(15000);
    when(configurations.nearbyRateLimitPerMinute()).thenReturn(100);
    when(rateLimiter.allow(anyString(), anyInt(), anyInt())).thenReturn(true);
    when(geoQueryPort.findNearby(any(), any())).thenReturn(found);
  }

  private static FindNearbyVendorsUseCase.Query query(String brand, String sizeKg, Integer radius) {
    return new FindNearbyVendorsUseCase.Query(
        IP, CLIENT, brand, sizeKg == null ? null : new BigDecimal(sizeKg), radius);
  }

  @Test
  void execute_shouldSearchWithTheDefaultRadiusThirtyVendorsAndTheClockNow() {
    var result = useCase.execute(query(null, null, null));

    assertThat(result.radiusMeters()).isEqualTo(5000);
    assertThat(result.vendors()).isEqualTo(found);
    verify(geoQueryPort).findNearby(new NearbySearch(CLIENT, 5000, null, null, 30), NOW);
    verify(rateLimiter).allow("nearby:" + IP, 100, 60);
  }

  @Test
  void execute_shouldCapTheRadiusAndReturnTheAppliedOne() {
    var result = useCase.execute(query(null, null, 50_000));

    assertThat(result.radiusMeters()).isEqualTo(15000);
  }

  @Test
  void execute_shouldResolveTheBrandByNameAndFilterTheSize() {
    var tradex = brand("Tradex", true);
    when(brandRepository.findByName(BrandName.from("  tRADEX "), true))
        .thenReturn(Optional.of(tradex));

    useCase.execute(query("  tRADEX ", "12.50", 800));

    var captor = ArgumentCaptor.forClass(NearbySearch.class);
    verify(geoQueryPort).findNearby(captor.capture(), any());
    assertThat(captor.getValue().brandId()).isEqualTo(tradex.id());
    assertThat(captor.getValue().size()).isEqualTo(BottleSize.of(new BigDecimal("12.5")));
    assertThat(captor.getValue().radiusMeters()).isEqualTo(800);
  }

  @Test
  void execute_shouldReturnNothingForAnUnknownOrInactiveBrandWithoutSearching() {
    when(brandRepository.findByName(BrandName.from("Retired"), false))
        .thenReturn(Optional.of(brand("Retired", false)));

    var unknown = useCase.execute(query("Nobody Gas", null, null));
    var inactive = useCase.execute(query("Retired", null, null));

    assertThat(unknown.vendors()).isEmpty();
    assertThat(unknown.radiusMeters()).isEqualTo(5000);
    assertThat(inactive.vendors()).isEmpty();
    verifyNoInteractions(geoQueryPort);
  }

  @Test
  void execute_shouldRefuseAClientOverTheLimitWithTheTimeToWait() {
    when(rateLimiter.allow("nearby:" + IP, 100, 60)).thenReturn(false);
    when(rateLimiter.getRetryAfterSeconds("nearby:" + IP)).thenReturn(42);
    var request = query(null, null, null);

    assertThatThrownBy(() -> useCase.execute(request))
        .isInstanceOfSatisfying(
            RateLimitedException.class, e -> assertThat(e.getRetryAfterSeconds()).isEqualTo(42));
    verifyNoInteractions(geoQueryPort);
  }

  private static Brand brand(String name, boolean active) {
    return new Brand(BrandId.generate(), BrandName.from(name), active, CreatedAt.from(NOW));
  }
}
