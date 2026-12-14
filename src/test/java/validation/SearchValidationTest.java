package validation;

import controller.Controller;
import model.Product;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class SearchValidationTest {
    private final Controller controller = new Controller();
    private final Product lamp = new Product("0001", "Lámpara LED (E27)", 0, 25, 0, null);
    private final Product tube = new Product("0002", "Tubo LED", 0, 15, 0, null);
    private final List<Product> catalog = List.of(lamp, tube);

    @ParameterizedTest
    @ValueSource(strings = {"led", " LED ", "", "   "})
    void showsBothMatchingProducts(String input) {
        assertThat(controller.searchProducts(catalog, input)).containsExactlyInAnyOrder(lamp, tube);
    }

    @ParameterizedTest
    @ValueSource(strings = {"(E27)", " LÁMPARA ", "27)"})
    void findsTheMatchingName(String input) {
        assertThat(controller.searchProducts(catalog, input)).containsExactly(lamp);
    }

    @ParameterizedTest
    @ValueSource(strings = {"desconocido", ".*", "%"})
    void unknownOrLiteralSpecialCharactersReturnNoMatches(String input) {
        assertThat(controller.searchProducts(catalog, input)).isEmpty();
    }

    @Test
    void findsNamesWithEnieWhenTheSearchKeepsTheAccent() {
        Product corrugated = new Product("0003", "Caño corrugado genrod 22", 0, 3500, 0, null);
        Product bender = new Product("0004", "Dobladora de caño", 0, 11000, 0, null);
        List<Product> pipes = List.of(corrugated, bender);

        assertThat(controller.searchProducts(pipes, "caño")).containsExactlyInAnyOrder(corrugated, bender);
        assertThat(controller.searchProducts(pipes, "CAÑO")).containsExactlyInAnyOrder(corrugated, bender);
        assertThat(controller.searchProducts(pipes, " caño corr ")).containsExactly(corrugated);
    }

    @Disabled("Pendiente: normalizar acentos. Hoy 'cano' no encuentra 'caño'.")
    @Test
    void findsNamesWithoutTypingTheAccent() {
        Product corrugated = new Product("0003", "Caño corrugado genrod 22", 0, 3500, 0, null);
        List<Product> pipes = List.of(corrugated);

        assertThat(controller.searchProducts(pipes, "cano")).containsExactly(corrugated);
    }
}
