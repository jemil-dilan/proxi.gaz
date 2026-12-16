Feature: Order lifecycle
  Tracking, vendor dashboard, vendor accept/start/handover, client cancel and
  reception confirm, all gated by the tracking token or the vendor session.

  Background:
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXGLIFE Tradex' exists
    And a vendor 'PXGLIFE Vendor' with phone '+237699023001'
    And I add the offer 'PXGLIFE Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected

  Scenario: The full happy path from proposal to verified reception
    When I create the tracked pickup order for client phone '+237699023101'
    When I sign in as that vendor
    And I list my orders
    Then my orders contain the created order with status 'EN_ATTENTE'
    When I accept the created order
    Then the created order status in the database is 'CONFIRMEE'
    When I start the created order
    Then the created order status in the database is 'EN_COURS'
    When I hand over the created order with the code from the database
    Then the created order status in the database is 'LIVREE'
    When I track the created order with its tracking token
    Then the tracked order status is 'LIVREE' and the vendor name is 'PXGLIFE Vendor'
    When I confirm reception of the created order with its tracking token
    Then the created order status in the database is 'LIVREE_VERIFIEE'
    And the order active slot is freed in the database

  Scenario: Three wrong handover codes lock the order
    When I create the tracked pickup order for client phone '+237699023102'
    When I sign in as that vendor
    And I accept the created order
    And I start the created order
    And I hand over the created order with a wrong code
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-016'
    And I hand over the created order with a wrong code
    And I hand over the created order with a wrong code
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-015'
    And the handover code is locked in the database
    When I hand over the created order with the code from the database
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-015'
    And the created order status in the database is 'EN_COURS'

  Scenario: The client cancels a pending order and the slot is freed
    When I create the tracked pickup order for client phone '+237699023103'
    When I cancel the created order with its tracking token
    Then the created order status in the database is 'ANNULEE'
    And the order active slot is freed in the database
    When I track the created order with its tracking token
    Then the tracked order status is 'ANNULEE'
    When I try to confirm reception of the created order with its tracking token
    Then The last request failed with the http status 'CONFLICT' and error code 'PROXIGAZ-409-014'

  Scenario: A wrong tracking token is indistinguishable from an unknown order
    When I create the tracked pickup order for client phone '+237699023104'
    When I try to track the created order with the wrong tracking token
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-005'
    When I try to cancel the created order with the wrong tracking token
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-005'

  # Each fallback scenario uses its own catalogue brand: vendors created by earlier
  # scenarios stay in the shared e2e database, and a brand only this scenario's vendors
  # sell keeps the fallback candidate pool deterministic.
  Scenario: A refused proposal falls back to the next vendor
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXGLIFE FB1 Tradex' exists
    And I add the offer 'PXGLIFE FB1 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And a vendor 'PXGLIFE FB1 Next' with phone '+237699023201'
    And I add the offer 'PXGLIFE FB1 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I create the tracked delivery order for client phone '+237699023202' from the vendor 'PXGLIFE Vendor' on brand 'PXGLIFE FB1 Tradex'
    When I sign in as the vendor 'PXGLIFE Vendor'
    And I refuse the created order
    Then the created order status in the database is 'EN_ATTENTE'
    And the current offer in the database addresses the vendor 'PXGLIFE FB1 Next' with attempt 2
    When I track the created order with its tracking token
    Then the tracked order status is 'EN_ATTENTE' and the vendor name is 'PXGLIFE FB1 Next'
    And the tracked order attempt count is 2 and its offer expires in the future
    When I sign in as the vendor 'PXGLIFE FB1 Next'
    And I accept the created order
    Then the created order status in the database is 'CONFIRMEE'

  Scenario: A refused pickup order expires without any fallback
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXGLIFE FB2 Tradex' exists
    And I add the offer 'PXGLIFE FB2 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And I am not connected
    When I create the tracked pickup order for client phone '+237699023204'
    Given I am connected with the scopes 'admin'
    And a vendor 'PXGLIFE FB2 Next' with phone '+237699023203'
    And I add the offer 'PXGLIFE FB2 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    When I sign in as the vendor 'PXGLIFE Vendor'
    And I refuse the created order
    Then the created order status in the database is 'EXPIREE'
    And the order terminal reason in the database is 'PICKUP_NO_FALLBACK'
    And no offer was ever addressed to the vendor 'PXGLIFE FB2 Next'

  Scenario: Three refusals exhaust the fallback attempts
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXGLIFE FB3 Tradex' exists
    And I add the offer 'PXGLIFE FB3 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And a vendor 'PXGLIFE FB3 Next 2' with phone '+237699023205' at 4.0484, 9.7048
    And I add the offer 'PXGLIFE FB3 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And a vendor 'PXGLIFE FB3 Next 3' with phone '+237699023206' at 4.0485, 9.7048
    And I add the offer 'PXGLIFE FB3 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I create the tracked delivery order for client phone '+237699023207' from the vendor 'PXGLIFE Vendor' on brand 'PXGLIFE FB3 Tradex'
    When I sign in as the vendor 'PXGLIFE Vendor'
    And I refuse the created order
    Then the current offer in the database addresses the vendor 'PXGLIFE FB3 Next 2' with attempt 2
    When I sign in as the vendor 'PXGLIFE FB3 Next 2'
    And I refuse the created order
    Then the current offer in the database addresses the vendor 'PXGLIFE FB3 Next 3' with attempt 3
    When I sign in as the vendor 'PXGLIFE FB3 Next 3'
    And I refuse the created order
    Then the created order status in the database is 'EXPIREE'
    And the order terminal reason in the database is 'ATTEMPTS_EXHAUSTED'
    When I track the created order with its tracking token
    Then the tracked order attempt count is 3 and its offer has no expiry

  Scenario: A more expensive vendor is excluded from the fallback
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXGLIFE FB4 Tradex' exists
    And I add the offer 'PXGLIFE FB4 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And a vendor 'PXGLIFE FB4 Pricier' with phone '+237699023208' at 4.0484, 9.7048
    And I add the offer 'PXGLIFE FB4 Tradex' '12.5' kg priced 6600 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I create the tracked delivery order for client phone '+237699023209' from the vendor 'PXGLIFE Vendor' on brand 'PXGLIFE FB4 Tradex'
    When I sign in as the vendor 'PXGLIFE Vendor'
    And I refuse the created order
    Then the created order status in the database is 'EXPIREE'
    And the order terminal reason in the database is 'NO_ELIGIBLE_VENDOR'
    And no offer was ever addressed to the vendor 'PXGLIFE FB4 Pricier'

  Scenario: A vendor cannot refuse an order addressed to another vendor
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXGLIFE FB5 Tradex' exists
    And a vendor 'PXGLIFE FB5 Bystander' with phone '+237699023210'
    And I add the offer 'PXGLIFE FB5 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I create the tracked pickup order for client phone '+237699023211'
    When I sign in as the vendor 'PXGLIFE Vendor'
    And I refuse the created order
    Then The last request failed with the http status 'NOT_FOUND' and error code 'PROXIGAZ-404-005'
    And the created order status in the database is 'EN_ATTENTE'

  Scenario: The expiry sweep dispatches the fallback when the vendor never answers
    Given I am connected with the scopes 'admin'
    And the catalogue brand 'PXGLIFE FB6 Tradex' exists
    And I add the offer 'PXGLIFE FB6 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And a vendor 'PXGLIFE FB6 Next' with phone '+237699023212' at 4.0484, 9.7048
    And I add the offer 'PXGLIFE FB6 Tradex' '12.5' kg priced 6500 with exchange and 25000 without
    And that vendor opens its shop
    And I am not connected
    When I create the tracked delivery order for client phone '+237699023213' from the vendor 'PXGLIFE Vendor' on brand 'PXGLIFE FB6 Tradex'
    When the current offer of the created order expires in the past
    And I wait for the offer sweep to run
    Then the created order status in the database is 'EN_ATTENTE'
    And the current offer in the database addresses the vendor 'PXGLIFE FB6 Next' with attempt 2
