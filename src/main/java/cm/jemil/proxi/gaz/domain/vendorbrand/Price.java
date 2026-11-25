/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;

/**
 * Selling price of a bottle in whole FCFA. Unlike {@link cm.jemil.proxi.gaz.domain.shared.Money} (a
 * delivery fee may be 0), a price is above 0; the upper bound catches typing mistakes.
 */
public record Price(int amountFcfa) {

  public static final int MAX_FCFA = 1_000_000;

  public Price {
    if (amountFcfa < 1 || amountFcfa > MAX_FCFA) {
      throw new InvalidDomainValueException("price must be between 1 and 1000000 FCFA");
    }
  }

  public static Price fcfa(int amountFcfa) {
    return new Price(amountFcfa);
  }

  public boolean isAbove(Price other) {
    return amountFcfa > other.amountFcfa;
  }
}
