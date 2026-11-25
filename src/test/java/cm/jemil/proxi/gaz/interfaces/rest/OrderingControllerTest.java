/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.usecase.QuoteUseCase;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.MoneyDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.QuoteRequestDTO;
import java.time.Instant;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;

class OrderingControllerTest {

  private final QuoteUseCase useCase = mock(QuoteUseCase.class);
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final OrderingController controller = new OrderingController(useCase, request);

  @Test
  void quoteOrder_shouldMapTheBreakdownInXafAndForbidCaching() {
    request.setRemoteAddr("198.51.100.7");
    request.addHeader("X-Forwarded-For", "203.0.113.9");
    var id = VendorOfferId.generate();
    when(useCase.execute(any()))
        .thenReturn(
            new QuoteUseCase.Quote(
                Money.fcfa(6500),
                Money.fcfa(500),
                Money.fcfa(7000),
                Instant.parse("2026-11-25T12:00:00Z")));

    var response = controller.quoteOrder(new QuoteRequestDTO(id.value(), true, false));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getHeaders().getCacheControl()).isEqualTo("no-store");
    var body = response.getBody();
    assertThat(body.getBrandLinkId()).isEqualTo(id.value());
    assertThat(body.getHasEmptyBottle()).isTrue();
    assertThat(body.getIsPickup()).isFalse();
    assertThat(body.getUnitPrice().getValue()).isEqualByComparingTo("6500");
    assertThat(body.getDeliveryFee().getValue()).isEqualByComparingTo("500");
    assertThat(body.getTotal().getValue()).isEqualByComparingTo("7000");
    assertThat(body.getTotal().getCurrency()).isEqualTo(MoneyDTO.CurrencyEnum.XAF);
    assertThat(body.getQuotedAt()).isEqualTo(LocalDateTime.parse("2026-11-25T12:00:00"));
    var captor = ArgumentCaptor.forClass(QuoteUseCase.Query.class);
    verify(useCase).execute(captor.capture());
    assertThat(captor.getValue())
        .isEqualTo(new QuoteUseCase.Query("198.51.100.7", id, true, false));
  }
}
