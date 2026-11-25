/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.application.usecase.FindNearbyVendorsUseCase;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.api.DiscoveryApi;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.MoneyDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbyBrandOfferDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbySearchResultDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.NearbyVendorDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

/** Public discovery (PXG-066): no authentication, rate limited per client IP. */
@RestController
@RequiredArgsConstructor
@Validated
class DiscoveryController implements DiscoveryApi {

  private final FindNearbyVendorsUseCase findNearbyVendorsUseCase;
  private final HttpServletRequest request;

  @Override
  public ResponseEntity<NearbySearchResultDTO> findNearbyVendors(
      Double lat,
      Double lng,
      @Nullable String brand,
      @Nullable BigDecimal sizeKg,
      @Nullable Integer radiusM) {
    // The connection address, as for the admin login: X-Forwarded-For is ignored until a trusted
    // proxy is configured (ADR 0017), so a client cannot pick its own rate-limit key.
    var result =
        findNearbyVendorsUseCase.execute(
            new FindNearbyVendorsUseCase.Query(
                request.getRemoteAddr(), GeoPoint.of(lat, lng), brand, sizeKg, radiusM));
    var body =
        new NearbySearchResultDTO(
            result.radiusMeters(),
            result.vendors().stream().map(DiscoveryController::toDto).toList());
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
  }

  /** Explicit mapping: only these fields ever leave the server (D16: no phone). */
  private static NearbyVendorDTO toDto(NearbyVendor vendor) {
    var dto =
        new NearbyVendorDTO(
            vendor.vendorId().value(),
            vendor.name(),
            vendor.isStation(),
            (int) Math.round(vendor.distanceMeters()),
            0,
            vendor.offers().stream()
                .map(
                    offer ->
                        new NearbyBrandOfferDTO(
                            offer.vendorBrandId(),
                            offer.brandName(),
                            offer.sizeKg().stripTrailingZeros(),
                            toMoneyDto(offer.priceWithExchange().money()),
                            toMoneyDto(offer.priceWithoutExchange().money())))
                .toList());
    dto.setAddressText(vendor.addressText());
    dto.setDeliveryFeeType(vendor.deliveryFeeType());
    dto.setDeliveryFeeAmount(toMoneyDto(vendor.deliveryFeeAmount()));
    dto.setRatingAverage(null);
    return dto;
  }

  /** Same shape as every other amount in the contract: value and ISO 4217 currency. */
  private static @Nullable MoneyDTO toMoneyDto(@Nullable Money money) {
    return money == null
        ? null
        : new MoneyDTO(money.amount(), MoneyDTO.CurrencyEnum.fromValue(money.currency().name()));
  }
}
