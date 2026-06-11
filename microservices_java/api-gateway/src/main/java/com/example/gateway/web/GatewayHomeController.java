package com.example.gateway.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class GatewayHomeController {

  @GetMapping("/")
  public Map<String, Object> home() {
    Map<String, String> endpoints = new LinkedHashMap<>();
    endpoints.put("products", "/api/products?page=0&size=20");
    endpoints.put("categories", "/api/categories?page=0&size=20");
    endpoints.put("orders", "/api/orders?page=0&size=20");
    endpoints.put("actuator", "/actuator");
    endpoints.put("ui", "http://localhost:8085");

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("service", "api-gateway");
    response.put("status", "running");
    response.put("description", "Gateway dos microservicos Java. Use os endpoints /api/* para acessar catalogo e pedidos.");
    response.put("endpoints", endpoints);
    return response;
  }
}
