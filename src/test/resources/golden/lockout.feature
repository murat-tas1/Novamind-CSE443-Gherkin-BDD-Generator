Feature: Lock the user account
  Derived from an EARS requirement (unwanted behavior)

  Scenario: User account is locked when the user enters an invalid password three times
    Given the user has access to the authentication service
    And the user has entered an invalid password two times
    When the user enters an invalid password
    Then the authentication service should lock the user account
    And the user account should remain locked for 15 minutes

  Scenario: User account is not locked below the limit of three times
    Given the user has access to the authentication service
    And the user has entered an invalid password one time
    When the user enters an invalid password
    Then the authentication service should not lock the user account
