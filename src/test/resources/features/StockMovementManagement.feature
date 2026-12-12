Feature: Stock movement management

  Background:
    Given I add product "Test lamp" with barcode "00012", sale price 15.00, and stock 10

  Scenario Outline: A movement updates stock and records its own history
    When I record a stock <direction> of <quantity> units for barcode "00012"
    Then barcode "00012" should identify "Test lamp" with sale price 15.00 and stock <stock>
    And the latest movement for barcode "00012" should be <type> with quantity <quantity>

    Examples:
      | direction | quantity | stock | type        |
      | entry     | 1        | 11    | STOCK_ENTRY |
      | entry     | 10000    | 10010 | STOCK_ENTRY |
      | exit      | 3        | 7     | STOCK_EXIT  |

  Scenario Outline: Reject a quantity below one without changing stock
    Then a stock entry of <quantity> units for barcode "00012" should be rejected
    And barcode "00012" should identify "Test lamp" with sale price 15.00 and stock 10
    And the latest movement for barcode "00012" should be STOCK_ENTRY with quantity 10

    Examples:
      | quantity |
      | 0        |
      | -5       |

  Scenario: Movements of separate products stay separate
    Given I add product "Other lamp" with barcode "12", sale price 14.00, and stock 5
    When I record a stock entry of 2 units for barcode "00012"
    And I record a stock exit of 1 units for barcode "12"
    Then the latest movement for barcode "00012" should be STOCK_ENTRY with quantity 2
    And the latest movement for barcode "12" should be STOCK_EXIT with quantity 1
