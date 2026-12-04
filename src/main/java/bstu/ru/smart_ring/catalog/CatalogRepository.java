package bstu.ru.smart_ring.catalog;

import java.util.List;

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
                SELECT v.id, v.model, v.color, v.ring_size,
                       COUNT(r.id) AS available_quantity
                FROM ring_variants v
                LEFT JOIN rings r
                    ON r.variant_id = v.id AND r.status = 'IN_STOCK'
                GROUP BY v.id, v.model, v.color, v.ring_size
                ORDER BY v.id
                """)
                .query((row, index) -> new CatalogItem(
                        row.getLong("id"),
                        row.getString("model"),
                        row.getString("color"),
                        row.getString("ring_size"),
                        row.getLong("available_quantity")))
                .list();
    }
}