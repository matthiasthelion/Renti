package vn.rikkeijb.renti.house_service.common.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Chỉ gửi khi DB đã commit: không bao giờ báo "đã duyệt" cho một thay đổi bị rollback */
@Component
public class OutboundEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboundEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;

    public OutboundEventPublisher(RabbitTemplate rabbitTemplate, @Value("${app.events.exchange}") String exchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OutboundEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchange, event.routingKey(), event.payload());
        } catch (AmqpException ex) {
            // Dữ liệu đã lưu xong; mất sự kiện chỉ khiến thông báo không đến, không làm hỏng nghiệp vụ
            log.error("Không gửi được sự kiện {} lên RabbitMQ: {}", event.routingKey(), ex.getMessage());
        }
    }
}