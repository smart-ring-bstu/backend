package bstu.ru.smart_ring.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogRepository {

    private final JdbcClient jdbc;

    public CatalogRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CatalogItem> findAll() {
        return jdbc.sql("""
                SELECT v.id, v.model, v.color, v.ring_size, v.price,
                       COUNT(r.id) AS available_quantity
                FROM ring_variants v
                LEFT JOIN rings r
                    ON r.variant_id = v.id AND r.status = 'IN_STOCK'
                GROUP BY v.id, v.model, v.color, v.ring_size, v.price
                ORDER BY v.id
                """)
                .query((row, index) -> new CatalogItem(
                        row.getLong("id"),
                        row.getString("model"),
                        row.getString("color"),
                        row.getString("ring_size"),
                        row.getLong("available_quantity"),
                        row.getBigDecimal("price")))
                .list();
    }

    public Optional<Long> findAvailableQuantity(long variantId) {
        return jdbc.sql("""
                SELECT COUNT(r.id) AS available_quantity
                FROM ring_variants v
                LEFT JOIN rings r ON r.variant_id = v.id AND r.status = 'IN_STOCK'
                WHERE v.id = :variantId
                GROUP BY v.id
                """)
                .param("variantId", variantId)
                .query(Long.class)
                .optional();
    }

    public List<Long> lockAvailableRings(long variantId, int quantity) {
        return jdbc.sql("""
                SELECT id
                FROM rings
                WHERE variant_id = :variantId AND status = 'IN_STOCK'
                ORDER BY id
                LIMIT :quantity
                FOR UPDATE
                """)
                .param("variantId", variantId)
                .param("quantity", quantity)
                .query(Long.class)
                .list();
    }

    public void markSold(long ringId) {
        jdbc.sql("""
                UPDATE rings SET status = 'SOLD' WHERE id = :ringId
                """)
                .param("ringId", ringId)
                .update();
    }
}
