package com.example.orders.repo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.orders.model.Order;
public interface OrderRepository extends JpaRepository<Order,Long> {
  Page<Order> findByStatus(String status, Pageable p);
}
