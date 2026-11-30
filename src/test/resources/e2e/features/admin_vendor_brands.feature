Feature: Admin management of a vendor's brand offers

  Background:
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG016 Tradex' exists
    And the catalogue brand 'PXG016 Camgaz' exists

  Scenario: An admin adds, lists, reprices and removes a vendor's offers
    Given a vendor 'PXG016 Depot Akwa' with phone '+237699016001'
    When I add the offer 'PXG016 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    Then the offer response has no warning
    When I add the offer 'PXG016 Camgaz' '6' kg priced 3200 with exchange and 15000 without
    And I add the offer 'PXG016 Tradex' '6' kg priced 3000 with exchange and 14000 without
    And I list the vendor's offers
    Then the vendor's offers are 'PXG016 Camgaz 6, PXG016 Tradex 6, PXG016 Tradex 12.5'
    When I change the last offer prices to 3100 with exchange and 14500 without
    Then the offer response is priced 3100 with exchange and 14500 without
    When I remove the last offer
    And I list the vendor's offers
    Then the vendor's offers are 'PXG016 Camgaz 6, PXG016 Tradex 12.5'
    And the audit log of the last offer lists 'VENDOR_BRAND_ADDED, VENDOR_BRAND_UPDATED, VENDOR_BRAND_REMOVED'

  Scenario: A price without exchange that is not higher is accepted with a warning
    Given a vendor 'PXG016 Depot Bonamoussadi' with phone '+237699016002'
    When I add the offer 'PXG016 Tradex' '12.5' kg priced 6500 with exchange and 6500 without
    Then the offer response has the warning 'PRICE_WITHOUT_EXCHANGE_NOT_HIGHER'

  Scenario: A vendor sells each brand and size once, and can sell it again after a removal
    Given a vendor 'PXG016 Depot Deido' with phone '+237699016003'
    When I add the offer 'PXG016 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And I try to add the offer 'PXG016 Tradex' '12.50' kg priced 7000 with exchange and 26000 without
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-004'
    When I remove the last offer
    And I add the offer 'PXG016 Tradex' '12.5' kg priced 7000 with exchange and 26000 without
    Then the offer response is priced 7000 with exchange and 26000 without

  Scenario: Only active catalogue brands can be offered
    Given a vendor 'PXG016 Depot Bepanda' with phone '+237699016004'
    And the catalogue brand 'PXG016 Retired Gas' is inactive
    When I try to add the offer 'PXG016 Retired Gas' '6' kg priced 3000 with exchange and 15000 without
    Then The last request failed with the http status 'UNPROCESSABLE_CONTENT' and error code 'PROXIGAZ-422-001'
    When I try to add an offer of an unknown brand
    Then The last request failed with the http status 'UNPROCESSABLE_CONTENT' and error code 'PROXIGAZ-422-001'

  Scenario Outline: Invalid offers are rejected
    Given a vendor 'PXG016 Depot Makepe' with phone '<phone>'
    When I try to add the offer 'PXG016 Tradex' '<sizeKg>' kg priced <withExchange> with exchange and <withoutExchange> without
    Then The last request failed with the http status 'BAD_REQUEST' and error code 'PROXIGAZ-400-002'

    Examples:
      | phone         | sizeKg | withExchange | withoutExchange |
      | +237699016005 | 0      | 3000         | 15000           |
      | +237699016006 | 50.5   | 3000         | 15000           |
      | +237699016007 | 12.505 | 3000         | 15000           |
      | +237699016008 | 6      | 0            | 15000           |
      | +237699016009 | 6      | 3000         | 1000001         |

  Scenario: An available offer must end in the future
    Given a vendor 'PXG016 Depot Logbaba' with phone '+237699016010'
    When I try to add an available offer 'PXG016 Tradex' '6' kg that ended an hour ago
    Then The last request failed with the http status 'BAD_REQUEST' and error code 'PROXIGAZ-400-002'

  Scenario: Offers are scoped to their vendor and removed offers are gone
    Given a vendor 'PXG016 Depot Ndokoti' with phone '+237699016011'
    When I add the offer 'PXG016 Tradex' '6' kg priced 3000 with exchange and 15000 without
    Given a vendor 'PXG016 Depot Village' with phone '+237699016012'
    When I try to change the last offer prices through the latest vendor
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-003'
    When I try to remove the last offer through the latest vendor
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-003'
    When I remove the last offer
    And I try to remove the last offer
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-003'

  Scenario: An inactive vendor can still be edited, an unknown vendor cannot
    Given a vendor 'PXG016 Depot Closed' with phone '+237699016013'
    And that vendor is deactivated
    When I add the offer 'PXG016 Camgaz' '6' kg priced 3200 with exchange and 15000 without
    Then the offer response has no warning
    When I try to list the offers of an unknown vendor
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-002'

  Scenario: Vendor offers are admin-only
    Given a vendor 'PXG016 Depot Secure' with phone '+237699016014'
    And I am connected with the scopes 'demo:create'
    When I try to list the vendor's offers
    Then The last request failed with the http status 'FORBIDDEN'
    When I try to add the offer 'PXG016 Tradex' '6' kg priced 3000 with exchange and 15000 without
    Then The last request failed with the http status 'FORBIDDEN'
    Given I am not connected
    When I try to list the vendor's offers
    Then The last request failed with the http status 'UNAUTHORIZED'
    When I try to add the offer 'PXG016 Tradex' '6' kg priced 3000 with exchange and 15000 without
    Then The last request failed with the http status 'UNAUTHORIZED'

  Scenario: Updating and removing an offer requires admin access
    Given a vendor 'PXG016 Depot Edit' with phone '+237699016016'
    When I add the offer 'PXG016 Tradex' '6' kg priced 3000 with exchange and 15000 without
    And I am connected with the scopes 'demo:create'
    When I try to change the last offer prices
    Then The last request failed with the http status 'FORBIDDEN'
    When I try to remove the last offer
    Then The last request failed with the http status 'FORBIDDEN'
    Given I am not connected
    When I try to change the last offer prices
    Then The last request failed with the http status 'UNAUTHORIZED'
    When I try to remove the last offer
    Then The last request failed with the http status 'UNAUTHORIZED'
