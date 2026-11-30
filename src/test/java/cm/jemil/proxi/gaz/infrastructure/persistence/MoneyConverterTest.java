/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import javax.money.Monetary;
import javax.money.MonetaryAmount;
import org.junit.jupiter.api.Test;

class MoneyConverterTest {

  private final MoneyConverter converter = new MoneyConverter();

  private static MonetaryAmount amount(String currency, String value) {
    return Monetary.getDefaultAmountFactory()
        .setCurrency(currency)
        .setNumber(new BigDecimal(value))
        .create();
  }

  @Test
  void convertToDatabaseColumn_shouldWriteCurrencyAndPlainAmount() {
    assertThat(converter.convertToDatabaseColumn(amount("XAF", "3100"))).isEqualTo("XAF;3100");
    assertThat(converter.convertToDatabaseColumn(amount("EUR", "4.10"))).isEqualTo("EUR;4.1");
    assertThat(converter.convertToDatabaseColumn(null)).isNull();
  }

  @Test
  void roundTrip_shouldKeepTheAmountExactly() {
    var stored = converter.convertToDatabaseColumn(amount("EUR", "0.10"));

    var read = converter.convertToEntityAttribute(stored);

    assertThat(read.getCurrency().getCurrencyCode()).isEqualTo("EUR");
    assertThat(read.getNumber().numberValueExact(BigDecimal.class)).isEqualByComparingTo("0.10");
  }

  @Test
  void convertToEntityAttribute_shouldFailOnCorruptData() {
    assertThat(converter.convertToEntityAttribute(null)).isNull();
    assertThatThrownBy(() -> converter.convertToEntityAttribute("3100"))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> converter.convertToEntityAttribute("XAF;abc"))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> converter.convertToEntityAttribute("ZZZ;10"))
        .isInstanceOf(IllegalStateException.class);
  }
}
