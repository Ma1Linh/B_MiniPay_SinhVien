package vn.phenikaa.minipay.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * v0 — CỐ Ý CÓ LỖI.
 * V09: tắt CSRF. V11: /admin/** chỉ cần đăng nhập (không cần vai trò ADMIN). V10: không cấu hình tiêu đề/cookie bảo vệ.
 * V18: mở H2 console cho mọi người và cho phép nhúng khung.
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
            .headers(h -> h.frameOptions(fo -> fo.disable()));                       // V18/V10: cho phép clickjacking
        return http.build();
    }

    @Bean PasswordEncoder passwordEncoder() { return new CorePasswordEncoder(); }
}
