package bstu.ru.smart_ring.blog;

import java.util.List;

import bstu.ru.smart_ring.auth.WebUsers;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog")
public class BlogController {

    private final BlogService blog;
    private final WebUsers users;

    public BlogController(BlogService blog, WebUsers users) {
        this.blog = blog;
        this.users = users;
    }

    @GetMapping
    public List<BlogPost> findAll() {
        return blog.findAll();
    }

    @GetMapping("/{id}")
    public BlogPost findById(@PathVariable @Positive long id) {
        return blog.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BlogPost create(Authentication currentUser, @Valid @RequestBody BlogPostRequest data) {
        return blog.create(users.requireId(currentUser.getName()), data);
    }

    @PutMapping("/{id}")
    public BlogPost update(
            Authentication currentUser,
            @PathVariable @Positive long id,
            @Valid @RequestBody BlogPostRequest data) {
        return blog.update(id, users.requireId(currentUser.getName()), data);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication currentUser, @PathVariable @Positive long id) {
        blog.delete(id, users.requireId(currentUser.getName()));
    }
}
