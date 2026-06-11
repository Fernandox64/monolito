package com.example.catalog.web;
import com.example.catalog.model.Category;
import com.example.catalog.repo.CategoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
  private final CategoryRepository repo;
  public CategoryController(CategoryRepository repo){ this.repo=repo; }
  @GetMapping
  public Page<Category> list(@RequestParam(required=false) String q,
                             @RequestParam(defaultValue="0") int page,
                             @RequestParam(defaultValue="20") int size){
    Pageable p = PageRequest.of(page,size);
    return (q==null || q.isBlank()) ? repo.findAll(p) : repo.findByNameContainingIgnoreCase(q, p);
  }
}
