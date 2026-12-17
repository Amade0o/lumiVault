package view.input;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class PriceInputTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"0|0", "0,01|0.01", "1250,50|1250.50", "1250.50|1250.50", "95000|95000"})
    void acceptsPricesAtTheCounter(String input, double expected) {
        assertEquals(expected, PriceInput.parse(input));
    }

    @ParameterizedTest
    @CsvSource({"0,0.00", "10.01,15.02", "10.02,15.03", "0.01,0.02"})
    void suggestedPriceCanBeAcceptedAsShown(double cost, String expected) {
        String suggestion = PriceInput.suggestedSalePrice(cost);
        assertEquals(expected, suggestion);
        assertEquals(Double.parseDouble(expected), PriceInput.parse(suggestion));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "NaN", "Infinity", "-1", "1e309", "1e-400", "1.250,50",
        "1.500", "1,500", "0.001", "1e3", "9007199254740992.01"})
    void rejectsInvalidOrAmbiguousPrices(String input) {
        assertThrows(NumberFormatException.class, () -> PriceInput.parse(input));
    }
}
