package bstu.ru.smart_ring.auth;

import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final WebUsers users;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authentication;
    private final SecurityContextRepository contexts;

    public AuthController(
            WebUsers users,
            PasswordEncoder passwords,
            AuthenticationManager authentication,
            SecurityContextRepository contexts) {
        this.users = users;
        this.passwords = passwords;
        this.authentication = authentication;
        this.contexts = contexts;
    }

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(
            @Valid @RequestBody RegisterRequest data,
            HttpServletRequest request,
            HttpServletResponse response) {
        String email = normalizeEmail(data.email());
        try {
            users.insert(data.name().strip(), email, passwords.encode(data.password()));
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        return signIn(email, data.password(), request, response);
    }

    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest data,
            HttpServletRequest request,
            HttpServletResponse response) {
        return signIn(normalizeEmail(data.email()), data.password(), request, response);
    }

    @GetMapping("/me")
    public AuthResponse me(Authentication currentUser) {
        return profile(currentUser.getName());
    }

    private AuthResponse signIn(
            String email, String password, HttpServletRequest request, HttpServletResponse response) {
        Authentication signedIn;
        try {
            signedIn = authentication.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        } catch (BadCredentialsException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        AuthResponse result = profile(signedIn.getName());
        var previousSession = request.getSession(false);
        if (previousSession != null) {
            previousSession.invalidate();
        }

        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(signedIn);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return result;
    }

    private AuthResponse profile(String email) {
        var account = users.find(email).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return new AuthResponse(new UserProfile(account.id(), account.name(), account.email(), account.role()));
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 15, max = 128) String password) {}

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password) {}

    public record UserProfile(long id, String name, String email, WebUsers.Role role) {}

    public record AuthResponse(UserProfile user) {}

    public record CsrfResponse(String headerName, String token) {}
}
