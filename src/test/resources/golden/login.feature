Feature: Log in with e-mail and password
  As a registered user
  I want to log in with my e-mail and password
  So that I can access my dashboard

  Scenario: Registered user logs in successfully
    Given the user is a registered user
    When the user logs in with a valid e-mail and password
    Then the user should be able to access the dashboard

  Scenario: Login is rejected for invalid credentials
    Given the user is a registered user
    When the user logs in with an invalid e-mail or password
    Then the user should not be able to access the dashboard

  Scenario: Login is rejected when the password is missing
    Given the user is a registered user
    When the user logs in without entering a password
    Then the user should be informed that the password is required
