package com.example.backend.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.Customizer;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        CookieBearerTokenResolver cookieBearerTokenResolver) throws Exception {
        http
                // 仮：CSRF 対策は最後のステップで入れるので、今は止めておく
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // /api/auth/me はログインしている人だけ
                        .requestMatchers("/api/auth/me").authenticated()
                        // 仮：それ以外は今はログインなしで通す（ステップ6で鍵をかける）
                        .anyRequest().permitAll())
                // JWT でログイン判定する。JWT は Cookie から読む
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(cookieBearerTokenResolver)
                        .jwt(Customizer.withDefaults()))
                // Spring が用意しているログイン画面は使わない（自分で API を作るため）
                .formLogin(form -> form.disable())
                // ブラウザのポップアップでログインする方式（Basic 認証）も使わない
                .httpBasic(basic -> basic.disable());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
