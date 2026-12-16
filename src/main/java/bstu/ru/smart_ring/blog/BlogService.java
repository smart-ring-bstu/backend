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
        return posts.findById(id).orElseThrow(BlogService::notFound);
    }

    public BlogPost create(long authorId, BlogPostRequest data) {
        return posts.insert(authorId, data);
    }

    public BlogPost update(long id, BlogPostRequest data) {
        return posts.update(id, data).orElseThrow(BlogService::notFound);
    }

    public void delete(long id) {
        if (!posts.delete(id)) {
            throw notFound();
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Статья не найдена.");
    }
}
