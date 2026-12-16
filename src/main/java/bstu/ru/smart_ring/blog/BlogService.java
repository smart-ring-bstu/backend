package bstu.ru.smart_ring.blog;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BlogService {

    private final BlogPostRepository posts;

    public BlogService(BlogPostRepository posts) {
        this.posts = posts;
    }

    public List<BlogPost> findAll() {
        return posts.findAll();
    }

    public BlogPost findById(long id) {
        return posts.findById(id).orElseThrow(() -> notFound());
    }

    public BlogPost create(long authorId, BlogPostRequest data) {
        return posts.insert(authorId, data);
    }

    public BlogPost update(long id, long authorId, BlogPostRequest data) {
        if (posts.findById(id).isEmpty()) {
            throw notFound();
        }
        return posts.update(id, authorId, data)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Можно редактировать только свои статьи."));
    }

    public void delete(long id, long authorId) {
        if (posts.findById(id).isEmpty()) {
            throw notFound();
        }
        if (!posts.delete(id, authorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Можно удалять только свои статьи.");
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Статья не найдена.");
    }
}
