package model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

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
        List<ReviewedPrice> reviewed = new ArrayList<>();
        for (Product product : products) {
            double previous = product.getSalePrice();
            double next = previous == 0 ? 0 : adjustedPrice(product, factor);
            Integer categoryId = product.getCategory() == null ? null : product.getCategory().getId();
            reviewed.add(new ReviewedPrice(product.getId(), product.getName(), categoryId,
                product.getCreationMovementId(), previous, next));
        }
        return new Preview(reviewed);
    }

    private static BigDecimal parseAdjustmentFactor(String percentage) {
        String value = percentage.strip().replace(',', '.');
        if (!value.matches("[+-]?[0-9]+([.][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Ingresá un porcentaje con hasta dos decimales.");
        }
        BigDecimal factor = BigDecimal.ONE.add(new BigDecimal(value).movePointLeft(2));
        if (factor.signum() <= 0) {
            throw new IllegalArgumentException("La baja debe ser menor al 100 %.");
        }
        return factor;
    }

    private static double adjustedPrice(Product product, BigDecimal factor) {
        double previous = product.getSalePrice();
        if (!Double.isFinite(previous) || previous < 0) {
            throw new IllegalArgumentException("Revisá el precio actual del producto " + product.getId() + ".");
        }
        if (factor.compareTo(BigDecimal.ONE) == 0) {
            return previous;
        }
        BigDecimal rounded = BigDecimal.valueOf(previous).multiply(factor).setScale(2, RoundingMode.HALF_UP);
        double next = rounded.doubleValue();
        if (!Double.isFinite(next) || rounded.compareTo(BigDecimal.valueOf(next)) != 0) {
            throw new IllegalArgumentException("El precio resultante de " + product.getId() + " está fuera de rango.");
        }
        if (next == 0) {
            throw new IllegalArgumentException("El ajuste dejaría a " + product.getId() + " sin precio de venta.");
        }
        return next;
    }
}
