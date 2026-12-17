package bstu.ru.smart_ring.shop;

import bstu.ru.smart_ring.validation.InputRules;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CheckoutRequest(
        @NotNull @Valid Contact contact,
        @NotNull @Valid DeliveryAddress deliveryAddress) {

    public record Contact(
            @NotBlank(message = "Введите ФИО")
            @Size(max = InputRules.NAME_LENGTH, message = "ФИО — не длиннее {max} символов") String name,
            @NotBlank(message = "Введите номер телефона")
            @Pattern(regexp = InputRules.PHONE, message = "Некорректный номер телефона")
            @Size(max = InputRules.PHONE_LENGTH, message = "Номер телефона — не длиннее {max} символов")
            String phone,
            @NotBlank(message = "Введите email")
            @Pattern(regexp = InputRules.EMAIL, message = "Некорректный email")
            @Size(max = InputRules.EMAIL_LENGTH, message = "Email — не длиннее {max} символов") String email) {
        public Contact {
            name = InputRules.trim(name);
            phone = InputRules.trim(phone);
            email = InputRules.trim(email);
        }

        Order.Contact toOrderContact() {
            return new Order.Contact(name, phone, email);
        }
    }

    public record DeliveryAddress(
            @NotBlank(message = "Введите город")
            @Size(max = 100, message = "Город — не длиннее {max} символов") String city,
            @NotBlank(message = "Введите улицу")
            @Size(max = 200, message = "Улица — не длиннее {max} символов") String street,
            @NotBlank(message = "Введите номер дома")
            @Size(max = 40, message = "Номер дома — не длиннее {max} символов") String building,
            @Size(max = 20, message = "Подъезд — не длиннее {max} символов") String entrance,
            @Size(max = 40, message = "Квартира — не длиннее {max} символов") String apartment,
            @Size(max = 40, message = "Офис — не длиннее {max} символов") String office) {
        public DeliveryAddress {
            city = InputRules.trim(city);
            street = InputRules.trim(street);
            building = InputRules.trim(building);
            entrance = InputRules.trim(entrance);
            apartment = InputRules.trim(apartment);
            office = InputRules.trim(office);
        }

        Order.DeliveryAddress toOrderAddress() {
            return new Order.DeliveryAddress(city, street, building, entrance, apartment, office);
        }
    }
}
