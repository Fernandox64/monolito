package com.example.orders.model;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class OrderItem {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @JsonIgnore
  @ManyToOne(optional=false) private Order order;
  @Column(nullable=false) private Long productId;
  @Column(nullable=false) private Integer qty;
  @Column(precision=12, scale=2, nullable=false) private BigDecimal price;
  public Long getId(){ return id; }
  public Order getOrder(){ return order; }
  public void setOrder(Order order){ this.order=order; }
  public Long getProductId(){ return productId; }
  public void setProductId(Long productId){ this.productId=productId; }
  public Integer getQty(){ return qty; }
  public void setQty(Integer qty){ this.qty=qty; }
  public BigDecimal getPrice(){ return price; }
  public void setPrice(BigDecimal price){ this.price=price; }
}
