Feature: Category management

  Scenario: Save a product in an existing category
    Given I create category "Iluminacion"
    And I add product "LED lamp" with barcode "00012" to category "Iluminacion"
    Then the category list should contain only "Iluminacion"
    And barcode "00012" should belong to category "Iluminacion"

  Scenario: Remove an empty category
    Given I create category "Iluminacion"
    When I remove category "Iluminacion"
    Then the category list should be empty

  Scenario: Reject removal of a category even when its product has zero stock
    Given I create category "Iluminacion"
    And I add product "LED lamp" with barcode "00012" to category "Iluminacion"
    Then removing category "Iluminacion" should be rejected
    And the category list should contain only "Iluminacion"
    And barcode "00012" should belong to category "Iluminacion"
    And barcode "00012" should identify "LED lamp" with sale price 15.00 and stock 0

  Scenario: Reject removal of an unknown category
    Then removing missing category ID 999 should fail
