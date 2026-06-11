package com.example.catalog.kafka;
import com.example.catalog.events.OrderCreatedEvent;
import com.example.catalog.events.OrderStatusEvent;
import com.example.catalog.model.Product;
import com.example.catalog.repo.ProductRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class OrderEventsListener {
  private final ProductRepository products;
  private final KafkaTemplate<String, Object> kafka;
  @Value("${topics.orderStatus}") String topicStatus;

  public OrderEventsListener(ProductRepository products, KafkaTemplate<String,Object> kafka){
    this.products=products; this.kafka=kafka;
  }

  @KafkaListener(topics = "${topics.orders}", groupId = "catalog-group", containerFactory = "kafkaListenerContainerFactory")
  public void onCreated(@Payload OrderCreatedEvent evt){
    try {
      for (OrderCreatedEvent.Item it : evt.items){
        Product p = products.findById(it.productId).orElseThrow();
        if (p.getStock() < it.qty) {
          OrderStatusEvent s = new OrderStatusEvent();
          s.orderId = evt.orderId; s.status="REJECTED"; s.reason = "Stock insuficiente no produto " + p.getId();
          kafka.send(topicStatus, String.valueOf(evt.orderId), s);
          return;
        }
      }
      // reserva
      for (OrderCreatedEvent.Item it : evt.items){
        Product p = products.findById(it.productId).orElseThrow();
        p.setStock(p.getStock() - it.qty);
        products.save(p);
      }
      OrderStatusEvent s = new OrderStatusEvent();
      s.orderId = evt.orderId; s.status="CONFIRMED"; s.reason=null;
      kafka.send(topicStatus, String.valueOf(evt.orderId), s);
    } catch (Exception ex){
      OrderStatusEvent s = new OrderStatusEvent();
      s.orderId = evt.orderId; s.status="REJECTED"; s.reason = "Erro de processamento";
      kafka.send(topicStatus, String.valueOf(evt.orderId), s);
    }
  }
}
