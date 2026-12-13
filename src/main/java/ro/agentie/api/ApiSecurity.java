package ro.agentie.api;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Configuration
@EnableWebSecurity
@org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
public class ApiSecurity {
    @Bean
    PasswordEncoder staffPasswordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService staffAccounts(
            PasswordEncoder encoder,
            @Value("${agentie.security.secretara-password:}") String secretaryPassword,
            @Value("${agentie.security.agent-password:}") String agentPassword,
            @Value("${agentie.security.manager-password:}") String managerPassword) {
        return new StaffUserDetailsService(
                encoder, secretaryPassword, agentPassword, managerPassword);
    }

    @Bean
    SecurityFilterChain apiSecurityChain(HttpSecurity http) throws Exception {
        // A custom write header prevents cross-site browser forms from using cached Basic
        // credentials.
        // Spring MVC does not grant cross-origin access to this header.
        http.csrf(csrf -> csrf.disable())
                .addFilterAfter(
                        new OncePerRequestFilter() {
                            @Override
                            protected void doFilterInternal(
                                    HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
                                    throws ServletException, IOException {
                                String method = request.getMethod();
                                if (!List.of("GET", "HEAD", "OPTIONS").contains(method)
                                        && !"1".equals(request.getHeader("X-Agency-Request"))) {
                                    response.setStatus(HttpStatus.FORBIDDEN.value());
                                    return;
                                }
                                chain.doFilter(request, response);
                            }
                        },
                        CsrfFilter.class)
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        access ->
                                access.requestMatchers(
                                                HttpMethod.GET,
                                                "/repository",
                                                "/repository/**",
                                                "/api/**")
                                        .hasAnyRole("SECRETARA", "AGENT", "MANAGER")
                                        .requestMatchers(
                                                HttpMethod.HEAD,
                                                "/repository",
                                                "/repository/**",
                                                "/api/**")
                                        .hasAnyRole("SECRETARA", "AGENT", "MANAGER")
                                        .requestMatchers("/api/tranzactii/**")
                                        .hasAnyRole("AGENT", "MANAGER")
                                        .requestMatchers("/api/**")
                                        .hasAnyRole("SECRETARA", "AGENT", "MANAGER")
                                        .anyRequest()
                                        .denyAll())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }
}