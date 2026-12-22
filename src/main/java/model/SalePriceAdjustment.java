package model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/** Calcula la vista previa sin modificar los productos ni la base. */
public final class SalePriceAdjustment {
    private SalePriceAdjustment() {}

    public record ReviewedPrice(String code, String name, Integer categoryId, long creationMovementId,
                                double previousPrice, double newPrice) {
        public boolean changed() {
            return previousPrice != newPrice;
        }
    }

    public record Preview(List<ReviewedPrice> products) {
        public Preview {
            products = List.copyOf(products);
        }

        public List<ReviewedPrice> changes() {
            return products.stream().filter(ReviewedPrice::changed).toList();
        }

        public List<ReviewedPrice> unpriced() {
            return products.stream().filter(row -> row.previousPrice() == 0).toList();
        }

        public long unchanged() {
            return products.stream().filter(row -> row.previousPrice() != 0 && !row.changed()).count();
        }
    }

    public static Preview preview(List<Product> products, String percentage) {
        BigDecimal factor = parseAdjustmentFactor(percentage);
        return previewPrices(products, price -> price.multiply(factor));
    }

    public static Preview previewFixed(List<Product> products, BigDecimal amount) {
        if (amount == null || amount.signum() == 0 || amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Ingresá un monto distinto de cero con hasta dos decimales.");
        }
        return previewPrices(products, price -> price.add(amount));
    }

    public static BigDecimal parseFixedAmount(String amountText) {
        BigDecimal amount = parseSignedDecimal(amountText, "Ingresá un monto con hasta dos decimales.");
        if (amount.signum() == 0) {
            throw new IllegalArgumentException("Ingresá un monto distinto de cero.");
        }
        return amount;
    }

    private static Preview previewPrices(List<Product> products, UnaryOperator<BigDecimal> adjust) {
        List<ReviewedPrice> reviewed = new ArrayList<>();
        for (Product product : products) {
            double previous = product.getSalePrice();
            double next = previous == 0 ? 0 : adjustedPrice(product, adjust);
            Integer categoryId = product.getCategory() == null ? null : product.getCategory().getId();
            reviewed.add(new ReviewedPrice(product.getId(), product.getName(), categoryId,
                product.getCreationMovementId(), previous, next));
        }
        return new Preview(reviewed);
    }

    private static BigDecimal parseAdjustmentFactor(String percentage) {
        BigDecimal percent = parseSignedDecimal(percentage, "Ingresá un porcentaje con hasta dos decimales.");
        BigDecimal factor = BigDecimal.ONE.add(percent.movePointLeft(2));
        if (factor.signum() <= 0) {
            throw new IllegalArgumentException("La baja debe ser menor al 100 %.");
        }
        return factor;
    }

    private static BigDecimal parseSignedDecimal(String text, String invalidMessage) {
        String value = text.strip().replace(',', '.');
        if (!value.matches("[+-]?[0-9]+([.][0-9]{1,2})?")) {
            throw new IllegalArgumentException(invalidMessage);
        }
        return new BigDecimal(value);
    }

    private static double adjustedPrice(Product product, UnaryOperator<BigDecimal> adjust) {
        double previous = product.getSalePrice();
        if (!Double.isFinite(previous) || previous < 0) {
            throw new IllegalArgumentException("Revisá el precio actual del producto " + product.getId() + ".");
        }
        BigDecimal current = BigDecimal.valueOf(previous);
        BigDecimal adjusted = adjust.apply(current);
        if (adjusted.compareTo(current) == 0) {
            return previous;
        }
        BigDecimal rounded = adjusted.setScale(2, RoundingMode.HALF_UP);
        double next = rounded.doubleValue();
        if (!Double.isFinite(next) || rounded.compareTo(BigDecimal.valueOf(next)) != 0) {
            throw new IllegalArgumentException("El precio resultante de " + product.getId() + " está fuera de rango.");
        }
        if (next <= 0) {
            throw new IllegalArgumentException("El ajuste dejaría a " + product.getId() + " sin precio de venta.");
        }
        return next;
    }
}
