/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.shared.Currency;
import cm.jemil.proxi.gaz.domain.shared.Money;
import java.math.BigDecimal;

/**
 * Selling price of a bottle in a given currency. Unlike {@link Money} (a delivery fee may be 0), a
 * price is above 0; the upper bound catches typing mistakes. Both prices of an offer must share the
 * same currency, which {@link OfferTerms} enforces.
 */
public record Price(Money money) {

  /**
   * Typing-mistake guard in whole units of any currency. Sized for XAF; a per-currency ceiling is
   * still to be decided once a second currency goes live.
   */
  public static final int MAX_AMOUNT = 1_000_000;

  private static final BigDecimal MAX = BigDecimal.valueOf(MAX_AMOUNT);

  public Price {
    if (money == null) {
      throw new InvalidDomainValueException("price money must not be null");
    }
    if (money.amount().signum() <= 0) {
      throw new InvalidDomainValueException("price must be above 0");
    }
    if (money.amount().compareTo(MAX) > 0) {
      throw new InvalidDomainValueException("price must be at most " + MAX_AMOUNT);
    }
  }

  public static Price of(BigDecimal amount, Currency currency) {
    return new Price(Money.of(amount, currency));
  }

  /** Convenience factory for the pilot currency; prefer {@link #of(BigDecimal, Currency)}. */
  public static Price fcfa(int amountFcfa) {
    return of(BigDecimal.valueOf(amountFcfa), Currency.XAF);
  }

  public BigDecimal amount() {
    return money.amount();
  }

  public Currency currency() {
    return money.currency();
  }

  /** The amount in the currency's smallest unit, as an integer (e.g. cents). */
  public int minorUnits() {
    return money.minorUnits();
  }

  public boolean isAbove(Price other) {
    if (other == null || currency() != other.currency()) {
      throw new InvalidDomainValueException("price currencies must match");
    }
    return amount().compareTo(other.amount()) > 0;
  }
}
