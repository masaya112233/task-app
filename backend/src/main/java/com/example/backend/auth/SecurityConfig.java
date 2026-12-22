package com.example.backend.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration
public class SecurityConfig {

    /**
     * どの API を誰が呼べるか、どうやってログインを確かめるかを決める。
     *
     * ・ログイン、トークンの作り直し、ログアウト、CSRF トークンの発行は、ログインしていなくても呼べる
     * ・ユーザー登録は管理者だけが呼べる
     * ・それ以外はすべてログインが必要
     * ・/error は、本当のエラーが 401 に変わってしまわないように通す
     *
     * ログインは Cookie の JWT で確かめるので、サーバー側のセッションや、Spring が用意しているログイン画面は使わない。
     * データを変えるリクエストは、XSRF-TOKEN Cookie と同じ値が X-XSRF-TOKEN ヘッダーになければ 403 にする。
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CookieBearerTokenResolver cookieBearerTokenResolver,
            JsonAuthenticationEntryPoint jsonAuthenticationEntryPoint,
            JsonAccessDeniedHandler jsonAccessDeniedHandler) throws Exception {
        http
                .csrf(csrf -> csrf.spa()
                        .withObjectPostProcessor(alwaysRequireCsrfToken()))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(cookieBearerTokenResolver)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint)
                        .accessDeniedHandler(jsonAccessDeniedHandler))

                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable());
        return http.build();
    }

    /**
     * JWT が付いたリクエストでも、必ず CSRF トークンを確かめるようにする。
     * Spring Security は、JWT をヘッダーで送る前提で、JWT があると CSRF のチェックを自動で省く。
     * このアプリは、ブラウザが自動で送る Cookie に JWT を入れているので、省くと危険なため設定し直す。
     * GET など、データを変えないリクエストはもともと対象外。
     */
    private static ObjectPostProcessor<CsrfFilter> alwaysRequireCsrfToken() {
        return new ObjectPostProcessor<>() {
            @Override
            public <O extends CsrfFilter> O postProcess(O filter) {
                filter.setRequireCsrfProtectionMatcher(CsrfFilter.DEFAULT_CSRF_MATCHER);
                return filter;
            }
        };
    }

    /** パスワードをハッシュ化する部品（BCrypt）を用意する。 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * JWT の role（ADMIN / USER）を、Spring Security の権限（ROLE_ADMIN / ROLE_USER）に変える部品を用意する。
     * hasRole("ADMIN") は、ROLE_ADMIN という権限があるかどうかを調べる。
     */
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
