package com.example.orders.kafka;
import com.example.orders.events.OrderStatusEvent;
import com.example.orders.model.Order;
import com.example.orders.repo.OrderRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class OrderStatusListener {
  private final OrderRepository repo;
  public OrderStatusListener(OrderRepository repo){ this.repo=repo; }

  @KafkaListener(topics = "${topics.orderStatus}", groupId = "orders-group", containerFactory = "kafkaListenerContainerFactory")
  public void onStatus(@Payload OrderStatusEvent evt){
    repo.findById(evt.orderId).ifPresent(o -> {
      o.setStatus("CONFIRMED".equals(evt.status) ? "CONFIRMED" : "REJECTED");
      repo.save(o);
    });
  }
}
