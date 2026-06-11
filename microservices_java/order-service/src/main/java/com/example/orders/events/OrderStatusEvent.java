package com.example.orders.events;
public class OrderStatusEvent {
  public Long orderId;
  public String status; // CONFIRMED | REJECTED
  public String reason;
}
