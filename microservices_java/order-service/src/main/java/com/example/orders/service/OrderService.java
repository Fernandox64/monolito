package com.example.orders.service;
import com.example.orders.dto.CreateOrderRequest;
import com.example.orders.events.OrderCreatedEvent;
import com.example.orders.model.Order;
import com.example.orders.model.OrderItem;
import com.example.orders.repo.OrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.stream.Collectors;

@Service
public class OrderService {
  private final OrderRepository orders;
  private final KafkaTemplate<String,Object> kafka;
  @Value("${topics.orders}") String topicOrders;
  public OrderService(OrderRepository orders, KafkaTemplate<String,Object> kafka){ this.orders=orders; this.kafka=kafka; }

  @Transactional
  public Order create(CreateOrderRequest req){
    Order o = new Order();
    BigDecimal total = BigDecimal.ZERO;
    for (var i : req.items){
      OrderItem oi = new OrderItem();
      oi.setOrder(o);
      oi.setProductId(i.productId);
      oi.setQty(i.qty);
      oi.setPrice(BigDecimal.ZERO); // não sabemos o preço aqui no fluxo assíncrono; poderia vir de cache.
      o.getItems().add(oi);
    }
    o.setTotal(total);
    o = orders.save(o);

    OrderCreatedEvent evt = new OrderCreatedEvent();
    evt.orderId = o.getId();
    evt.items = req.items.stream().map(i -> { var it = new OrderCreatedEvent.Item(); it.productId=i.productId; it.qty=i.qty; return it; }).collect(Collectors.toList());
    kafka.send(topicOrders, String.valueOf(o.getId()), evt);

    return o;
  }
}
