package bstu.ru.smart_ring.catalog;

import java.math.BigDecimal;

public record CatalogItem(
        long id,
        String model,
        String color,
        String size,
        long availableQuantity,
        BigDecimal price
) {}
