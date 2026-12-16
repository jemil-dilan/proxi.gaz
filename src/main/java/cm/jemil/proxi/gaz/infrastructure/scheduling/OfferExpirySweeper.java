/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.scheduling;

import cm.jemil.proxi.gaz.application.usecase.ExpireProposedOffersUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs the offer-expiry sweep (ADR 0004): expired proposals get their fallback dispatch or expire
 * the order. Interval: {@code proxigaz.orders.offer-expiry-sweep-interval} (default 60s). Failures
 * are logged, never thrown: a broken sweep must not kill the scheduler.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferExpirySweeper {

  private final ExpireProposedOffersUseCase expireProposedOffersUseCase;

  @Scheduled(fixedDelayString = "${proxigaz.orders.offer-expiry-sweep-interval:60s}")
  public void sweep() {
    try {
      expireProposedOffersUseCase.execute();
    } catch (RuntimeException e) {
      log.error("OFFER_SWEEP_ABORTED", e);
    }
  }
}
