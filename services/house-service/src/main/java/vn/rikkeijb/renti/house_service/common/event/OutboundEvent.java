package vn.rikkeijb.renti.house_service.common.event;

/** Sự kiện chờ gửi lên RabbitMQ; OutboundEventPublisher chỉ gửi sau khi giao dịch commit */
public record OutboundEvent(String routingKey, Object payload) {
}