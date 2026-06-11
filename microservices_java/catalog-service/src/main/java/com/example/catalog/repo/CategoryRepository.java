package com.example.catalog.repo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.catalog.model.Category;
public interface CategoryRepository extends JpaRepository<Category,Long> {
  boolean existsByNameIgnoreCase(String name);
  Page<Category> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
