/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.CreateOrderUseCase;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.OrderApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreateOrderRequestDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.OrderCreatedDTO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class OrderController implements OrderApi {

  private final CreateOrderUseCase createOrderUseCase;
  private final RestMapper restMapper;
  private final HttpServletRequest httpServletRequest;

  @Override
  public ResponseEntity<OrderCreatedDTO> createOrder(CreateOrderRequestDTO request) {
    var location =
        request.getClientLocation() == null
            ? null
            : GeoPoint.of(
                request.getClientLocation().getLatitude(),
                request.getClientLocation().getLongitude());
    var response =
        createOrderUseCase.execute(
            new CreateOrderUseCase.Command(
                httpServletRequest.getRemoteAddr(),
                PhoneNumber.fromClientInput(request.getClientPhone()),
                VendorOfferId.from(request.getBrandLinkId()),
                request.getHasEmptyBottle(),
                request.getIsPickup(),
                location,
                request.getClientLandmark(),
                restMapper.toMoney(request.getQuotedTotal())));
    var body =
        new OrderCreatedDTO(
            response.publicRef(),
            response.trackingToken(),
            OrderCreatedDTO.StatusEnum.EN_ATTENTE,
            restMapper.toMoneyDTO(response.total()),
            response.isPickup());
    return ResponseEntity.status(HttpStatus.CREATED)
        .cacheControl(CacheControl.noStore())
        .body(body);
  }
}
