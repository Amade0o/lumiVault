package model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class FixedAmountAdjustmentTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "500|500",
        "+500|500",
        "-500|-500",
        "+125,50|125.50",
        "-20.10|-20.10",
        "-125,50|-125.50",
        "125.5|125.5",
        "+0.01|0.01",
        "-0,01|-0.01",
        "000500|500",
        "0,5|0.5"
    })
    void parsesWholeAndDecimalAmountsWithCommaOrDot(String input, String expected) {
        assertThat(SalePriceAdjustment.parseFixedAmount(input)).isEqualByComparingTo(expected);
    }

    @Test
    void ignoresSurroundingWhitespaceWhenParsing() {
        assertThat(SalePriceAdjustment.parseFixedAmount("  -20,10  ")).isEqualByComparingTo("-20.10");
        assertThat(SalePriceAdjustment.parseFixedAmount("\t+5.5\n")).isEqualByComparingTo("5.5");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "   ", "\t", "abc", "1 000", ".5", "5.", "5,", ",5", "+.5", "-.5",
        "+", "-", "++5", "--5", "+-5", "-+5", "1,2,3", "1.2.3",
        "1,000.50", "1.000,50", "1E3", "5%", "$500", "NaN", "Infinity",
        "−5", "1.500", "1,234", "5,555", "5 0"
    })
    void rejectsBlankOrMalformedFixedAmounts(String input) {
        assertThatThrownBy(() -> SalePriceAdjustment.parseFixedAmount(input))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "+0", "-0", "0.0", "0,0", "0.00", "-0.00", "+0,00", "000"})
    void rejectsZeroFixedAmounts(String input) {
        assertThatThrownBy(() -> SalePriceAdjustment.parseFixedAmount(input))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("distinto de cero");
    }

    @Test
    void previewsAddingToEveryPricedProductWithCompleteDetails() {
        Category category = new Category(7, "Pruebas");
        Product first = new Product("0001", "Lámpara", 10, 25.50, 2, category);
        first.setCreationMovementId(101);
        Product second = new Product("0002", "Tubo", 20, 100, 0, null);
        second.setCreationMovementId(202);

        var preview = SalePriceAdjustment.previewFixed(List.of(first, second), new BigDecimal("5.25"));

        assertThat(preview.changes()).hasSize(2);
        assertThat(preview.unpriced()).isEmpty();
        assertThat(preview.unchanged()).isZero();
        var firstRow = preview.products().get(0);
        assertThat(firstRow.code()).isEqualTo("0001");
        assertThat(firstRow.name()).isEqualTo("Lámpara");
        assertThat(firstRow.categoryId()).isEqualTo(7);
        assertThat(firstRow.creationMovementId()).isEqualTo(101);
        assertThat(firstRow.previousPrice()).isEqualTo(25.50);
        assertThat(firstRow.newPrice()).isEqualTo(30.75);
        assertThat(firstRow.changed()).isTrue();
        var secondRow = preview.products().get(1);
        assertThat(secondRow.code()).isEqualTo("0002");
        assertThat(secondRow.categoryId()).isNull();
        assertThat(secondRow.newPrice()).isEqualTo(105.25);
        assertThat(first.getSalePrice()).isEqualTo(25.50);
        assertThat(second.getSalePrice()).isEqualTo(100);
    }

    @Test
    void previewsSubtractingFromEveryPricedProduct() {
        Product first = product("0001", 100);
        Product second = product("0002", 25.50);

        var preview = SalePriceAdjustment.previewFixed(List.of(first, second), new BigDecimal("-20.25"));

        assertThat(preview.changes()).extracting(SalePriceAdjustment.ReviewedPrice::newPrice)
            .containsExactly(79.75, 5.25);
        assertThat(preview.products()).extracting(SalePriceAdjustment.ReviewedPrice::code)
            .containsExactly("0001", "0002");
        assertThat(preview.products()).allMatch(SalePriceAdjustment.ReviewedPrice::changed);
        assertThat(first.getSalePrice()).isEqualTo(100);
        assertThat(second.getSalePrice()).isEqualTo(25.50);
    }

    @Test
    void skipsUnpricedProductsForBothPositiveAndNegativeAmounts() {
        Product unpriced = product("0003", 0);
        Product priced = product("0004", 10);

        for (String amount : List.of("5", "-5")) {
            var preview = SalePriceAdjustment.previewFixed(List.of(unpriced, priced), new BigDecimal(amount));

            assertThat(preview.changes()).singleElement()
                .satisfies(change -> assertThat(change.code()).isEqualTo("0004"));
            assertThat(preview.unpriced()).singleElement().satisfies(row -> {
                assertThat(row.code()).isEqualTo("0003");
                assertThat(row.previousPrice()).isZero();
                assertThat(row.newPrice()).isZero();
                assertThat(row.changed()).isFalse();
            });
            assertThat(preview.unchanged()).isZero();
            assertThat(unpriced.getSalePrice()).isZero();
        }
    }

    @Test
    void returnsAnEmptyPreviewWhenThereAreNoProducts() {
        var preview = SalePriceAdjustment.previewFixed(List.of(), new BigDecimal("-5"));

        assertThat(preview.products()).isEmpty();
        assertThat(preview.changes()).isEmpty();
        assertThat(preview.unpriced()).isEmpty();
        assertThat(preview.unchanged()).isZero();
    }

    @Test
    void returnsOnlyUnpricedProductsWhenNoProductHasAPrice() {
        var preview = SalePriceAdjustment.previewFixed(
            List.of(product("0001", 0), product("0002", 0)), new BigDecimal("-5"));

        assertThat(preview.changes()).isEmpty();
        assertThat(preview.unpriced()).extracting(SalePriceAdjustment.ReviewedPrice::code)
            .containsExactly("0001", "0002");
        assertThat(preview.unchanged()).isZero();
    }

    @Test
    void previewProductsCannotBeModified() {
        var preview = SalePriceAdjustment.previewFixed(List.of(product("0001", 10)), BigDecimal.ONE);

        assertThatThrownBy(() -> preview.products().add(preview.products().get(0)))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsNullZeroOrTooPreciseAmount() {
        List<Product> products = List.of(product("0001", 10));

        assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(products, null))
            .isInstanceOf(IllegalArgumentException.class);
        for (BigDecimal invalid : Arrays.asList(
                BigDecimal.ZERO, new BigDecimal("0.00"), new BigDecimal("0.001"),
                new BigDecimal("1.234"), new BigDecimal("-1.234"))) {
            assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(products, invalid))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void rejectsSubtractionThatLeavesZeroOrNegativeSalePrice() {
        Product hundred = product("0001", 100);
        Product penny = product("0002", 0.01);

        for (String amount : List.of("-100", "-100.01", "-1000")) {
            assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(hundred), new BigDecimal(amount)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sin precio de venta")
                .hasMessageContaining("0001");
        }
        assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(penny), new BigDecimal("-0.01")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("sin precio de venta");
        assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(penny), new BigDecimal("-0.02")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("sin precio de venta");
    }

    @Test
    void allowsSubtractionDownToTheSmallestPositivePrice() {
        var fromTwoCents = SalePriceAdjustment.previewFixed(
            List.of(product("0001", 0.02)), new BigDecimal("-0.01"));
        var fromFive = SalePriceAdjustment.previewFixed(
            List.of(product("0002", 5)), new BigDecimal("-4.99"));

        assertThat(fromTwoCents.changes()).singleElement()
            .satisfies(change -> assertThat(change.newPrice()).isEqualTo(0.01));
        assertThat(fromFive.changes()).singleElement()
            .satisfies(change -> assertThat(change.newPrice()).isEqualTo(0.01));
    }

    @Test
    void roundsFixedResultsHalfUpToCents() {
        var roundedDown = SalePriceAdjustment.previewFixed(
            List.of(product("0001", 10.234)), new BigDecimal("-0.01"));
        var roundedUp = SalePriceAdjustment.previewFixed(
            List.of(product("0002", 10.235)), new BigDecimal("-0.01"));
        var halfUp = SalePriceAdjustment.previewFixed(
            List.of(product("0003", 10.225)), new BigDecimal("0.01"));

        assertThat(roundedDown.changes().getFirst().newPrice()).isEqualTo(10.22);
        assertThat(roundedUp.changes().getFirst().newPrice()).isEqualTo(10.23);
        assertThat(halfUp.changes().getFirst().newPrice()).isEqualTo(10.24);
    }

    @Test
    void rejectsProductsWithNonFiniteOrNegativeCurrentPrices() {
        Product notANumber = new Product("0099", "Inválido", 0, Double.NaN, 0, null);
        Product infinite = new Product("0098", "Infinito", 0, Double.POSITIVE_INFINITY, 0, null);
        Product negative = new Product() {
            @Override
            public String getId() {
                return "0097";
            }

            @Override
            public String getName() {
                return "Negativo";
            }

            @Override
            public double getSalePrice() {
                return -1;
            }
        };

        for (Product invalid : List.of(notANumber, infinite, negative)) {
            assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(invalid), BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Revisá el precio actual");
        }
    }

    @Test
    void rejectsResultsOutsideTheStorableRange() {
        Product huge = new Product("9999", "Enorme", 0, Double.MAX_VALUE, 0, null);

        assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(product("0001", 10)), new BigDecimal("1E400")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("fuera de rango");
        assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(huge), BigDecimal.ONE))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("fuera de rango");
        assertThatThrownBy(() -> SalePriceAdjustment.previewFixed(List.of(huge), new BigDecimal("-1")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("fuera de rango");
    }

    private static Product product(String code, double price) {
        return new Product(code, "Producto " + code, 10, price, 3, new Category(7, "Pruebas"));
    }
}
