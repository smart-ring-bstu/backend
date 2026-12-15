package bstu.ru.smart_ring.shop;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Order(
        long id,
        String status,
        Instant createdAt,
        BigDecimal total,
        Contact contact,
        DeliveryAddress deliveryAddress,
        List<Item> items) {

    public record Contact(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 40) String phone,
            @NotBlank @Email @Size(max = 254) String email) {}

    public record DeliveryAddress(
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 200) String street,
            @NotBlank @Size(max = 40) String building,
            @Size(max = 20) String entrance,
            @Size(max = 40) String apartment,
            @Size(max = 40) String office) {}

    public record Item(
            long ringId,
            long variantId,
            String model,
            String color,
            String size,
            BigDecimal unitPrice) {}
}
