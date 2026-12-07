Feature: Public quote

  # Quotes are sent without credentials. The e2e profile allows 20 public requests per minute.
  Scenario: The total adds the right bottle price and the delivery fee, nothing for pickup
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG067 Tradex' exists
    And a vendor 'PXG067 Depot' with phone '+237699067001' charging 500 for delivery
    And I add the offer 'PXG067 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I note when the last offer and its vendor were last changed
    When I quote the last offer with an empty bottle for delivery
    Then the quote is 6500 + 500 = 7000 XAF
    When I quote the last offer without an empty bottle for delivery
    Then the quote is 25000 + 500 = 25500 XAF
    When I quote the last offer with an empty bottle for pickup
    Then the quote is 6500 + 0 = 6500 XAF
    And quoting changed neither the offer nor its vendor

  Scenario: A vendor without a delivery fee delivers for the bottle price
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG067 Camgaz' exists
    And a vendor 'PXG067 Free Delivery' with phone '+237699067002'
    And I add the offer 'PXG067 Camgaz' '6' kg priced 3200 with exchange and 15000 without
    And that vendor opens its shop
    When I quote the last offer without an empty bottle for delivery
    Then the quote is 15000 + 0 = 15000 XAF

  Scenario: An offer that cannot be sold now is refused with a reason the client can act on
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG067 Tradex' exists
    And a vendor 'PXG067 Closed' with phone '+237699067003'
    And I add the offer 'PXG067 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    When I try to quote the last offer
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-013'
    Given a vendor 'PXG067 Switched Off' with phone '+237699067004'
    And I add the offer 'PXG067 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And I switch the last offer off as admin
    And that vendor opens its shop
    When I try to quote the last offer
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-013'

  Scenario: A removed or unknown offer is not found
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG067 Tradex' exists
    And a vendor 'PXG067 Removed' with phone '+237699067005'
    And I add the offer 'PXG067 Tradex' '6' kg priced 3000 with exchange and 15000 without
    And that vendor opens its shop
    And I remove the last offer
    When I try to quote the last offer
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-003'
    When I try to quote an unknown offer
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-003'

  Scenario Outline: Invalid quote requests are rejected
    When I try to quote with the body '<body>'
    Then The last request failed with the http status 'BAD_REQUEST' and error code 'PROXIGAZ-400-002'

    Examples:
      | body                                                                            |
      | {}                                                                              |
      | {"brandLinkId": "not-a-uuid", "hasEmptyBottle": true, "isPickup": false}        |
      | {"brandLinkId": "8d7d0d7c-1d5e-4c1f-9f0e-3a3b8f6f4a11", "hasEmptyBottle": true} |

  Scenario: Quotes are rate limited per client address
    When I quote an unknown offer 20 times
    And I try to quote an unknown offer
    Then The last request failed with the http status 'TOO_MANY_REQUESTS' and error code 'PROXIGAZ-429-001'
