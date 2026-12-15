package bstu.ru.smart_ring.shop;

import java.math.BigDecimal;
import java.util.List;

public record Cart(List<Item> items, BigDecimal total) {

    public record Item(
            long variantId,
            String model,
            String color,
            String size,
            int quantity,
            long availableQuantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal) {}
}
