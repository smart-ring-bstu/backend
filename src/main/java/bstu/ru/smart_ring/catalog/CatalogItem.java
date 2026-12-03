package bstu.ru.smart_ring.catalog;

public record CatalogItem(
        long id,
        String model,
        String color,
        String size,
        long availableQuantity
) {}
