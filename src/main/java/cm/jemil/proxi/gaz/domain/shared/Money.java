/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A non-negative monetary amount in a supported {@link Currency}. The scale is normalised to the
 * currency's minor units, so two amounts of the same currency compare and hash by value.
 */
public record Money(BigDecimal amount, Currency currency) {

  public Money {
    if (currency == null) {
      throw new InvalidDomainValueException("money currency must not be null");
    }
    if (amount == null) {
      throw new InvalidDomainValueException("money amount must not be null");
    }
    if (amount.signum() < 0) {
      throw new InvalidDomainValueException("money amount must be >= 0");
    }
    if (amount.stripTrailingZeros().scale() > currency.minorUnits()) {
      throw new InvalidDomainValueException(
          "money amount has more than " + currency.minorUnits() + " decimals for " + currency);
    }
    amount = amount.setScale(currency.minorUnits(), RoundingMode.UNNECESSARY);
  }

  public static Money of(BigDecimal amount, Currency currency) {
    return new Money(amount, currency);
  }

  /** Convenience factory for the pilot currency; prefer {@link #of(BigDecimal, Currency)}. */
  public static Money fcfa(int amountFcfa) {
    return of(BigDecimal.valueOf(amountFcfa), Currency.XAF);
  }

  public Money add(Money other) {
    requireSameCurrency(other);
    return of(amount.add(other.amount), currency);
  }

  /** The amount in the currency's smallest unit, as an integer (e.g. cents). */
  public int minorUnits() {
    return amount.movePointRight(currency.minorUnits()).intValueExact();
  }

  private void requireSameCurrency(Money other) {
    if (other == null || currency != other.currency) {
      throw new InvalidDomainValueException("money currencies must match");
    }
  }
}
