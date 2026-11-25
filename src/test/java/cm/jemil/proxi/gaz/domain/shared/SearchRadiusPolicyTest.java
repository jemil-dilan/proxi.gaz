/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SearchRadiusPolicyTest {

  private final SearchRadiusPolicy policy = new SearchRadiusPolicy(5000, 15000);

  @Test
  void apply_shouldUseTheDefaultWhenNoRadiusIsAsked() {
    assertThat(policy.apply(null)).isEqualTo(5000);
  }

  @ParameterizedTest
  @CsvSource({"1, 1", "800, 800", "14999, 14999", "15000, 15000", "15001, 15000", "100000, 15000"})
  void apply_shouldKeepTheAskedRadiusUpToTheMaximum(int asked, int applied) {
    assertThat(policy.apply(asked)).isEqualTo(applied);
  }

  @Test
  void apply_shouldRejectARadiusBelowOneMetre() {
    assertThatThrownBy(() -> policy.apply(0)).isInstanceOf(InvalidDomainValueException.class);
  }

  @ParameterizedTest
  @CsvSource({"0, 15000", "5000, 0", "5000, 4999", "-1, -1"})
  void constructor_shouldRejectAnInvalidConfiguration(int defaultMeters, int maxMeters) {
    assertThatThrownBy(() -> new SearchRadiusPolicy(defaultMeters, maxMeters))
        .isInstanceOf(InvalidDomainValueException.class)
        .hasMessageContaining("PROXIGAZ_SEARCH_RADIUS");
  }

  @Test
  void constructor_shouldAcceptADefaultEqualToTheMaximum() {
    assertThat(new SearchRadiusPolicy(3000, 3000).apply(null)).isEqualTo(3000);
  }
}
