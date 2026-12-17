package bstu.ru.smart_ring.feedback;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import bstu.ru.smart_ring.validation.InputRules;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/feedback")
public class FeedbackController {
    private final JdbcClient jdbc;

    public FeedbackController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void submit(@Valid @RequestBody FeedbackRequest data) {
        jdbc.sql("""
                INSERT INTO feedback_messages (name, email, message)
                VALUES (:name, :email, :message)
                """)
                .param("name", data.name())
                .param("email", data.email())
                .param("message", data.message())
                .update();
    }

    @GetMapping
    public ResponseEntity<List<FeedbackMessage>> list(@RequestParam(required = false) @Positive Long before) {
        var messages = jdbc.sql("""
                SELECT id, name, email, message, created_at
                FROM feedback_messages
                WHERE id < :before
                ORDER BY id DESC
                LIMIT 50
                """)
                .param("before", before == null ? Long.MAX_VALUE : before)
                .query((row, index) -> new FeedbackMessage(
                        row.getLong("id"), row.getString("name"), row.getString("email"), row.getString("message"),
                        row.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC)))
                .list();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(messages);
    }

    public record FeedbackMessage(long id, String name, String email, String message, Instant createdAt) {}

    public record FeedbackRequest(
            @NotBlank(message = "Введите имя")
            @Size(max = InputRules.NAME_LENGTH, message = "Имя — не длиннее {max} символов") String name,
            @NotBlank(message = "Введите email")
            @Pattern(regexp = InputRules.EMAIL, message = "Некорректный email")
            @Size(max = InputRules.EMAIL_LENGTH, message = "Email — не длиннее {max} символов") String email,
            @NotBlank(message = "Введите сообщение")
            @Size(max = 4000, message = "Сообщение — не длиннее {max} символов") String message) {
        public FeedbackRequest {
            name = InputRules.trim(name);
            email = InputRules.trim(email);
            message = InputRules.trim(message);
        }
    }
}
