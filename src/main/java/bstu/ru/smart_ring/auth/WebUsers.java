package bstu.ru.smart_ring.auth;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class WebUsers {

    private final JdbcClient jdbc;

    public WebUsers(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Account> find(String email) {
        return jdbc.sql("""
                SELECT id, name, email, password_hash, account_role
                FROM users
                WHERE email = :email
                """)
                .param("email", email)
                .query((row, index) -> new Account(
                        row.getLong("id"),
                        row.getString("name"),
                        row.getString("email"),
                        row.getString("password_hash"),
                        Role.valueOf(row.getString("account_role"))))
                .optional();
    }

    public long requireId(String email) {
        return jdbc.sql("SELECT id FROM users WHERE email = :email")
                .param("email", email)
                .query(Long.class)
                .optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public void insert(String name, String email, String passwordHash) {
        jdbc.sql("""
                INSERT INTO users (name, email, password_hash)
                VALUES (:name, :email, :passwordHash)
                """)
                .param("name", name)
                .param("email", email)
                .param("passwordHash", passwordHash)
                .update();
    }

    public enum Role {
        USER,
        DEVELOPER
    }

    record Account(long id, String name, String email, String passwordHash, Role role) {}
}
