package com.example.catalog.bootstrap;
import com.example.catalog.model.Category;
import com.example.catalog.model.Product;
import com.example.catalog.repo.CategoryRepository;
import com.example.catalog.repo.ProductRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.List;
import java.util.Random;

@Component
public class DataSeeder implements CommandLineRunner {
  private final CategoryRepository categories;
  private final ProductRepository products;
  @Value("${seed.categories:100}") int seedCategories;
  @Value("${seed.products:10000}") int seedProducts;
  public DataSeeder(CategoryRepository categories, ProductRepository products){ this.categories=categories; this.products=products; }
  @Override public void run(String... args){
    if (products.count()>0) return;
    Random rnd = new Random(42);
    for(int i=1;i<=seedCategories;i++){
      String name = "Categoria "+i;
      if (!categories.existsByNameIgnoreCase(name)) categories.save(new Category(name));
    }
    List<Category> cats = categories.findAll();
    for(int i=1;i<=seedProducts;i++){
      Category c = cats.get(rnd.nextInt(cats.size()));
      String name = word(rnd)+" "+word(rnd)+" "+word(rnd);
      String sku = String.format("SKU-%06d", i);
      BigDecimal price = BigDecimal.valueOf(10 + rnd.nextInt(990) + (rnd.nextInt(100)/100.0));
      int stock = rnd.nextInt(501);
      products.save(new Product(name, sku, price, stock, c));
      if (i%1000==0) System.out.println("Seed produtos: "+i+"/"+seedProducts);
    }
  }
  private static String word(Random r){
    String[] base={"Alpha","Beta","Gamma","Delta","Epsilon","Sigma","Prime","Neo","Plus","Max","Ultra","Eco","Pro"};
    return base[r.nextInt(base.length)];
  }
}
