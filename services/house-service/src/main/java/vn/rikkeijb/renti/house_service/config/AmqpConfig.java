package vn.rikkeijb.renti.house_service.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AmqpConfig {

    /** Exchange dùng chung với identity-service; cùng tên, cùng kiểu nên khai báo lại không gây xung đột */
    @Bean
    public TopicExchange eventsExchange(@Value("${app.events.exchange}") String name) {
        return new TopicExchange(name);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}