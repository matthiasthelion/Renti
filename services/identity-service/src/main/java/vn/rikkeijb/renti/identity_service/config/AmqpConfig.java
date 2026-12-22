package vn.rikkeijb.renti.identity_service.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AmqpConfig {

    /** Exchange chung của hệ thống (tài liệu mục 5.2). Bên gửi khai báo exchange, bên nhận tự khai báo queue. */
    @Bean
    public TopicExchange boardingEventsExchange(@Value("${app.events.exchange}") String name) {
        return new TopicExchange(name, true, false);
    }

    /** Gửi sự kiện dạng JSON (Jackson 3), để service nào cũng đọc được */
    @Bean
    public MessageConverter amqpMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}