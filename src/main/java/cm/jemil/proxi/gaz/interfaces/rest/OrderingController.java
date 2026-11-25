/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.QuoteUseCase;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.OrderingApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.MoneyDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteRequestDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/** Public ordering endpoints; for now only the quote (PXG-067). */
@RestController
@RequiredArgsConstructor
class OrderingController implements OrderingApi {

  private final QuoteUseCase quoteUseCase;
  private final HttpServletRequest request;

  @Override
  public ResponseEntity<QuoteDTO> quoteOrder(QuoteRequestDTO body) {
    // Connection address only, like the nearby search (ADR 0017).
    var quote =
        quoteUseCase.execute(
            new QuoteUseCase.Query(
                request.getRemoteAddr(),
                VendorOfferId.from(body.getBrandLinkId()),
                body.getHasEmptyBottle(),
                body.getIsPickup()));
    var dto =
        new QuoteDTO(
            body.getBrandLinkId(),
            body.getHasEmptyBottle(),
            body.getIsPickup(),
            toMoneyDto(quote.unitPrice()),
            toMoneyDto(quote.deliveryFee()),
            toMoneyDto(quote.total()),
            LocalDateTime.ofInstant(quote.quotedAt(), ZoneOffset.UTC));
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(dto);
  }

  /** Same shape as every other amount in the contract: value and ISO 4217 currency. */
  private static MoneyDTO toMoneyDto(Money money) {
    return new MoneyDTO(money.amount(), MoneyDTO.CurrencyEnum.fromValue(money.currency().name()));
  }
}
