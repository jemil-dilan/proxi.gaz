Feature: Vendor self-service availability and open status

  Background:
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXG065 Tradex' exists

  Scenario: A vendor switches an offer on and off and opens and closes its shop
    Given a vendor 'PXG065 Depot Akwa' with phone '+237699065001'
    And I add the offer 'PXG065 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And I switch the last offer off as admin
    When I sign in as that vendor
    And I list my offers
    Then the vendor's offers are 'PXG065 Tradex 12.5'
    When I switch the last offer on without an end
    Then the last offer is available until the end of the day in Douala
    And the offer response is priced 6500 with exchange and 25000 without
    When I switch the last offer off
    Then the last offer is unavailable
    And my session shows the shop closed
    When I open my shop
    Then my session shows the shop open
    When I close my shop
    Then my session shows the shop closed
    And the vendor activity log lists 'VENDOR_AVAILABILITY_CHANGED, VENDOR_AVAILABILITY_CHANGED, VENDOR_OPEN_STATUS_CHANGED, VENDOR_OPEN_STATUS_CHANGED'

  Scenario: The admin sees whether a vendor is open but the toggle stays the vendor's
    Given a vendor 'PXG065 Depot Bonapriso' with phone '+237699065002'
    When I sign in as that vendor
    And I open my shop
    And I am connected with the scopes 'admin'
    Then the admin vendor detail shows open now true

  Scenario: An available offer must end in the future
    Given a vendor 'PXG065 Depot Deido' with phone '+237699065003'
    And I add the offer 'PXG065 Tradex' '6' kg priced 3000 with exchange and 15000 without
    When I sign in as that vendor
    And I try to switch the last offer on until an hour ago
    Then The last request failed with the http status 'BAD_REQUEST' and error code 'PROXIGAZ-400-002'

  Scenario: A vendor cannot touch another vendor's offer or a removed one
    Given a vendor 'PXG065 Depot Bali' with phone '+237699065004'
    And I add the offer 'PXG065 Tradex' '6' kg priced 3000 with exchange and 15000 without
    And a vendor 'PXG065 Depot Bassa' with phone '+237699065005'
    When I sign in as that vendor
    And I try to switch the last offer on
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-003'
    Given I am connected with the scopes 'admin'
    And a vendor 'PXG065 Depot Bepanda' with phone '+237699065006'
    And I add the offer 'PXG065 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And I remove the last offer
    When I sign in as that vendor
    And I try to switch the last offer on
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-003'

  Scenario: An inactive vendor is refused
    Given a vendor 'PXG065 Depot Closed' with phone '+237699065007'
    And that vendor is deactivated
    When I sign in as that vendor
    And I try to open my shop
    Then The last request failed with the http status 'FORBIDDEN' and error code 'PROXIGAZ-403-002'
    When I try to list my offers
    Then The last request failed with the http status 'FORBIDDEN' and error code 'PROXIGAZ-403-002'

  Scenario: Vendor self-service needs a vendor session
    When I try to open my shop
    Then The last request failed with the http status 'UNAUTHORIZED'
    Given I am not connected
    When I try to list my offers
    Then The last request failed with the http status 'UNAUTHORIZED'
