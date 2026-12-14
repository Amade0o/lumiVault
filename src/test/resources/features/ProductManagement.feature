Feature: Product management

  Scenario: Register and update a product with a long barcode
    Given I add product "LED lamp" with barcode "0001234567890123456789", sale price 700.50, and stock 0
    And I add product "Other lamp" with barcode "1234567890123456789", sale price 100.00, and stock 2
    Then barcode "0001234567890123456789" should identify "LED lamp" with sale price 700.50 and stock 0
    When I set the sale price of barcode "0001234567890123456789" to 825.25
    Then barcode "0001234567890123456789" should identify "LED lamp" with sale price 825.25 and stock 0
    And barcode "1234567890123456789" should identify "Other lamp" with sale price 100.00 and stock 2
    And the latest movement for barcode "0001234567890123456789" should be PRICE_UPDATE with quantity 0

  Scenario: Reject a duplicate barcode
    Given I add product "LED lamp" with barcode "0001234567890123456789", sale price 700.50, and stock 0
    Then a second product with barcode "0001234567890123456789" should be rejected
    And barcode "0001234567890123456789" should identify "LED lamp" with sale price 700.50 and stock 0
    And the catalog should contain 1 products

  Scenario: Remove a product by its barcode
    Given I add product "Old lamp" with barcode "00012", sale price 10.00, and stock 5
    And I add product "Current lamp" with barcode "12", sale price 20.00, and stock 0
    When I remove product with barcode "00012"
    Then barcode "00012" should be absent from the catalog
    And barcode "12" should identify "Current lamp" with sale price 20.00 and stock 0

  Scenario: Reject removal of an unknown barcode
    Then removing missing barcode "00099" should fail

  Scenario: Keep an item whose sale price is zero
    Given I add product "Price pending" with barcode "00123", sale price 0.00, and stock 1
    Then barcode "00123" should identify "Price pending" with sale price 0.00 and stock 1

  Scenario: Consult consecutive barcodes after a price correction
    Given I add product "Warm lamp" with barcode "000123", sale price 0.00, and stock 0
    And I add product "Cool lamp" with barcode "123", sale price 800.00, and stock 0
    When I set the sale price of barcode "000123" to 1299.95
    Then barcode "000123" should identify "Warm lamp" with sale price 1299.95 and stock 0
    And barcode "123" should identify "Cool lamp" with sale price 800.00 and stock 0
    And barcode "0123" should be absent from the catalog
    And barcode "000123" should identify "Warm lamp" with sale price 1299.95 and stock 0
