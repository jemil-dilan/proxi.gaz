/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class OrderStatusTest {

  private static final Set<String> ALLOWED_TRANSITIONS =
      Set.of(
          "EN_ATTENTE->EN_ATTENTE",
          "EN_ATTENTE->CONFIRMEE",
          "EN_ATTENTE->EXPIREE",
          "EN_ATTENTE->ANNULEE",
          "EN_ATTENTE->ECHOUEE",
          "CONFIRMEE->EN_COURS",
          "CONFIRMEE->ANNULEE",
          "CONFIRMEE->ECHOUEE",
          "EN_COURS->LIVREE",
          "EN_COURS->ECHOUEE",
          "LIVREE->LIVREE_VERIFIEE");

  @ParameterizedTest(name = "{0} -> {1} allowed={2}")
  @MethodSource("allTransitions")
  void transitionMatrix_matchesAnalysisForEveryStatusPair(
      OrderStatus from, OrderStatus to, boolean allowed) {
    assertThat(from.canTransitionTo(to)).isEqualTo(allowed);

    if (allowed) {
      assertThat(from.transitionTo(to)).isEqualTo(to);
    } else {
      assertThatThrownBy(() -> from.transitionTo(to))
          .isInstanceOf(InvalidOrderStatusTransitionException.class);
    }
  }

  @ParameterizedTest
  @MethodSource("statusLabels")
  void statusCode_hasSpecificationLabel(OrderStatus status, String label) {
    assertThat(status.label()).isEqualTo(label);
    assertThat(OrderStatus.fromLabel(label)).isEqualTo(status);
  }

  private static Stream<Arguments> allTransitions() {
    return Arrays.stream(OrderStatus.values())
        .flatMap(
            from ->
                Arrays.stream(OrderStatus.values())
                    .map(
                        to ->
                            Arguments.of(
                                from,
                                to,
                                ALLOWED_TRANSITIONS.contains(from.name() + "->" + to.name()))));
  }

  private static Stream<Arguments> statusLabels() {
    return Stream.of(
        Arguments.of(OrderStatus.EN_ATTENTE, "En attente"),
        Arguments.of(OrderStatus.CONFIRMEE, "Confirmée"),
        Arguments.of(OrderStatus.EN_COURS, "En cours"),
        Arguments.of(OrderStatus.LIVREE, "Livrée"),
        Arguments.of(OrderStatus.LIVREE_VERIFIEE, "Livrée & Vérifiée"),
        Arguments.of(OrderStatus.EXPIREE, "Expirée"),
        Arguments.of(OrderStatus.ANNULEE, "Annulée"),
        Arguments.of(OrderStatus.ECHOUEE, "Échouée"));
  }
}
