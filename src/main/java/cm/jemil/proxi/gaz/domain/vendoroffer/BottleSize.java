/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.math.BigDecimal;

/**
 * Gas bottle size in kg: above 0, at most 50, two decimals at most. Stored without trailing zeros
 * so that 12.5 and 12.50 are the same size, as they are for the database's numeric(6,2).
 */
public record BottleSize(BigDecimal kg) {

  private static final BigDecimal MAX_KG = BigDecimal.valueOf(50);
  private static final int MAX_DECIMALS = 2;

  public BottleSize {
    if (kg == null) {
      throw new InvalidDomainValueException("bottle size must not be null");
    }
    kg = kg.stripTrailingZeros();
    if (kg.scale() < 0) {
      kg = kg.setScale(0);
    }
    if (kg.signum() <= 0 || kg.compareTo(MAX_KG) > 0) {
      throw new InvalidDomainValueException("bottle size must be above 0 and at most 50 kg");
    }
    if (kg.scale() > MAX_DECIMALS) {
      throw new InvalidDomainValueException("bottle size must have at most two decimals");
    }
  }

  public static BottleSize of(BigDecimal kg) {
    return new BottleSize(kg);
  }

  /** Plain decimal without exponent or trailing zeros, e.g. {@code 12.5} or {@code 6}. */
  public String plain() {
    return kg.toPlainString();
  }
}
