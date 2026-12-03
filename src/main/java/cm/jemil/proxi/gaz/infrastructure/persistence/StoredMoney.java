/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.domain.shared.Currency;
import cm.jemil.proxi.gaz.domain.shared.Money;
import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

/**
 * Reads a money column ({@code "CUR;amount"}, written by {@link MoneyConverter}) from a native
 * query into domain {@link Money}, so JDBC adapters parse the stored format exactly as the JPA
 * entities do.
 */
final class StoredMoney {

  private static final MoneyConverter CONVERTER = new MoneyConverter();

  private StoredMoney() {}

  static @Nullable Money read(@Nullable String stored) {
    var amount = CONVERTER.convertToEntityAttribute(stored);
    return amount == null
        ? null
        : Money.of(
            amount.getNumber().numberValueExact(BigDecimal.class),
            Currency.from(amount.getCurrency().getCurrencyCode()));
  }
}
