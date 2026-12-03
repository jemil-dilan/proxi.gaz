/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.shared.SearchRadiusPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetSettingsUseCaseTest {
  @Mock private Configurations configurations;
  @InjectMocks private GetSettingsUseCase objectUnderTest;

  @Test
  void execute_shouldReturnTheEffectiveSearchRadius() {
    when(configurations.searchRadiusMeters()).thenReturn((4000));
    when(configurations.searchRadiusMaxMeters()).thenReturn((12000));

    var settings = objectUnderTest.execute();

    assertThat(settings).isEqualTo(new SearchRadiusPolicy(4000, 12000));
  }

  @Test
  void execute_shouldFailFastOnAMaximumBelowTheDefault() {
    when(configurations.searchRadiusMeters()).thenReturn((5000));
    when(configurations.searchRadiusMaxMeters()).thenReturn((1000));

    assertThatThrownBy(() -> objectUnderTest.execute())
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
