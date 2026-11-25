/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.GetSettingsUseCase;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.SettingsApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.SettingsDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class SettingsController implements SettingsApi {

  private final GetSettingsUseCase getSettingsUseCase;

  @Override
  public ResponseEntity<SettingsDTO> getSettings() {
    var radius = getSettingsUseCase.execute().searchRadius();
    return ResponseEntity.ok(new SettingsDTO(radius.defaultMeters(), radius.maxMeters()));
  }
}
