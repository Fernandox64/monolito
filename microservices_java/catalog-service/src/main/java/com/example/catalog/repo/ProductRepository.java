package com.example.catalog.repo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.catalog.model.Product;
public interface ProductRepository extends JpaRepository<Product,Long> {
  Page<Product> findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(String q1, String q2, Pageable p);
}
