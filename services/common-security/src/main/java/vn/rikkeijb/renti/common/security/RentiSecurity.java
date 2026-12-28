package vn.rikkeijb.renti.common.security;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * Cấu hình bảo mật chung cho các service đứng sau Gateway.
 *
 * <pre>
 * return RentiSecurity.configure(http)
 *         .authorizeHttpRequests(RentiSecurity.defaultRules())
 *         .build();
 * </pre>
 */
public final class RentiSecurity {

    private RentiSecurity() {
    }

    /** Không session, không CSRF/form login, đọc X-User-* thành người dùng hiện tại, lỗi 401/403 dạng JSON */
    public static HttpSecurity configure(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new GatewayUserFilter(), AnonymousAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(JsonSecurityErrors.unauthorized())
                        .accessDeniedHandler(JsonSecurityErrors.forbidden()));
    }

    /**
     * Luật giống Gateway (kiểm tra lần hai cho chắc), kết thúc bằng anyRequest().authenticated().
     * Service cần luật riêng thì khai báo TRƯỚC rồi mới gọi defaultRules().customize(auth).
     */
    public static Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry> defaultRules() {
        return auth -> auth
                // API nội bộ: các service gọi nhau trong mạng renti-net; Gateway đã chặn đường này từ bên ngoài
                .requestMatchers("/api/v1/internal/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/rooms/**").permitAll()
                .requestMatchers("/api/v1/landlord/**").hasRole("LANDLORD")
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .requestMatchers("/actuator/health/**", "/error",
                        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .anyRequest().authenticated();
    }
}