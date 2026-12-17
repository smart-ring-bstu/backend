package bstu.ru.smart_ring;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebRegressionTests {
    private static final String AUTH = "/api/auth";
    private static final String SHOP = "/api/v1";
    private static final String PASSWORD = "  Regression test 123  ";
    private static final Instant START = Instant.parse("2026-12-17T10:00:00Z");

    @LocalServerPort
    private int port;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private AtomicReference<Instant> currentTime;

    @BeforeEach
    void setClock() {
        currentTime.set(START);
    }

    @Test
    void registrationAndLoginValidateFieldsBeforeCreatingAUser() throws Exception {
        var client = new Client();
        String email = uniqueEmail();
        String tooLongEmail = "a".repeat(64) + "@" + ("b".repeat(63) + ".").repeat(2) + "c".repeat(60) + ".ru";
        assertThat(tooLongEmail).hasSize(256);
        assertInvalid(client.write("POST", AUTH + "/register",
                registration("A".repeat(101), email, PASSWORD)), "name");
        assertInvalid(client.write("POST", AUTH + "/register",
                registration("Tester", tooLongEmail, PASSWORD)), "email");
        assertInvalid(client.write("POST", AUTH + "/register",
                registration("Tester", "a@b", PASSWORD)), "email");
        assertInvalid(client.write("POST", AUTH + "/register",
                registration("Tester", email, " ".repeat(15))), "password");
        assertInvalid(client.write("POST", AUTH + "/login",
                credentials(email, "\u00a0".repeat(15))), "password");
        assertInvalid(client.write("POST", AUTH + "/login", credentials(tooLongEmail, PASSWORD)), "email");
        assertInvalid(client.write("POST", AUTH + "/login", credentials("a@b", PASSWORD)), "email");

        assertThat(client.get(AUTH + "/me").statusCode()).isEqualTo(401);
        var account = body(client.write("POST", AUTH + "/register",
                registration("  " + "A".repeat(100) + "  ", "  " + email.toUpperCase(java.util.Locale.ROOT) + "  ", PASSWORD)), 201);
        assertThat(account.path("user").path("email").asText()).isEqualTo(email);
        assertThat(account.path("user").path("name").asText()).isEqualTo("A".repeat(100));

        assertThat(client.write("POST", AUTH + "/logout", null).statusCode()).isEqualTo(204);
        assertThat(client.write("POST", AUTH + "/login", credentials(email, PASSWORD.trim())).statusCode()).isEqualTo(401);
        body(client.write("POST", AUTH + "/login", credentials(" " + email + " ", PASSWORD)), 200);
    }

    @Test
    void sessionAndCsrfAreRequiredForAuthenticatedActions() throws Exception {
        var client = new Client();
        var data = registration("Tester", uniqueEmail(), PASSWORD);
        assertThat(client.send("POST", AUTH + "/register", data, Map.of()).statusCode()).isEqualTo(403);
        JsonNode before = body(client.get(AUTH + "/csrf"), 200);
        JsonNode account = body(client.write("POST", AUTH + "/register", data), 201);
        assertThat(body(client.get(AUTH + "/me"), 200)).isEqualTo(account);
        assertThat(client.send("POST", AUTH + "/logout", null, csrfHeaders(before)).statusCode()).isEqualTo(403);
        assertThat(client.send("POST", AUTH + "/logout", null, Map.of()).statusCode()).isEqualTo(403);
        assertThat(client.write("POST", AUTH + "/logout", null).statusCode()).isEqualTo(204);
        assertThat(client.get(AUTH + "/me").statusCode()).isEqualTo(401);
        assertThat(client.get(SHOP + "/cart").statusCode()).isEqualTo(401);
    }

    @Test
    void loginLimitUsesNormalizedEmailAndExpires() throws Exception {
        var client = new Client();
        String email = uniqueEmail();
        body(client.write("POST", AUTH + "/register", registration("Tester", email, PASSWORD)), 201);
        assertThat(client.write("POST", AUTH + "/logout", null).statusCode()).isEqualTo(204);
        String unknownEmail = uniqueEmail();
        for (int attempt = 0; attempt < 5; attempt++) {
            var registered = client.write("POST", AUTH + "/login", credentials(email, "wrong password"));
            var unknown = client.write("POST", AUTH + "/login", credentials(unknownEmail, "wrong password"));
            assertThat(registered.statusCode()).isEqualTo(401).isEqualTo(unknown.statusCode());
        }

        currentTime.set(START.plusSeconds(899));
        var blocked = client.write("POST", AUTH + "/login",
                credentials(" " + email.toUpperCase(java.util.Locale.ROOT) + " ", PASSWORD),
                Map.of("X-Forwarded-For", "192.0.2.10"));
        assertThat(blocked.statusCode()).isEqualTo(429);
        assertThat(blocked.headers().firstValue("Retry-After")).contains("1");
        assertThat(client.write("POST", AUTH + "/login", credentials(unknownEmail, PASSWORD)).statusCode())
                .isEqualTo(429);
        assertThat(client.get(AUTH + "/me").statusCode()).isEqualTo(401);

        currentTime.set(START.plusSeconds(900));
        body(client.write("POST", AUTH + "/login", credentials(email, PASSWORD)), 200);
    }

    @Test
    void rejectedCheckoutKeepsCartOrdersAndStock() throws Exception {
        var buyer = new Client();
        body(buyer.write("POST", AUTH + "/register", registration("Buyer", uniqueEmail(), PASSWORD)), 201);
        long variant = stockFixture();
        String cartItemPath = SHOP + "/cart/items/" + variant;
        var overStock = body(buyer.write("PUT", cartItemPath, Map.of("quantity", 2)), 409);
        assertThat(overStock.path("code").asText()).isEqualTo("INSUFFICIENT_STOCK");
        JsonNode cart = body(buyer.write("PUT", cartItemPath, Map.of("quantity", 1)), 200);
        assertThat(availableStock(buyer, variant)).isEqualTo(1);

        var response = buyer.write("POST", SHOP + "/orders", order("abc", "a@b"));
        assertInvalid(response, "contact.phone");
        assertInvalid(response, "contact.email");
        assertThat(body(buyer.get(SHOP + "/orders/me"), 200)).isEmpty();
        assertThat(body(buyer.get(SHOP + "/cart"), 200)).isEqualTo(cart);
        assertThat(availableStock(buyer, variant)).isEqualTo(1);

        jdbc.sql("UPDATE rings SET status = 'SOLD' WHERE variant_id = :variant")
                .param("variant", variant).update();
        var changedStock = body(buyer.write("POST", SHOP + "/orders", order("8 (999) 123-45-67", "a@b.ru")), 409);
        assertThat(changedStock.path("code").asText()).isEqualTo("INSUFFICIENT_STOCK");
        assertThat(body(buyer.get(SHOP + "/cart"), 200).path("items").get(0).path("quantity").asInt()).isEqualTo(1);
        assertThat(body(buyer.get(SHOP + "/orders/me"), 200)).isEmpty();

        jdbc.sql("UPDATE rings SET status = 'IN_STOCK' WHERE variant_id = :variant")
                .param("variant", variant).update();
        var order = body(buyer.write("POST", SHOP + "/orders", order(" +44 (0)20 7946 0958 ", " buyer@example.com ")), 201);
        assertThat(order.path("contact").path("phone").asText()).isEqualTo("+44 (0)20 7946 0958");
        assertThat(order.path("contact").path("email").asText()).isEqualTo("buyer@example.com");
        assertThat(order.path("deliveryAddress").path("city").asText()).isEqualTo("Москва");
        assertThat(body(buyer.get(SHOP + "/cart"), 200).path("items")).isEmpty();
        assertThat(availableStock(buyer, variant)).isZero();
        assertThat(body(buyer.get(SHOP + "/orders/me"), 200).size()).isEqualTo(1);
    }

    @Test
    void guestsCanReadAndOnlyDevelopersCanEditBlog() throws Exception {
        var guest = new Client();
        var sizeGuide = body(guest.get(SHOP + "/blog/2"), 200);
        assertThat(sizeGuide.path("title").asText()).isEqualTo("Как подобрать размер кольца");

        var editor = developer();
        var user = new Client();
        body(user.write("POST", AUTH + "/register", registration("Reader", uniqueEmail(), PASSWORD)), 201);
        JsonNode post = body(editor.write("POST", SHOP + "/blog", article("Created")), 201);
        String articlePath = SHOP + "/blog/" + post.path("id").asLong();
        try {
            assertThat(body(guest.get(articlePath), 200).path("title").asText()).isEqualTo("Created");
            assertThat(user.write("POST", SHOP + "/blog", article("Denied")).statusCode()).isEqualTo(403);
            assertThat(user.write("PUT", articlePath, article("Denied")).statusCode()).isEqualTo(403);
            assertThat(user.write("DELETE", articlePath, null).statusCode()).isEqualTo(403);
            assertThat(body(editor.write("PUT", articlePath, article("Updated")), 200).path("title").asText())
                    .isEqualTo("Updated");
        } finally {
            assertThat(editor.write("DELETE", articlePath, null).statusCode()).isEqualTo(204);
        }
        assertThat(guest.get(articlePath).statusCode()).isEqualTo(404);
    }

    @Test
    void feedbackPersistsAndIsVisibleOnlyToDevelopers() throws Exception {
        var guest = new Client();
        var user = new Client();
        var editor = developer();
        body(user.write("POST", AUTH + "/register", registration("User", uniqueEmail(), PASSWORD)), 201);
        String path = SHOP + "/feedback";
        assertThat(guest.get(path).statusCode()).isEqualTo(401);
        assertThat(user.get(path).statusCode()).isEqualTo(403);
        assertInvalid(guest.write("POST", path, Map.of("name", " ", "email", "a@b", "message", " ")), "email");
        String email = uniqueEmail();
        var message = Map.of("name", "  Visitor ", "email", email, "message", "  Test message\nSecond line  ");
        assertThat(guest.send("POST", path, message, Map.of()).statusCode()).isEqualTo(403);
        assertThat(guest.write("POST", path, message).statusCode()).isEqualTo(201);
        var response = editor.get(path);
        var saved = body(response, 200).get(0);
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(saved.path("email").asText()).isEqualTo(email);
        assertThat(saved.path("name").asText()).isEqualTo("Visitor");
        assertThat(saved.path("message").asText()).isEqualTo("Test message\nSecond line");
        assertThat(body(editor.get(path + "?before=" + saved.path("id").asLong()), 200))
                .doesNotContain(saved);
    }

    private Client developer() throws Exception {
        var client = new Client();
        String email = uniqueEmail();
        body(client.write("POST", AUTH + "/register", registration("Editor", email, PASSWORD)), 201);
        jdbc.sql("UPDATE users SET account_role = 'DEVELOPER' WHERE email = :email")
                .param("email", email).update();
        return client;
    }

    private long stockFixture() {
        String model = "Test-" + UUID.randomUUID();
        jdbc.sql("INSERT INTO ring_variants (model, color, ring_size, price) VALUES (:model, 'mint', '6', 123)")
                .param("model", model).update();
        long variant = jdbc.sql("SELECT id FROM ring_variants WHERE model = :model")
                .param("model", model).query(Long.class).single();
        jdbc.sql("""
                INSERT INTO rings (variant_id, serial_number, manufactured_on, factory_firmware, status)
                VALUES (:variant, :serial, CURRENT_DATE, 'test', 'IN_STOCK')
                """).param("variant", variant).param("serial", model).update();
        return variant;
    }

    private int availableStock(Client client, long variant) throws Exception {
        for (JsonNode item : body(client.get(SHOP + "/catalog"), 200)) {
            if (item.path("id").asLong() == variant) return item.path("availableQuantity").asInt();
        }
        throw new AssertionError("Missing catalog variant " + variant);
    }

    private void assertInvalid(HttpResponse<String> response, String field) {
        assertThat(body(response, 400).path("fields").path(field).asText()).isNotBlank();
    }

    private JsonNode body(HttpResponse<String> response, int status) {
        assertThat(response.statusCode()).as("%s: %s", response.uri(), response.body()).isEqualTo(status);
        return json.readTree(response.body());
    }

    private static Map<String, String> csrfHeaders(JsonNode csrf) {
        return Map.of(csrf.path("headerName").asText(), csrf.path("token").asText());
    }

    private static String uniqueEmail() {
        return "regression-" + UUID.randomUUID() + "@example.test";
    }

    private static Map<String, String> registration(String name, String email, String password) {
        return Map.of("name", name, "email", email, "password", password);
    }

    private static Map<String, String> credentials(String email, String password) {
        return Map.of("email", email, "password", password);
    }

    private static Map<String, Object> order(String phone, String email) {
        return Map.of("contact", Map.of("name", "Buyer", "phone", phone, "email", email),
                "deliveryAddress", Map.of("city", "  Москва ", "street", "Полевая", "building", "1"));
    }

    private static Map<String, String> article(String title) {
        return Map.of("title", title, "summary", "Summary", "content", "Article text",
                "category", "Test", "coverStyle", "mint");
    }

    @TestConfiguration
    static class TestTime {
        @Bean
        AtomicReference<Instant> currentTime() {
            return new AtomicReference<>(START);
        }

        @Bean
        @Primary
        InstantSource testClock(AtomicReference<Instant> currentTime) {
            return currentTime::get;
        }
    }

    private class Client {
        private final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

        HttpResponse<String> get(String path) throws Exception {
            return send("GET", path, null, Map.of());
        }

        HttpResponse<String> write(String method, String path, Object data) throws Exception {
            return write(method, path, data, Map.of());
        }

        HttpResponse<String> write(String method, String path, Object data, Map<String, String> extra) throws Exception {
            var headers = new java.util.HashMap<>(csrfHeaders(body(get(AUTH + "/csrf"), 200)));
            headers.putAll(extra);
            return send(method, path, data, headers);
        }

        HttpResponse<String> send(String method, String path, Object data, Map<String, String> headers) throws Exception {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
            headers.forEach(request::header);
            if (data != null) request.header("Content-Type", "application/json");
            request.method(method, data == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data)));
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
