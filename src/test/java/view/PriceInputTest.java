package view;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PriceInputTest {
    @Test
    void acceptsZeroAndEitherDecimalSeparator() {
        assertEquals(0.0, PriceInput.parse("0"));
        assertEquals(1250.50, PriceInput.parse(" 1250,50 "));
        assertEquals(1250.50, PriceInput.parse("1250.50"));
    }

    @Test
    void suggestedSalePriceRoundsHalfACentUpAndCanBeEntered() {
        String suggestion = PriceInput.suggestedSalePrice(10.01);
        assertEquals("15.02", suggestion);
        assertEquals(15.02, PriceInput.parse(suggestion));
    }

    @Test
    void rejectsInvalidOrUnrepresentablePrices() {
        for (String text : new String[]{"", "NaN", "Infinity", "-1", "1e309", "1e-400", "1.250,50", "1.500", "1,500", "0.001", "1e3", "9007199254740992.01"}) {
            assertThrows(NumberFormatException.class, () -> PriceInput.parse(text), text);
        }
    }
}
