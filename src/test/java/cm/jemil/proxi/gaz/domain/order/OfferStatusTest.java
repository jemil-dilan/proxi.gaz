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

class OfferStatusTest {

  private static final Set<String> ALLOWED_TRANSITIONS =
      Set.of("PROPOSED->ACCEPTED", "PROPOSED->REFUSED", "PROPOSED->EXPIRED", "PROPOSED->CANCELLED");

  @ParameterizedTest(name = "{0} -> {1} allowed={2}")
  @MethodSource("allTransitions")
  void transitionMatrix_allowsOnlyTransitionsFromSpecification(
      OfferStatus from, OfferStatus to, boolean allowed) {
    assertThat(from.canTransitionTo(to)).isEqualTo(allowed);

    if (allowed) {
      assertThat(from.transitionTo(to)).isEqualTo(to);
    } else {
      assertThatThrownBy(() -> from.transitionTo(to))
          .isInstanceOf(InvalidOfferStatusTransitionException.class);
    }
  }

  private static Stream<Arguments> allTransitions() {
    return Arrays.stream(OfferStatus.values())
        .flatMap(
            from ->
                Arrays.stream(OfferStatus.values())
                    .map(
                        to ->
                            Arguments.of(
                                from,
                                to,
                                ALLOWED_TRANSITIONS.contains(from.name() + "->" + to.name()))));
  }
}
