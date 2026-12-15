package bstu.ru.smart_ring.shop;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;

import bstu.ru.smart_ring.catalog.CatalogRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ShopService {

    private final CartRepository carts;
    private final OrderRepository orders;
    private final CatalogRepository catalog;

    ShopService(CartRepository carts, OrderRepository orders, CatalogRepository catalog) {
        this.carts = carts;
        this.orders = orders;
        this.catalog = catalog;
    }

    public Cart getCart(long buyerId) {
        return carts.findForBuyer(buyerId);
    }

    @Transactional
    public Cart setQuantity(long buyerId, long variantId, int quantity) {
        carts.lockBuyer(buyerId);
        long available = catalog.findAvailableQuantity(variantId)
                .orElseThrow(() -> problem(HttpStatus.NOT_FOUND, "VARIANT_NOT_FOUND", "Вариант кольца не найден."));
        checkStock(variantId, quantity, available);
        carts.setQuantity(buyerId, variantId, quantity);
        return carts.findForBuyer(buyerId);
    }

    @Transactional
    public void removeItem(long buyerId, long variantId) {
        carts.lockBuyer(buyerId);
        carts.removeItem(buyerId, variantId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Order checkout(long buyerId, Order.Contact contact, Order.DeliveryAddress address) {
        carts.lockBuyer(buyerId);
        Cart cart = carts.findForBuyer(buyerId);
        if (cart.items().isEmpty()) {
            throw problem(HttpStatus.CONFLICT, "CART_EMPTY", "Корзина пуста.");
        }

        var allocatedRings = new LinkedHashMap<Long, BigDecimal>();
        // All checkouts acquire stock locks in variant and ring ID order.
        for (Cart.Item item : cart.items()) {
            var ringIds = catalog.lockAvailableRings(item.variantId(), item.quantity());
            checkStock(item.variantId(), item.quantity(), ringIds.size());
            for (long ringId : ringIds) {
                allocatedRings.put(ringId, item.unitPrice());
            }
        }

        long orderId = orders.insert(buyerId, contact, address, cart.total());
        allocatedRings.forEach((ringId, unitPrice) -> {
            orders.insertItem(orderId, ringId, unitPrice);
            catalog.markSold(ringId);
        });
        carts.clear(buyerId);
        return orders.find(buyerId, orderId);
    }

    public List<Order> getOrders(long buyerId) {
        return orders.findForBuyer(buyerId);
    }

    private static void checkStock(long variantId, int requested, long available) {
        if (requested > available) {
            var error = problem(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    "Недостаточно колец выбранного варианта на складе.");
            error.getBody().setProperty("variantId", variantId);
            error.getBody().setProperty("requestedQuantity", requested);
            error.getBody().setProperty("availableQuantity", available);
            throw error;
        }
    }

    private static ResponseStatusException problem(HttpStatus status, String code, String message) {
        var error = new ResponseStatusException(status, message);
        error.getBody().setDetail(message);
        error.getBody().setProperty("code", code);
        return error;
    }
}
