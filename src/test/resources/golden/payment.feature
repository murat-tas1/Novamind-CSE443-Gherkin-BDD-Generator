Feature: Display an error message
  Derived from an EARS requirement (complex)

  Scenario: Error message is displayed when the user submits the payment form and the card is declined
    Given the user is logged in
    When the user submits the payment form
    And the card is declined
    Then the shop should display an error message
    And the shop should keep the shopping cart

  Scenario: Error message is not displayed when the card is not declined
    Given the user is logged in
    When the user submits the payment form
    And the card is not declined
    Then the shop should not display an error message
    And the shop should not keep the shopping cart
