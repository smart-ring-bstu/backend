package bstu.ru.smart_ring.auth;

import bstu.ru.smart_ring.validation.InputRules;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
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
    private final LoginAttempts loginAttempts;

    public AuthController(
            WebUsers users,
            PasswordEncoder passwords,
            AuthenticationManager authentication,
            SecurityContextRepository contexts,
            LoginAttempts loginAttempts) {
        this.users = users;
        this.passwords = passwords;
        this.authentication = authentication;
        this.contexts = contexts;
        this.loginAttempts = loginAttempts;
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
        try {
            users.insert(data.name(), data.email(), passwords.encode(data.password()));
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        var signedIn = authentication.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(data.email(), data.password()));
        return saveSession(signedIn, request, response);
    }

    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest data,
            HttpServletRequest request,
            HttpServletResponse response) {
        var signedIn = loginAttempts.authenticate(data.email(), request.getRemoteAddr(), data.password());
        return saveSession(signedIn, request, response);
    }

    @GetMapping("/me")
    public AuthResponse me(Authentication currentUser) {
        return profile(currentUser.getName());
    }

    private AuthResponse saveSession(
            Authentication signedIn, HttpServletRequest request, HttpServletResponse response) {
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

    public record RegisterRequest(
            @NotBlank(message = "Введите имя")
            @Size(max = InputRules.NAME_LENGTH, message = "Имя — не длиннее {max} символов") String name,
            @NotBlank(message = "Введите email")
            @Pattern(regexp = InputRules.EMAIL, message = "Некорректный email")
            @Size(max = InputRules.EMAIL_LENGTH, message = "Email — не длиннее {max} символов") String email,
            @NotNull(message = "Введите пароль")
            @Pattern(regexp = InputRules.NON_BLANK, message = "Введите пароль")
            @Size(max = InputRules.PASSWORD_LENGTH, message = "Пароль — не длиннее {max} символов")
            @Size(min = InputRules.MIN_PASSWORD_LENGTH, message = "Пароль — не короче {min} символов")
            String password) {
        public RegisterRequest {
            name = InputRules.trim(name);
            email = InputRules.normalizeEmail(email);
        }
    }

    public record LoginRequest(
            @NotBlank(message = "Введите email")
            @Pattern(regexp = InputRules.EMAIL, message = "Некорректный email")
            @Size(max = InputRules.EMAIL_LENGTH, message = "Email — не длиннее {max} символов") String email,
            @NotNull(message = "Введите пароль")
            @Pattern(regexp = InputRules.NON_BLANK, message = "Введите пароль")
            @Size(max = InputRules.PASSWORD_LENGTH, message = "Пароль — не длиннее {max} символов")
            String password) {
        public LoginRequest {
            email = InputRules.normalizeEmail(email);
        }
    }

    public record UserProfile(long id, String name, String email, WebUsers.Role role) {}

    public record AuthResponse(UserProfile user) {}

    public record CsrfResponse(String headerName, String token) {}
}
