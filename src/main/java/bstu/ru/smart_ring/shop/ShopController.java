package bstu.ru.smart_ring.shop;

import java.util.List;

import bstu.ru.smart_ring.auth.WebUsers;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class ShopController {

    private final ShopService shop;
    private final WebUsers users;

    public ShopController(ShopService shop, WebUsers users) {
        this.shop = shop;
        this.users = users;
    }

    @GetMapping("/cart")
    public Cart getCart(Authentication currentUser) {
        return shop.getCart(users.requireId(currentUser.getName()));
    }

    @PutMapping("/cart/items/{variantId}")
    public Cart setQuantity(Authentication currentUser, @PathVariable @Positive long variantId,
                            @Valid @RequestBody QuantityRequest data) {
        return shop.setQuantity(users.requireId(currentUser.getName()), variantId, data.quantity());
    }

    @DeleteMapping("/cart/items/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(Authentication currentUser, @PathVariable @Positive long variantId) {
        shop.removeItem(users.requireId(currentUser.getName()), variantId);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public Order checkout(Authentication currentUser, @Valid @RequestBody CheckoutRequest data) {
        return shop.checkout(users.requireId(currentUser.getName()), data.contact(), data.deliveryAddress());
    }

    @GetMapping("/orders/me")
    public List<Order> getOrders(Authentication currentUser) {
        return shop.getOrders(users.requireId(currentUser.getName()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleProblem(ResponseStatusException exception) {
        return exception.getBody();
    }

    public record QuantityRequest(@Positive int quantity) {}

    public record CheckoutRequest(
            @NotNull @Valid Order.Contact contact,
            @NotNull @Valid Order.DeliveryAddress deliveryAddress) {}
}
