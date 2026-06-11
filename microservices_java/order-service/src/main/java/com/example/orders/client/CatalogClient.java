package com.example.orders.client;
import com.example.orders.dto.ProductDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="catalog", url="${catalog.base-url}")
public interface CatalogClient {
  @GetMapping("/api/products/{id}") ProductDTO getProduct(@PathVariable("id") Long id);
  @PostMapping("/api/products/internal/reserve") void reserve(@RequestParam("productId") Long productId, @RequestParam("qty") int qty);
}
