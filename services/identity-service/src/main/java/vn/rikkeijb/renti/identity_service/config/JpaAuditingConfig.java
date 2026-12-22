package vn.rikkeijb.renti.identity_service.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Bật @CreatedDate / @LastModifiedDate cho các entity */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}