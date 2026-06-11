package com.example.orders.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="orders")
public class Order {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private Instant createdAt = Instant.now();
  @Column(length=20, nullable=false) private String status = "PENDING";
  @Column(precision=12, scale=2, nullable=false) private BigDecimal total = BigDecimal.ZERO;
  @OneToMany(mappedBy="order", cascade=CascadeType.ALL, orphanRemoval=true)
  private List<OrderItem> items = new ArrayList<>();
  public Long getId(){ return id; }
  public Instant getCreatedAt(){ return createdAt; }
  public String getStatus(){ return status; }
  public void setStatus(String status){ this.status=status; }
  public BigDecimal getTotal(){ return total; }
  public void setTotal(BigDecimal total){ this.total=total; }
  public List<OrderItem> getItems(){ return items; }
}
