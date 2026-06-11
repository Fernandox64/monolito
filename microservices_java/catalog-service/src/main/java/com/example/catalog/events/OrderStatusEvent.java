package com.example.catalog.events;
public class OrderStatusEvent {
  public Long orderId;
  public String status; // CONFIRMED | REJECTED
  public String reason;
}
