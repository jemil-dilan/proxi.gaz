/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.domain.shared.SearchRadiusPolicy;
import org.junit.jupiter.api.Test;

class GetSettingsUseCaseTest {

  @Test
  void execute_shouldReturnTheEffectiveSearchRadius() {
    var configurations = mock(Configurations.class);
    when(configurations.searchRadius()).thenReturn(new SearchRadiusPolicy(4000, 12000));

    var settings = new GetSettingsUseCase(configurations).execute();

    assertThat(settings.searchRadius()).isEqualTo(new SearchRadiusPolicy(4000, 12000));
  }
}
