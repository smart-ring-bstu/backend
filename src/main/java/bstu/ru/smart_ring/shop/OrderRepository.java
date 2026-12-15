package bstu.ru.smart_ring.shop;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class OrderRepository {

    private static final String SELECT_ORDERS = """
            SELECT o.id, o.status, o.created_at, o.total,
                   o.contact_name, o.contact_phone, o.contact_email,
                   o.delivery_city, o.delivery_street, o.delivery_building,
                   o.delivery_entrance, o.delivery_apartment, o.delivery_office,
                   oi.ring_id, oi.unit_price, v.id AS variant_id, v.model, v.color, v.ring_size
            FROM orders o
            JOIN order_items oi ON oi.order_id = o.id
            JOIN rings r ON r.id = oi.ring_id
            JOIN ring_variants v ON v.id = r.variant_id
            WHERE o.buyer_id = :buyerId
            """;

    private final JdbcClient jdbc;

    OrderRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    long insert(long buyerId, Order.Contact contact, Order.DeliveryAddress address, BigDecimal total) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO orders (buyer_id, contact_name, contact_phone, contact_email,
                                    delivery_city, delivery_street, delivery_building, delivery_entrance,
                                    delivery_apartment, delivery_office, total)
                VALUES (:buyerId, :name, :phone, :email, :city, :street, :building,
                        :entrance, :apartment, :office, :total)
                """)
                .param("buyerId", buyerId)
                .param("name", contact.name())
                .param("phone", contact.phone())
                .param("email", contact.email())
                .param("city", address.city())
                .param("street", address.street())
                .param("building", address.building())
                .param("entrance", address.entrance(), Types.VARCHAR)
                .param("apartment", address.apartment(), Types.VARCHAR)
                .param("office", address.office(), Types.VARCHAR)
                .param("total", total)
                .update(key, "id");
        return key.getKey().longValue();
    }

    void insertItem(long orderId, long ringId, BigDecimal unitPrice) {
        jdbc.sql("""
                INSERT INTO order_items (order_id, ring_id, unit_price) VALUES (:orderId, :ringId, :unitPrice)
                """)
                .param("orderId", orderId)
                .param("ringId", ringId)
                .param("unitPrice", unitPrice)
                .update();
    }

    Order find(long buyerId, long orderId) {
        return jdbc.sql(SELECT_ORDERS + "AND o.id = :orderId ORDER BY oi.ring_id")
                .param("buyerId", buyerId)
                .param("orderId", orderId)
                .query(OrderRepository::readOrders)
                .getFirst();
    }

    List<Order> findForBuyer(long buyerId) {
        return jdbc.sql(SELECT_ORDERS + "ORDER BY o.created_at DESC, o.id DESC, oi.ring_id")
                .param("buyerId", buyerId)
                .query(OrderRepository::readOrders);
    }

    private static List<Order> readOrders(ResultSet rows) throws SQLException {
        var orders = new LinkedHashMap<Long, Order>();
        while (rows.next()) {
            long id = rows.getLong("id");
            Order order = orders.get(id);
            if (order == null) {
                order = readOrder(rows, id);
                orders.put(id, order);
            }
            order.items().add(new Order.Item(rows.getLong("ring_id"), rows.getLong("variant_id"),
                    rows.getString("model"), rows.getString("color"), rows.getString("ring_size"),
                    rows.getBigDecimal("unit_price")));
        }
        return List.copyOf(orders.values());
    }

    private static Order readOrder(ResultSet row, long id) throws SQLException {
        var contact = new Order.Contact(row.getString("contact_name"), row.getString("contact_phone"),
                row.getString("contact_email"));
        var address = new Order.DeliveryAddress(row.getString("delivery_city"), row.getString("delivery_street"),
                row.getString("delivery_building"), row.getString("delivery_entrance"),
                row.getString("delivery_apartment"), row.getString("delivery_office"));
        var createdAt = row.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC);
        return new Order(id, row.getString("status"), createdAt, row.getBigDecimal("total"), contact,
                address, new ArrayList<>());
    }
}
