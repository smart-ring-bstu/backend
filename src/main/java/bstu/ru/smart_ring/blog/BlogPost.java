package bstu.ru.smart_ring.blog;

public record BlogPost(
        long id,
        Long authorId,
        String authorName,
        String title,
        String category,
        String summary,
        String content,
        String coverStyle,
        String createdAt,
        String updatedAt) {}
