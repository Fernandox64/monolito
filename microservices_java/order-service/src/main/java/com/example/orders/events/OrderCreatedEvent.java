package com.example.orders.events;
import java.util.List;
public class OrderCreatedEvent {
  public Long orderId;
  public List<Item> items;
  public static class Item { public Long productId; public int qty; }
}
