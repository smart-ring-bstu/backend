package bstu.ru.smart_ring.shop;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record Order(
        long id,
        String status,
        Instant createdAt,
        BigDecimal total,
        Contact contact,
        DeliveryAddress deliveryAddress,
        List<Item> items) {

    public record Contact(String name, String phone, String email) {}

    public record DeliveryAddress(
            String city,
            String street,
            String building,
            String entrance,
            String apartment,
            String office) {}

    public record Item(
            long ringId,
            long variantId,
            String model,
            String color,
            String size,
            BigDecimal unitPrice) {}
}
