/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.usecase.CreateDemoUseCase;
import cm.jemil.proxi.gaz.application.usecase.CreateVendorUseCase;
import cm.jemil.proxi.gaz.application.usecase.UpdateDemoUseCase.Command;
import cm.jemil.proxi.gaz.application.views.DemoView;
import cm.jemil.proxi.gaz.application.views.DemoView.DemoView1;
import cm.jemil.proxi.gaz.application.views.DemoView.DemoView2;
import cm.jemil.proxi.gaz.domain.shared.Currency;
import cm.jemil.proxi.gaz.domain.shared.Email;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.CreationResponseDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoCreateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.DemoUpdateDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.MoneyDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.PhoneNumberDTO;
import cm.jemil.proxi.gaz.generated.adapter.rest.inbound.dto.VendorWriteDTO;
import cm.jemil.proxi.gaz.infrastructure.persistence.JpaPhoneNumber;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RestMapperTest {

  private final RestMapper restMapper = new RestMapperImpl();

  private static final UUID DEMO_ID = UUID.fromString("11111111-2222-3333-4444-555555555555");

  @Test
  void instantToOffsetDateTime_shouldPreserveTheUtcOffset() {
    var instant = Instant.parse("2026-12-08T12:55:29.324Z");

    var result = restMapper.mapInstantToOffsetDateTime(instant);

    assertThat(result).isEqualTo(OffsetDateTime.ofInstant(instant, ZoneOffset.UTC));
    assertThat(result.toString()).isEqualTo("2026-12-08T12:55:29.324Z");
  }

  @Test
  void toCommand_shouldMapCreateDtoToCommand() {
    // Given
    var dto = new DemoCreateDTO().name("Demo").description("Description");

    // When
    CreateDemoUseCase.Command command = restMapper.toCommand(dto);

    // Then
    assertThat(command.name()).isEqualTo("Demo");
    assertThat(command.description()).isEqualTo("Description");
  }

  @Test
  void fromDomain_shouldMapUuidToCreationResponse() {
    // When
    CreationResponseDTO response = restMapper.fromDomain(DEMO_ID);

    // Then
    assertThat(response.getNewId()).isEqualTo(DEMO_ID);
  }

  @Test
  void fromDomain_shouldMapView1WithoutDescription() {
    // Given
    DemoView1 view1 = mock(DemoView1.class);
    when(view1.getDemoId()).thenReturn(DEMO_ID);
    when(view1.getName()).thenReturn("Demo");
    when(view1.getReference()).thenReturn("DEMO-001");

    // When
    DemoDTO dto = restMapper.fromDomain(view1);

    // Then
    assertThat(dto.getId()).isEqualTo(DEMO_ID);
    assertThat(dto.getName()).isEqualTo("Demo");
    assertThat(dto.getReference()).isEqualTo("DEMO-001");
    assertThat(dto.getDescription()).isNull();
  }

  @Test
  void fromDomain_shouldMapView2WithDescription() {
    // Given
    DemoView2 view2 = mock(DemoView2.class);
    when(view2.getDemoId()).thenReturn(DEMO_ID);
    when(view2.getName()).thenReturn("Demo");
    when(view2.getReference()).thenReturn("DEMO-001");
    when(view2.getDescription()).thenReturn("Description");

    // When
    DemoDTO dto = restMapper.fromDomain(view2);

    // Then
    assertThat(dto.getId()).isEqualTo(DEMO_ID);
    assertThat(dto.getName()).isEqualTo("Demo");
    assertThat(dto.getReference()).isEqualTo("DEMO-001");
    assertThat(dto.getDescription()).isEqualTo("Description");
  }

  @Test
  void fromDomain_shouldDispatchOnDemoViewInterface() {
    // Given
    DemoView1 view1 = mock(DemoView1.class);
    when(view1.getDemoId()).thenReturn(DEMO_ID);
    when(view1.getName()).thenReturn("Demo");
    when(view1.getReference()).thenReturn("DEMO-001");

    // When
    DemoDTO dto = restMapper.fromDomain((DemoView) view1);

    // Then
    assertThat(dto.getId()).isEqualTo(DEMO_ID);
  }

  @Test
  void toCommand_shouldMapUpdateDtoToCommand() {
    // Given
    var dto = new DemoUpdateDTO().name("Demo").description("Description");

    // When
    Command command = restMapper.toCommand(DEMO_ID, dto);

    // Then
    assertThat(command.demoId()).isEqualTo(DEMO_ID);
    assertThat(command.name()).isEqualTo("Demo");
    assertThat(command.description()).isEqualTo("Description");
  }

  @Test
  void toCreateVendorCommand_shouldAllowMissingEmail() {
    var dto = vendorWrite("+237699002001", 1200);
    dto.setEmail(null);

    var command = restMapper.toCommand(dto);

    assertThat(command.email()).isNull();
  }

  @Test
  void toCreateVendorCommand_shouldNormalizeOptionalEmail() {
    var dto = vendorWrite("+237699002001", 1200).email("  Vendor@Example.Test ");

    var command = restMapper.toCommand(dto);

    assertThat(command.email()).isEqualTo(Email.from("vendor@example.test"));
  }

  @Test
  void toCreateVendorCommand_shouldSplitPhoneAndReadMoney() {
    var command = restMapper.toCommand(vendorWrite("+237699002001", 1200));

    assertThat(command.phone().value()).isEqualTo("+237699002001");
    assertThat(command.deliveryFeeAmount().amount()).isEqualByComparingTo("1200");
    assertThat(command.deliveryFeeAmount().currency()).isEqualTo(Currency.XAF);
  }

  @Test
  void toUpdateVendorCommand_shouldMapEmailAndMoney() {
    var dto = vendorWrite("+237699002001", 750).email("vendor@example.test");
    var vendorId = UUID.randomUUID();

    var command = restMapper.toCommand(vendorId, dto);

    assertThat(command.vendorId().value()).isEqualTo(vendorId);
    assertThat(command.email()).isEqualTo(Email.from("vendor@example.test"));
    assertThat(command.phone().value()).isEqualTo("+237699002001");
    assertThat(command.deliveryFeeAmount().amount()).isEqualByComparingTo("750");
  }

  @Test
  void toPhoneNumberDTO_shouldExposeTheStoredParts() {
    var dto = restMapper.toPhoneNumberDTO(new JpaPhoneNumber("237", "699002001"));

    assertThat(dto.getCountryCode()).isEqualTo("237");
    assertThat(dto.getNumber()).isEqualTo("699002001");
  }

  @Test
  void toMoneyDTO_shouldGiveAStoredAmountTheScaleOfItsCurrency() {
    var stored =
        javax.money.Monetary.getDefaultAmountFactory()
            .setCurrency("XAF")
            .setNumber(new java.math.BigDecimal("3100.00"))
            .create();

    var dto = restMapper.toMoneyDTO(stored);

    assertThat(dto.getValue()).isEqualTo(new java.math.BigDecimal("3100"));
    assertThat(dto.getCurrency()).isEqualTo(MoneyDTO.CurrencyEnum.XAF);
  }

  @Test
  void toMoneyDTO_shouldKeepTheCurrencyOfTheAmount() {
    var dto = restMapper.toMoneyDTO(Money.of(new java.math.BigDecimal("12.50"), Currency.EUR));

    assertThat(dto.getValue()).isEqualByComparingTo("12.50");
    assertThat(dto.getCurrency()).isEqualTo(MoneyDTO.CurrencyEnum.EUR);
  }

  @Test
  void toMoney_shouldRejectAMissingCurrency() {
    var dto = new MoneyDTO(java.math.BigDecimal.TEN, MoneyDTO.CurrencyEnum.XAF);
    dto.setCurrency(null);

    org.assertj.core.api.Assertions.assertThatThrownBy(() -> restMapper.toMoney(dto))
        .isInstanceOf(cm.jemil.proxi.gaz.domain.InvalidDomainValueException.class);
  }

  private static VendorWriteDTO vendorWrite(String phone, int deliveryFeeAmount) {
    return new VendorWriteDTO()
        .name("Vendor")
        .phone(phoneDto(phone))
        .latitude(4.05)
        .longitude(9.70)
        .addressText("Akwa")
        .isStation(false)
        .deliveryFeeType(VendorWriteDTO.DeliveryFeeTypeEnum.FIXED)
        .deliveryFeeAmount(money(deliveryFeeAmount));
  }

  private static PhoneNumberDTO phoneDto(String e164) {
    var phone = PhoneNumber.from(e164);
    return new PhoneNumberDTO(phone.countryCode(), phone.nationalNumber());
  }

  private static MoneyDTO money(int amountFcfa) {
    return new MoneyDTO(java.math.BigDecimal.valueOf(amountFcfa), MoneyDTO.CurrencyEnum.XAF);
  }

  @Test
  void fromDomain_shouldMapVendorIdAndOneTimeSessionToken() {
    var vendorId = VendorId.generate();
    var result = new CreateVendorUseCase.Response(vendorId, "one-time-token");

    var dto = restMapper.fromDomain(result);

    assertThat(dto.getVendorId()).isEqualTo(vendorId.value());
    assertThat(dto.getSessionToken()).isEqualTo("one-time-token");
  }
}
