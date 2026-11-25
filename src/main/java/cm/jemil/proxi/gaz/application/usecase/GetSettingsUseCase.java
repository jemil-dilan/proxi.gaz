/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.domain.shared.SearchRadiusPolicy;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetSettingsUseCase {
  private final Configurations configurations;

  /** Effective operational settings (ADR 0020); never secrets or security configuration. */
  public SearchRadiusPolicy execute() {
    return new SearchRadiusPolicy(
        configurations.searchRadiusMeters(), configurations.searchRadiusMaxMeters());
  }
}
