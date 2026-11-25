/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BottleSizeTest {

  @ParameterizedTest
  @ValueSource(strings = {"0.01", "6", "12.5", "50", "50.00"})
  void of_shouldAcceptSizesAboveZeroUpToFiftyKgWithTwoDecimals(String kg) {
    assertThat(BottleSize.of(new BigDecimal(kg)).kg()).isEqualByComparingTo(kg);
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-6", "50.01", "120", "12.505"})
  void of_shouldRejectSizesOutOfRangeOrTooPrecise(String kg) {
    var value = new BigDecimal(kg);
    assertThatThrownBy(() -> BottleSize.of(value)).isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void of_shouldRejectNull() {
    assertThatThrownBy(() -> BottleSize.of(null)).isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void equality_shouldIgnoreTrailingZeros() {
    assertThat(BottleSize.of(new BigDecimal("12.50")))
        .isEqualTo(BottleSize.of(new BigDecimal("12.5")));
    assertThat(BottleSize.of(new BigDecimal("10.00"))).isEqualTo(BottleSize.of(BigDecimal.TEN));
  }

  @Test
  void plain_shouldPrintWithoutExponentOrTrailingZeros() {
    assertThat(BottleSize.of(new BigDecimal("10.00")).plain()).isEqualTo("10");
    assertThat(BottleSize.of(new BigDecimal("12.50")).plain()).isEqualTo("12.5");
  }
}
