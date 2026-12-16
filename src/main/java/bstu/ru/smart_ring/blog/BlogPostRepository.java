package bstu.ru.smart_ring.blog;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class BlogPostRepository {

    private static final String SELECT_FIELDS = """
            SELECT p.id, p.author_id, u.name AS author_name, p.title, p.category,
                   p.summary, p.content, p.cover_style,
                   DATE_FORMAT(p.created_at, '%Y-%m-%dT%H:%i:%s') AS created_at,
                   DATE_FORMAT(p.updated_at, '%Y-%m-%dT%H:%i:%s') AS updated_at
            FROM blog_posts p
            LEFT JOIN users u ON u.id = p.author_id
            """;

    private final JdbcClient jdbc;
    private final JdbcTemplate template;

    public BlogPostRepository(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    public List<BlogPost> findAll() {
        return jdbc.sql(SELECT_FIELDS + " ORDER BY p.created_at DESC, p.id DESC")
                .query((row, index) -> mapPost(row))
                .list();
    }

    public Optional<BlogPost> findById(long id) {
        return jdbc.sql(SELECT_FIELDS + " WHERE p.id = :id")
                .param("id", id)
                .query((row, index) -> mapPost(row))
                .optional();
    }

    public BlogPost insert(long authorId, BlogPostRequest data) {
        var keyHolder = new GeneratedKeyHolder();
        template.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO blog_posts (author_id, title, category, summary, content, cover_style)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, authorId);
            statement.setString(2, data.title().strip());
            statement.setString(3, data.category().strip());
            statement.setString(4, data.summary().strip());
            statement.setString(5, data.content().strip());
            statement.setString(6, data.coverStyle());
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Не удалось получить идентификатор статьи");
        }
        return findById(key.longValue()).orElseThrow();
    }

    public Optional<BlogPost> update(long id, long authorId, BlogPostRequest data) {
        int changed = jdbc.sql("""
                UPDATE blog_posts
                SET author_id = :authorId, title = :title, category = :category, summary = :summary,
                    content = :content, cover_style = :coverStyle,
                    updated_at = UTC_TIMESTAMP(6)
                WHERE id = :id AND (author_id = :authorId OR author_id IS NULL)
                """)
                .param("title", data.title().strip())
                .param("category", data.category().strip())
                .param("summary", data.summary().strip())
                .param("content", data.content().strip())
                .param("coverStyle", data.coverStyle())
                .param("id", id)
                .param("authorId", authorId)
                .update();

        return changed == 0 ? Optional.empty() : findById(id);
    }

    public boolean delete(long id, long authorId) {
        return jdbc.sql("DELETE FROM blog_posts WHERE id = :id AND (author_id = :authorId OR author_id IS NULL)")
                .param("id", id)
                .param("authorId", authorId)
                .update() > 0;
    }

    private static BlogPost mapPost(java.sql.ResultSet row) throws java.sql.SQLException {
        long authorValue = row.getLong("author_id");
        Long authorId = row.wasNull() ? null : authorValue;
        return new BlogPost(
                row.getLong("id"),
                authorId,
                row.getString("author_name"),
                row.getString("title"),
                row.getString("category"),
                row.getString("summary"),
                row.getString("content"),
                row.getString("cover_style"),
                row.getString("created_at"),
                row.getString("updated_at"));
    }
}
