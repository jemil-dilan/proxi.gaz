/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Order lifecycle states and transitions from Analysis §4.1. */
public enum OrderStatus {
  EN_ATTENTE("En attente"),
  CONFIRMEE("Confirmée"),
  EN_COURS("En cours"),
  LIVREE("Livrée"),
  LIVREE_VERIFIEE("Livrée & Vérifiée"),
  EXPIREE("Expirée"),
  ANNULEE("Annulée"),
  ECHOUEE("Échouée");

  private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED =
      Map.of(
          EN_ATTENTE,
          EnumSet.of(EN_ATTENTE, CONFIRMEE, EXPIREE, ANNULEE, ECHOUEE),
          CONFIRMEE,
          EnumSet.of(EN_COURS, ANNULEE, ECHOUEE),
          EN_COURS,
          EnumSet.of(LIVREE, ECHOUEE),
          LIVREE,
          EnumSet.of(LIVREE_VERIFIEE),
          LIVREE_VERIFIEE,
          EnumSet.noneOf(OrderStatus.class),
          EXPIREE,
          EnumSet.noneOf(OrderStatus.class),
          ANNULEE,
          EnumSet.noneOf(OrderStatus.class),
          ECHOUEE,
          EnumSet.noneOf(OrderStatus.class));

  private final String label;

  OrderStatus(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }

  public boolean canTransitionTo(OrderStatus target) {
    return ALLOWED.getOrDefault(this, Set.of()).contains(target);
  }

  public OrderStatus transitionTo(OrderStatus target) {
    if (!canTransitionTo(target)) {
      throw new InvalidOrderStatusTransitionException(this, target);
    }
    return target;
  }

  public static OrderStatus fromLabel(String label) {
    for (OrderStatus status : values()) {
      if (status.label.equals(label)) {
        return status;
      }
    }
    throw new InvalidDomainValueException("unknown order status label: " + label);
  }
}
