package com.example.backend.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;  // ← 追加
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 仮：CSRF 対策は最後のステップで入れるので、今は止めておく
                .csrf(csrf -> csrf.disable())
                // 仮：今はすべての URL を、ログインなしで通す（ステップ6で鍵をかける）
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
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
