package view.input;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PriceInput {
    public static final String HINT = "Sin separador de miles, con hasta dos decimales. Ejemplo: 1250,50.";

    private PriceInput() {}

    public static String suggestedSalePrice(double cost) {
        BigDecimal suggested = BigDecimal.valueOf(cost).multiply(new BigDecimal("1.5"));
        return suggested.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static double parse(String text) {
        String normalized = text.trim().replace(',', '.');
        if (!normalized.matches("[0-9]+([.][0-9]{1,2})?")) {
            throw new NumberFormatException("Ingresá un importe con hasta dos decimales");
        }
        BigDecimal decimal = new BigDecimal(normalized);
        double price = decimal.doubleValue();
        if (!Double.isFinite(price) || decimal.compareTo(BigDecimal.valueOf(price)) != 0) {
            throw new NumberFormatException("Precio fuera de rango");
        }
        return price;
    }
}
