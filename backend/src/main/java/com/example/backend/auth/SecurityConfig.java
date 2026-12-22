package com.example.backend.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CookieBearerTokenResolver cookieBearerTokenResolver,
            JsonAuthenticationEntryPoint jsonAuthenticationEntryPoint,
            JsonAccessDeniedHandler jsonAccessDeniedHandler) throws Exception {
        http
                // CSRF 対策（SPA 向けの設定）：
                // サーバーが XSRF-TOKEN Cookie（JavaScript から読める）でトークンを渡し、
                // フロントは POST などのときに同じ値を X-XSRF-TOKEN ヘッダーに入れて送る。合わなければ 403
                .csrf(csrf -> csrf.spa()
                        .withObjectPostProcessor(requireCsrfEvenWithJwt()))
                // JWT 方式なので、サーバー側のセッション（JSESSIONID）は作らない
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // ログイン API だけは、ログインしていなくても呼べる
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        // トークンの作り直しも、access_token が切れた状態で呼ぶのでログイン不要にする
                        .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll()
                        // ログアウトも、ログインが切れていても呼べるようにする（Cookie を消して終われるように）
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                        // CSRF トークンの受け取りは、ログイン前にも必要なのでログイン不要にする
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        // エラー画面への内部転送は通す（本当のエラーが 401 に化けないように）
                        .requestMatchers("/error").permitAll()
                        // ユーザー登録は管理者だけ（一般ユーザーは 403）
                        .requestMatchers(HttpMethod.POST, "/api/users").hasRole("ADMIN")
                        // それ以外はすべてログインが必要
                        .anyRequest().authenticated())
                // JWT でログイン判定する。JWT は Cookie から読む
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(cookieBearerTokenResolver)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        // JWT が壊れている・期限切れのときの返事
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint))
                // Cookie がない（未ログイン）ときの返事
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint)
                        .accessDeniedHandler(jsonAccessDeniedHandler))
                        
                // Spring が用意しているログイン画面は使わない（自分で API を作るため）
                .formLogin(form -> form.disable())
                // ブラウザのポップアップでログインする方式（Basic 認証）も使わない
                .httpBasic(basic -> basic.disable());
        return http.build();
    }

    // Spring Security は、JWT を読み取れたリクエストの CSRF チェックを自動で省く（JWT をヘッダーで送る前提のため）。
    // このアプリは、ブラウザが自動で送る Cookie に JWT を入れているので、省かずに必ずチェックするよう設定し直す。
    // （GET など、データを変えないリクエストはもともと対象外）
    private static ObjectPostProcessor<CsrfFilter> requireCsrfEvenWithJwt() {
        return new ObjectPostProcessor<>() {
            @Override
            public <O extends CsrfFilter> O postProcess(O filter) {
                filter.setRequireCsrfProtectionMatcher(CsrfFilter.DEFAULT_CSRF_MATCHER);
                return filter;
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // JWT の role（ADMIN / USER）を、Spring Security の権限（ROLE_ADMIN / ROLE_USER）に変換する部品。
    // hasRole("ADMIN") は、ROLE_ADMIN という権限を持っているかを調べる
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }
}
