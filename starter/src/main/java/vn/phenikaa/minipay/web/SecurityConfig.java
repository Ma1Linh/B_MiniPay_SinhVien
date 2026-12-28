package vn.phenikaa.minipay.web;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * v0 — CỐ Ý CÓ LỖI.
 * V09: tắt CSRF. V11: /admin/** chỉ cần đăng nhập (không cần vai trò ADMIN).
 * V18: mở H2 console cho mọi người.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)                                   // V09
            .authorizeHttpRequests(a -> a
                .requestMatchers("/login", "/register", "/css/**", "/error", "/h2-console/**").permitAll()   // V18
                .anyRequest().authenticated())                                       // V11: /admin/** không yêu cầu ADMIN
            .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/", true).failureUrl("/login?error").permitAll())
            .logout(l -> l.logoutSuccessUrl("/login?logout"))
            .headers(h -> h
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none'"))
                .contentTypeOptions(withDefaults())
                .referrerPolicy(r -> r.policy(ReferrerPolicy.NO_REFERRER))
                .frameOptions(fo -> fo.deny()));
        return http.build();
    }

    @Bean PasswordEncoder passwordEncoder() { return new CorePasswordEncoder(); }
}
