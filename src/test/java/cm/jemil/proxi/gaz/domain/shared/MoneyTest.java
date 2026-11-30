/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

  @Test
  void fcfa_acceptsZeroAndPositive() {
    assertThat(Money.fcfa(0).amount()).isEqualByComparingTo("0");
    assertThat(Money.fcfa(1500).amount()).isEqualByComparingTo("1500");
  }

  @Test
  void fcfa_rejectsNegative() {
    assertThatThrownBy(() -> Money.fcfa(-1)).isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void add_sumsAmounts() {
    assertThat(Money.fcfa(1000).add(Money.fcfa(500))).isEqualTo(Money.fcfa(1500));
  }

  @Test
  void of_shouldKeepTheCurrencyTheClientSent() {
    var money = Money.of(new BigDecimal("10.25"), Currency.EUR);

    assertThat(money.currency()).isEqualTo(Currency.EUR);
    assertThat(money.amount()).isEqualByComparingTo("10.25");
  }

  @Test
  void of_shouldRejectMoreDecimalsThanTheCurrencyAllows() {
    assertThatThrownBy(() -> Money.of(new BigDecimal("100.5"), Currency.XAF))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void add_shouldRejectMixedCurrencies() {
    assertThatThrownBy(() -> Money.fcfa(1000).add(Money.of(BigDecimal.ONE, Currency.EUR)))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
