/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PriceTest {

  @ParameterizedTest
  @ValueSource(ints = {1, 6500, 1_000_000})
  void fcfa_shouldAcceptWholeAmountsFromOneToOneMillion(int amount) {
    assertThat(Price.fcfa(amount).amount()).isEqualByComparingTo(BigDecimal.valueOf(amount));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, 1_000_001})
  void fcfa_shouldRejectZeroNegativeAndAbsurdAmounts(int amount) {
    assertThatThrownBy(() -> Price.fcfa(amount)).isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void isAbove_shouldCompareAmounts() {
    assertThat(Price.fcfa(7000).isAbove(Price.fcfa(6500))).isTrue();
    assertThat(Price.fcfa(6500).isAbove(Price.fcfa(6500))).isFalse();
  }
}
