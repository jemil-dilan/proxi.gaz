/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.math.BigDecimal;
import javax.money.Monetary;
import javax.money.MonetaryAmount;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NullUnmarked;

/**
 * Stores a {@link MonetaryAmount} as {@code "CUR;amount"}, e.g. {@code "XAF;3100"} or {@code
 * "EUR;4.50"}. The amount goes through {@link BigDecimal}, never {@code double}, so it is written
 * and read back exactly. Moneta drops trailing zeros ({@code "EUR;4.1"}); the domain restores the
 * currency's scale when the row is read. The format is guarded by check constraints (v-10
 * changelog).
 */
@NullUnmarked
@Converter(autoApply = true)
public class MoneyConverter implements AttributeConverter<MonetaryAmount, String> {

  static final String SEPARATOR = ";";

  @Override
  public String convertToDatabaseColumn(MonetaryAmount attribute) {
    if (attribute == null) {
      return null;
    }
    return attribute.getCurrency().getCurrencyCode()
        + SEPARATOR
        + attribute.getNumber().numberValueExact(BigDecimal.class).toPlainString();
  }

  @Override
  public MonetaryAmount convertToEntityAttribute(String dbData) {
    if (StringUtils.isEmpty(dbData)) {
      return null;
    }
    var parts = dbData.split(SEPARATOR, -1);
    if (parts.length != 2) {
      throw new IllegalStateException("stored money is not 'CUR;amount': '%s'".formatted(dbData));
    }
    try {
      return Monetary.getDefaultAmountFactory()
          .setCurrency(parts[0])
          .setNumber(new BigDecimal(parts[1]))
          .create();
    } catch (RuntimeException e) {
      throw new IllegalStateException("stored money cannot be read: '%s'".formatted(dbData), e);
    }
  }
}
