package com.example.catalog.web;
import com.example.catalog.model.Product;
import com.example.catalog.repo.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {
  private final ProductRepository repo;
  public ProductController(ProductRepository repo){ this.repo=repo; }
  @GetMapping
  public Page<Product> list(@RequestParam(required=false) String q,
                            @RequestParam(defaultValue="0") int page,
                            @RequestParam(defaultValue="20") int size){
    Pageable p = PageRequest.of(page,size);
    return (q==null || q.isBlank()) ? repo.findAll(p) : repo.findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(q,q,p);
  }
  @GetMapping("/{id}")
  public Product get(@PathVariable Long id){
    return repo.findById(id).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
      org.springframework.http.HttpStatus.NOT_FOUND));
  }
}
