/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import org.junit.jupiter.api.Test;

class NearbySearchTest {

  private static final GeoPoint CENTRE = GeoPoint.of(4.05, 9.70);

  @Test
  void of_shouldKeepTheCriteriaWithoutOptionalFilters() {
    var search = new NearbySearch(CENTRE, 5000, null, null, 30);

    assertThat(search.centre()).isEqualTo(CENTRE);
    assertThat(search.radiusMeters()).isEqualTo(5000);
    assertThat(search.brandId()).isNull();
    assertThat(search.size()).isNull();
    assertThat(search.limit()).isEqualTo(30);
  }

  @Test
  void of_shouldRejectAMissingCentreANonPositiveRadiusOrLimit() {
    assertThatThrownBy(() -> new NearbySearch(null, 5000, null, null, 30))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new NearbySearch(CENTRE, 0, null, null, 30))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new NearbySearch(CENTRE, 5000, null, null, 0))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
