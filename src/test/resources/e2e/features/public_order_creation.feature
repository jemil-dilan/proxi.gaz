Feature: Public order creation

  Scenario: A pickup order creates an order, first offer, and audit events
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG022 Tradex' exists
    And a vendor 'PXG022 Pickup' with phone '+237699022001'
    And I add the offer 'PXG022 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I create a pickup order for client phone '+237699022101' with an empty bottle and quoted total 6500 XAF
    Then order creation succeeds with a public reference and one-time tracking token
    And the order has one proposed offer and its creation events

  Scenario: A delivery order requires location and landmark
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG022 Delivery' exists
    And a vendor 'PXG022 Delivery' with phone '+237699022002' charging 500 for delivery
    And I add the offer 'PXG022 Delivery' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I try to create a delivery order without location or landmark
    Then The last request failed with the http status 'BAD_REQUEST' and error code 'PROXIGAZ-400-002'

  Scenario: A changed price is returned without creating an order
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG022 Changed Price' exists
    And a vendor 'PXG022 Price' with phone '+237699022003' charging 500 for delivery
    And I add the offer 'PXG022 Changed Price' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I change the last offer prices to 7000 with exchange and 25000 without
    And I am not connected
    When I try to create a pickup order for client phone '+237699022103' with an empty bottle and quoted total 6500 XAF
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-011'
    And the changed-price response includes the current total 7000 XAF

  Scenario: An unavailable offer is rejected before order creation
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG022 Unavailable' exists
    And a vendor 'PXG022 Closed' with phone '+237699022004'
    And I add the offer 'PXG022 Unavailable' '12.5' kg priced 6500 with exchange and 25000 without
    And I switch the last offer off as admin
    And that vendor opens its shop
    And I am not connected
    When I try to create a pickup order for client phone '+237699022104' with an empty bottle and quoted total 6500 XAF
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-013'

  Scenario: A client cannot have more than two active orders
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG022 Active Limit' exists
    And a vendor 'PXG022 Active Limit' with phone '+237699022005'
    And I add the offer 'PXG022 Active Limit' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I create two pickup orders for client phone '+237699022105'
    And I try to create another pickup order for client phone '+237699022105'
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-010'

  Scenario: Order, offer, and events roll back together if audit persistence fails
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG022 Rollback' exists
    And a vendor 'PXG022 Rollback' with phone '+237699022007'
    And I add the offer 'PXG022 Rollback' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I try to create an order while order-event writes fail for client phone '+237699022107'
    Then no order was persisted for client phone '+237699022107'

  Scenario: Concurrent requests reserve only two active slots for one phone
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG022 Concurrent' exists
    And a vendor 'PXG022 Concurrent' with phone '+237699022006'
    And I add the offer 'PXG022 Concurrent' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When ten pickup order requests arrive concurrently for client phone '+237699022106'
    Then exactly two order requests succeed and the rest are rejected with conflict or rate limit
