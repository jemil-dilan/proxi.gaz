/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.util.Locale;

/**
 * ISO 4217 currencies the platform accepts. The client chooses the currency (for example from the
 * country of the vendor); the domain only accepts this closed set and validates the number of
 * decimals each one allows.
 */
public enum Currency {
  /** Central African CFA franc, used in Cameroon (no minor unit). */
  XAF(0),
  /** West African CFA franc (no minor unit). */
  XOF(0),
  /** Nigerian naira (two minor digits). */
  NGN(2),
  /** Euro (two minor digits). */
  EUR(2),
  /** US dollar (two minor digits). */
  USD(2);

  private final int minorUnits;

  Currency(int minorUnits) {
    this.minorUnits = minorUnits;
  }

  /** Number of decimals the currency accepts: 0 for CFA francs, 2 for the others. */
  public int minorUnits() {
    return minorUnits;
  }

  public static Currency from(String code) {
    if (code == null || code.isBlank()) {
      throw new InvalidDomainValueException("currency is required");
    }
    try {
      return valueOf(code.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new InvalidDomainValueException("unsupported currency: " + code);
    }
  }
}
