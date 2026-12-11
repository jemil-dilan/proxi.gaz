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
