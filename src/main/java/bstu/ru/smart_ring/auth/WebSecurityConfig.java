package bstu.ru.smart_ring.auth;

import java.time.InstantSource;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class WebSecurityConfig {

    @Bean
    InstantSource loginClock() {
        return InstantSource.system();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);
    }

    @Bean
    AuthenticationManager authenticationManager(WebUsers users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(email -> users.find(email)
                .map(account -> User.withUsername(account.email())
                        .password(account.passwordHash())
                        .roles("USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("User not found")));

        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain webSecurity(
            HttpSecurity http, SecurityContextRepository contexts, WebUsers users) throws Exception {
        return http
                .securityContext(config -> config.securityContextRepository(contexts))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/catalog", "/api/v1/blog", "/api/v1/blog/**",
                                "/actuator/health", "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.HEAD, "/api/v1/blog", "/api/v1/blog/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/feedback",
                                "/api/auth/login", "/api/auth/register").permitAll()
                        .requestMatchers("/api/v1/blog", "/api/v1/blog/**", "/api/v1/feedback")
                        .access((authentication, request) -> developer(authentication.get(), users))
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(
                                HttpStatus.NO_CONTENT)))
                .build();
    }

    private AuthorizationDecision developer(Authentication currentUser, WebUsers users) {
        return new AuthorizationDecision(
                currentUser.isAuthenticated()
                && !(currentUser instanceof AnonymousAuthenticationToken)
                && users.find(currentUser.getName())
                        .filter(account -> account.role() == WebUsers.Role.DEVELOPER)
                        .isPresent());
    }
}
