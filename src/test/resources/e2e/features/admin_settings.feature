Feature: Admin settings

  Scenario: An admin reads the effective search radius from configuration
    Given I am connected with the scopes 'admin'
    When I read the settings
    Then the settings show a search radius of 4000 metres capped at 12000 metres

  Scenario: Settings are admin-only
    When I try to read the settings
    Then The last request failed with the http status 'UNAUTHORIZED'
    Given I am connected with the scopes 'demo:create'
    When I try to read the settings
    Then The last request failed with the http status 'FORBIDDEN'
