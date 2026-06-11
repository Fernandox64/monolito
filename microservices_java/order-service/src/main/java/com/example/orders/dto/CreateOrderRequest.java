package com.example.orders.dto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
public class CreateOrderRequest {
  @NotEmpty public List<CreateOrderItem> items;
  public static class CreateOrderItem {
    @NotNull public Long productId;
    @Min(1) public int qty;
  }
}
