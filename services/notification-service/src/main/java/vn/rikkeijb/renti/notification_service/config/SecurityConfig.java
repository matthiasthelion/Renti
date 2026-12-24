package vn.rikkeijb.renti.notification_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import vn.rikkeijb.renti.common.security.RentiSecurity;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return RentiSecurity.configure(http)
                .authorizeHttpRequests(RentiSecurity.defaultRules())
                .build();
    }
}