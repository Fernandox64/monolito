package com.example.catalog.model;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Product {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(nullable=false, length=200) private String name;
  @Column(nullable=false, unique=true, length=64) private String sku;
  @Column(nullable=false, precision=12, scale=2) private BigDecimal price;
  @Column(nullable=false) private Integer stock;
  @ManyToOne(optional=false) private Category category;
  public Product(){}
  public Product(String name, String sku, BigDecimal price, Integer stock, Category category){
    this.name=name; this.sku=sku; this.price=price; this.stock=stock; this.category=category;
  }
  public Long getId(){ return id; }
  public String getName(){ return name; }
  public void setName(String name){ this.name=name; }
  public String getSku(){ return sku; }
  public void setSku(String sku){ this.sku=sku; }
  public BigDecimal getPrice(){ return price; }
  public void setPrice(BigDecimal price){ this.price=price; }
  public Integer getStock(){ return stock; }
  public void setStock(Integer stock){ this.stock=stock; }
  public Category getCategory(){ return category; }
  public void setCategory(Category category){ this.category=category; }
}
