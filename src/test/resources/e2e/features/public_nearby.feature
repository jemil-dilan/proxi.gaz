Feature: Public nearby search

  # Each scenario uses its own brand, so vendors made open by other features never appear.
  # The e2e profile sets the radius to 4000 m (max 12000 m) and 20 searches per minute.
  Scenario: Open vendors with a sellable offer are listed nearest first with their prices
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG066 Tradex' exists
    And a vendor 'PXG066 One Km' with phone '+237699066001' at 4.0573, 9.7048
    And I add the offer 'PXG066 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And I add the offer 'PXG066 Tradex' '6' kg priced 3200 with exchange and 15000 without
    And that vendor opens its shop
    And a vendor 'PXG066 Next Door' with phone '+237699066002' at 4.0484, 9.7048
    And I add the offer 'PXG066 Tradex' '12.5' kg priced 7000 with exchange and 26000 without
    And that vendor opens its shop
    And a vendor 'PXG066 Closed' with phone '+237699066003' at 4.0485, 9.7048
    And I add the offer 'PXG066 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And a vendor 'PXG066 Switched Off' with phone '+237699066004' at 4.0486, 9.7048
    And I add the offer 'PXG066 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And I switch the last offer off as admin
    And that vendor opens its shop
    And a vendor 'PXG066 Inactive' with phone '+237699066005' at 4.0487, 9.7048
    And I add the offer 'PXG066 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And that vendor is deactivated
    When I search nearby 4.0483, 9.7048 for the brand 'PXG066 Tradex'
    Then the nearby vendors are 'PXG066 Next Door, PXG066 One Km'
    And the applied radius is 4000 metres
    And nearby vendor 'PXG066 One Km' is about 1000 metres away and sells '6 kg at 3200/15000, 12.5 kg at 6500/25000'
    And nearby vendor 'PXG066 One Km' is at latitude 4.0573, longitude 9.7048
    And the nearby response has no phone number and is not cached

  Scenario: The brand name ignores case and spacing, the size filters, an unknown brand finds nothing
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG066 Camgaz' exists
    And a vendor 'PXG066 Bonanjo' with phone '+237699066011' at 4.0178, 9.6906
    And I add the offer 'PXG066 Camgaz' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And a vendor 'PXG066 Bonanjo Small' with phone '+237699066012' at 4.0179, 9.6906
    And I add the offer 'PXG066 Camgaz' '6' kg priced 3200 with exchange and 15000 without
    And that vendor opens its shop
    When I search nearby 4.0178, 9.6906 for the brand '  pxg066   CAMGAZ '
    Then the nearby vendors are 'PXG066 Bonanjo, PXG066 Bonanjo Small'
    When I search nearby 4.0178, 9.6906 for the brand 'PXG066 Camgaz' in '6' kg
    Then the nearby vendors are 'PXG066 Bonanjo Small'
    When I search nearby 4.0178, 9.6906 for the brand 'PXG066 Nobody Sells This'
    Then the nearby vendors are ''

  Scenario: The radius comes from configuration and is capped
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG066 Far Gas' exists
    And a vendor 'PXG066 Five Km' with phone '+237699066021' at 4.0933, 9.7048
    And I add the offer 'PXG066 Far Gas' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    When I search nearby 4.0483, 9.7048 for the brand 'PXG066 Far Gas'
    Then the nearby vendors are ''
    And the applied radius is 4000 metres
    When I search nearby 4.0483, 9.7048 for the brand 'PXG066 Far Gas' within 6000 metres
    Then the nearby vendors are 'PXG066 Five Km'
    And the applied radius is 6000 metres
    When I search nearby 4.0483, 9.7048 for the brand 'PXG066 Far Gas' within 50000 metres
    Then the applied radius is 12000 metres

  Scenario Outline: Invalid searches are rejected
    When I try to search nearby with '<query>'
    Then The last request failed with the http status 'BAD_REQUEST' and error code 'PROXIGAZ-400-002'

    Examples:
      | query                           |
      | lat=0.5&lng=9.7048              |
      | lat=9.7048&lng=4.0483           |
      | lng=9.7048                      |
      | lat=4.0483&lng=9.7048&radiusM=0 |
      | lat=4.0483&lng=9.7048&sizeKg=0  |

  Scenario: The search is rate limited per client address
    When I search nearby 20 times
    And I try to search nearby with 'lat=4.0483&lng=9.7048'
    Then The last request failed with the http status 'TOO_MANY_REQUESTS' and error code 'PROXIGAZ-429-001'
    And the last response tells when to retry
