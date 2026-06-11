package com.example.orders.web;
import com.example.orders.dto.CreateOrderRequest;
import com.example.orders.model.Order;
import com.example.orders.repo.OrderRepository;
import com.example.orders.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
  private final OrderService service;
  private final OrderRepository repo;
  public OrderController(OrderService service, OrderRepository repo){ this.service=service; this.repo=repo; }

  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  public Order create(@Valid @RequestBody CreateOrderRequest req){  // 202 Accepted
    return service.create(req);
  }

  @GetMapping
  public Page<Order> list(@RequestParam(defaultValue="0") int page,
                          @RequestParam(defaultValue="20") int size,
                          @RequestParam(required=false) String status){
    Pageable p = PageRequest.of(page, size, Sort.by("id").descending());
    return (status==null || status.isBlank()) ? repo.findAll(p) : repo.findByStatus(status, p);
  }
}
