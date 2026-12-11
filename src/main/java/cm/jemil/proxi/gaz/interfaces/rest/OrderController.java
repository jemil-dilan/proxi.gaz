/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.CancelOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.ConfirmReceptionUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateOrderUseCase;
import cm.jemil.proxi.gaz.application.usecase.TrackOrderUseCase;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.OrderApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreateOrderRequestDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.OrderCreatedDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.TrackingOrderDTO;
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
  private final TrackOrderUseCase trackOrderUseCase;
  private final CancelOrderUseCase cancelOrderUseCase;
  private final ConfirmReceptionUseCase confirmReceptionUseCase;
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

  @Override
  public ResponseEntity<TrackingOrderDTO> trackOrder(String publicRef, String xTrackingToken) {
    var response =
        trackOrderUseCase.execute(new TrackOrderUseCase.Command(publicRef, xTrackingToken));
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(restMapper.toDTO(response.order()));
  }

  @Override
  public ResponseEntity<Void> cancelOrder(String publicRef, String xTrackingToken) {
    cancelOrderUseCase.execute(new CancelOrderUseCase.Command(publicRef, xTrackingToken));
    return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
  }

  @Override
  public ResponseEntity<Void> confirmReception(String publicRef, String xTrackingToken) {
    confirmReceptionUseCase.execute(new ConfirmReceptionUseCase.Command(publicRef, xTrackingToken));
    return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
  }
}
