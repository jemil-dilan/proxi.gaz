/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.usecase.GetSettingsUseCase;
import cm.jemil.proxi.gaz.domain.shared.SearchRadiusPolicy;
import org.junit.jupiter.api.Test;

class SettingsControllerTest {

  @Test
  void getSettings_shouldExposeTheEffectiveSearchRadius() {
    var useCase = mock(GetSettingsUseCase.class);
    when(useCase.execute())
        .thenReturn(new GetSettingsUseCase.Settings(new SearchRadiusPolicy(4000, 12000)));

    var response = new SettingsController(useCase).getSettings();

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().getSearchRadiusMeters()).isEqualTo(4000);
    assertThat(response.getBody().getSearchRadiusMaxMeters()).isEqualTo(12000);
  }
}
