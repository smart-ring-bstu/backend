package bstu.ru.smart_ring.shop;

import java.math.BigDecimal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class CartRepository {

    private final JdbcClient jdbc;

    CartRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void lockBuyer(long buyerId) {
        jdbc.sql("SELECT id FROM users WHERE id = :buyerId FOR UPDATE")
                .param("buyerId", buyerId)
                .query(Long.class)
                .single();
    }

    Cart findForBuyer(long buyerId) {
        var items = jdbc.sql("""
                SELECT v.id, v.model, v.color, v.ring_size, v.price, c.quantity,
                       (SELECT COUNT(*) FROM rings r
                        WHERE r.variant_id = c.variant_id AND r.status = 'IN_STOCK') AS available_quantity
                FROM cart_items c
                JOIN ring_variants v ON v.id = c.variant_id
                WHERE c.buyer_id = :buyerId
                ORDER BY c.variant_id
                """)
                .param("buyerId", buyerId)
                .query((row, index) -> {
                    int quantity = row.getInt("quantity");
                    BigDecimal price = row.getBigDecimal("price");
                    return new Cart.Item(row.getLong("id"), row.getString("model"),
                            row.getString("color"), row.getString("ring_size"), quantity,
                            row.getLong("available_quantity"), price, price.multiply(BigDecimal.valueOf(quantity)));
                })
                .list();

        BigDecimal total = items.stream().map(Cart.Item::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Cart(items, total);
    }

    void setQuantity(long buyerId, long variantId, int quantity) {
        jdbc.sql("""
                INSERT INTO cart_items (buyer_id, variant_id, quantity)
                VALUES (:buyerId, :variantId, :quantity) AS requested
                ON DUPLICATE KEY UPDATE quantity = requested.quantity
                """)
                .param("buyerId", buyerId)
                .param("variantId", variantId)
                .param("quantity", quantity)
                .update();
    }

    void removeItem(long buyerId, long variantId) {
        jdbc.sql("DELETE FROM cart_items WHERE buyer_id = :buyerId AND variant_id = :variantId")
                .param("buyerId", buyerId)
                .param("variantId", variantId)
                .update();
    }

    void clear(long buyerId) {
        jdbc.sql("DELETE FROM cart_items WHERE buyer_id = :buyerId")
                .param("buyerId", buyerId)
                .update();
    }
}
