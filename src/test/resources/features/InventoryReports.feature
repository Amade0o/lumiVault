Feature: Inventory data used by the dashboard

  Scenario: Start with an empty catalog
    Then the catalog should contain 0 products
    And the category list should be empty

  Scenario: Read products and category from the catalog
    Given I create category "Iluminacion"
    And I add product "LED lamp" with barcode "00012" to category "Iluminacion"
    And I add product "Switch" with barcode "00013", sale price 8.50, and stock 3
    Then the catalog should contain 2 products
    And the category list should contain only "Iluminacion"
    And barcode "00012" should identify "LED lamp" with sale price 15.00 and stock 0
    And barcode "00013" should identify "Switch" with sale price 8.50 and stock 3
