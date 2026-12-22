package validation;

import controller.Controller;
import model.Product;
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
        assertThat(controller.searchProductsByNameOrCode(pipes, "caño")).containsExactlyInAnyOrder(corrugated, bender);
    }

    @Test
    void findsBarcodePrefixesAndGivesPriorityToTheCompleteCode() {
        Product battery = new Product("7791772010467", "Batería alcalina", 0, 25, 0, null);
        Product bulb = new Product("7791772036795", "Lámpara", 0, 15, 0, null);
        Product longerCode = new Product("77917720104670", "Pila", 0, 10, 0, null);
        List<Product> items = List.of(longerCode, bulb, battery, lamp);

        assertThat(controller.searchProductsByNameOrCode(items, "7791")).containsExactly(longerCode, bulb, battery);
        assertThat(controller.searchProductsByNameOrCode(items, " 7791772010467 ")).containsExactly(battery);
        assertThat(controller.searchProductsByNameOrCode(items, "000")).containsExactly(lamp);
        assertThat(controller.searchProductsByNameOrCode(items, "ALCALINA")).containsExactly(battery);
        assertThat(controller.searchProductsByNameOrCode(items, "1772")).isEmpty();
        assertThat(controller.searchProducts(items, "7791")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"cano", "CANO", "Cano", " cano "})
    void doesNotConfuseEnieWithEn(String input) {
        Product corrugated = new Product("0003", "Caño corrugado genrod 22", 0, 3500, 0, null);
        List<Product> pipes = List.of(corrugated);

        assertThat(controller.searchProducts(pipes, input)).isEmpty();
        assertThat(controller.searchProductsByNameOrCode(pipes, input)).isEmpty();
        assertThat(controller.searchProducts(pipes, "caño")).containsExactly(corrugated);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cana", "CANA", "Cana", " cana "})
    void searchingWithEnDoesNotFindEnieNames(String input) {
        Product sugarCane = new Product("0005", "Cana de azúcar", 0, 100, 0, null);
        Product fishingRod = new Product("0006", "Caña de pescar", 0, 200, 0, null);
        List<Product> items = List.of(sugarCane, fishingRod);

        assertThat(controller.searchProducts(items, input)).containsExactly(sugarCane);
        assertThat(controller.searchProductsByNameOrCode(items, input)).containsExactly(sugarCane);
    }

    @ParameterizedTest
    @ValueSource(strings = {"caña", "CAÑA", "CaÑa", " caña "})
    void searchingWithEnieFindsOnlyEnieNamesRegardlessOfCase(String input) {
        Product sugarCane = new Product("0005", "Cana de azúcar", 0, 100, 0, null);
        Product fishingRod = new Product("0006", "Caña de pescar", 0, 200, 0, null);
        List<Product> items = List.of(sugarCane, fishingRod);

        assertThat(controller.searchProducts(items, input)).containsExactly(fishingRod);
        assertThat(controller.searchProductsByNameOrCode(items, input)).containsExactly(fishingRod);
    }
}
