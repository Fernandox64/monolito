package com.example.catalog.web;

import com.example.catalog.model.Category;
import com.example.catalog.model.Product;
import com.example.catalog.repo.CategoryRepository;
import com.example.catalog.repo.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = {ProductController.class, CategoryController.class},
    excludeAutoConfiguration = OAuth2ResourceServerAutoConfiguration.class
)
@AutoConfigureMockMvc(addFilters = false)
class CatalogApiTest {

    @Autowired MockMvc mvc;

    @MockBean ProductRepository productRepo;
    @MockBean CategoryRepository categoryRepo;

    @Test
    void getProducts_returns200WithPagedResponse() throws Exception {
        Category cat = new Category("Eletronicos");
        Product p = new Product("Produto Teste", "SKU-001", new BigDecimal("10.00"), 10, cat);
        var page = new PageImpl<>(List.of(p), Pageable.ofSize(20), 1);
        when(productRepo.findAll(any(Pageable.class))).thenReturn(page);

        mvc.perform(get("/api/products"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.content").isArray())
           .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getProducts_withSearch_returns200() throws Exception {
        var page = new PageImpl<Product>(List.of(), Pageable.ofSize(20), 0);
        when(productRepo.findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(
            any(), any(), any(Pageable.class))).thenReturn(page);

        mvc.perform(get("/api/products").param("q", "teste"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void getCategories_returns200WithPagedResponse() throws Exception {
        var page = new PageImpl<>(List.of(new Category("Eletronicos")), Pageable.ofSize(20), 1);
        when(categoryRepo.findAll(any(Pageable.class))).thenReturn(page);

        mvc.perform(get("/api/categories"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.content").isArray())
           .andExpect(jsonPath("$.totalElements").value(1));
    }
}
