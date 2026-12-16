package bstu.ru.smart_ring.blog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BlogPostRequest(
        @NotBlank @Size(max = 180) String title,
        @NotBlank @Size(max = 60) String category,
        @NotBlank @Size(max = 400) String summary,
        @NotBlank @Size(max = 20000) String content,
        @NotBlank @Pattern(regexp = "rose|mint|blue") String coverStyle) {}
