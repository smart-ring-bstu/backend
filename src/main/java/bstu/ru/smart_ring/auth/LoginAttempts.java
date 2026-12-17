package bstu.ru.smart_ring.auth;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class LoginAttempts {
    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private final ConcurrentHashMap<Client, Failures> failures = new ConcurrentHashMap<>();
    private final AtomicReference<Instant> nextCleanup = new AtomicReference<>(Instant.MIN);
    private final AuthenticationManager authentication;
    private final InstantSource clock;

    LoginAttempts(AuthenticationManager authentication, InstantSource clock) {
        this.authentication = authentication;
        this.clock = clock;
    }

    Authentication authenticate(String email, String address, String password) {
        cleanExpired(clock.instant());
        var result = new AtomicReference<Authentication>();
        failures.compute(new Client(email, address), (client, previous) -> {
            Instant now = clock.instant();
            int count = previous != null && previous.until().isAfter(now) ? previous.count() : 0;
            if (count >= MAX_FAILURES) {
                Duration remaining = Duration.between(now, previous.until());
                long retryAfter = remaining.toSeconds() + (remaining.toNanosPart() == 0 ? 0 : 1);
                throw new LoginLimitExceeded(retryAfter);
            }
            try {
                result.set(authentication.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(email, password)));
                return null;
            } catch (BadCredentialsException ignored) {
                return new Failures(count + 1, clock.instant().plus(WINDOW));
            }
        });
        if (result.get() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return result.get();
    }

    private void cleanExpired(Instant now) {
        Instant next = nextCleanup.get();
        if (!now.isBefore(next) && nextCleanup.compareAndSet(next, now.plusSeconds(60))) {
            failures.values().removeIf(failure -> !failure.until().isAfter(now));
        }
    }

    private record Client(String email, String address) {}
    private record Failures(int count, Instant until) {}

    static final class LoginLimitExceeded extends ResponseStatusException {
        private final HttpHeaders headers = new HttpHeaders();

        private LoginLimitExceeded(long retryAfter) {
            super(HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts");
            headers.set(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
        }

        @Override
        public HttpHeaders getHeaders() {
            return headers;
        }
    }
}
