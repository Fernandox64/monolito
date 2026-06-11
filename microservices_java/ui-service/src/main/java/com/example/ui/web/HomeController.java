package com.example.ui.web;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
public class HomeController {
  private final RestTemplate http = new RestTemplate();
  @Value("${app.gateway-base}") String gateway;

  private static final ParameterizedTypeReference<Map<String, Object>> PAGE_TYPE =
      new ParameterizedTypeReference<>() {};

  @GetMapping("/")
  public String home(){ return "index"; }

  @GetMapping("/products")
  public String products(@RequestParam(defaultValue="") String q,
                         @RequestParam(defaultValue="0") int page,
                         @RequestParam(defaultValue="20") int size,
                         Model model){
    String url = UriComponentsBuilder
        .fromHttpUrl(gateway + "/api/products")
        .queryParam("page", page)
        .queryParam("size", size)
        .queryParamIfPresent("q", q.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(q))
        .toUriString();
    Map<String, Object> pageData = fetchPage(url);
    model.addAttribute("items", getContent(pageData));
    model.addAttribute("q", q);
    model.addAttribute("queryParam", "q");
    model.addAttribute("queryValue", q);
    model.addAttribute("filterSuffix", buildFilterSuffix("q", q));
    addPagination(model, pageData, page, size);
    return "products";
  }

  @GetMapping("/categories")
  public String categories(@RequestParam(defaultValue="") String q,
                           @RequestParam(defaultValue="0") int page,
                           @RequestParam(defaultValue="20") int size,
                           Model model){
    String url = UriComponentsBuilder
        .fromHttpUrl(gateway + "/api/categories")
        .queryParam("page", page)
        .queryParam("size", size)
        .queryParamIfPresent("q", q.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(q))
        .toUriString();
    Map<String, Object> pageData = fetchPage(url);
    model.addAttribute("items", getContent(pageData));
    model.addAttribute("q", q);
    model.addAttribute("queryParam", "q");
    model.addAttribute("queryValue", q);
    model.addAttribute("filterSuffix", buildFilterSuffix("q", q));
    addPagination(model, pageData, page, size);
    return "categories";
  }

  @GetMapping("/orders")
  public String orders(@RequestParam(defaultValue="0") int page,
                       @RequestParam(defaultValue="20") int size,
                       @RequestParam(defaultValue="") String status,
                       Model model){
    String url = UriComponentsBuilder
        .fromHttpUrl(gateway + "/api/orders")
        .queryParam("page", page)
        .queryParam("size", size)
        .queryParamIfPresent("status", status.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(status))
        .toUriString();
    Map<String, Object> pageData = fetchPage(url);
    model.addAttribute("items", getContent(pageData));
    model.addAttribute("status", status);
    model.addAttribute("queryParam", "status");
    model.addAttribute("queryValue", status);
    model.addAttribute("filterSuffix", buildFilterSuffix("status", status));
    addPagination(model, pageData, page, size);
    return "orders";
  }

  private Map<String, Object> fetchPage(String url) {
    try {
      ResponseEntity<Map<String, Object>> response = http.exchange(url, HttpMethod.GET, null, PAGE_TYPE);
      return response.getBody() == null ? Collections.emptyMap() : response.getBody();
    } catch (RestClientException ex) {
      return Map.of(
          "content", Collections.emptyList(),
          "number", 0,
          "totalPages", 1,
          "totalElements", 0,
          "error", "Nao foi possivel carregar os dados pelo API Gateway. Verifique se gateway, catalog-service e order-service estao em execucao."
      );
    }
  }

  @SuppressWarnings("unchecked")
  private List<Map<String, Object>> getContent(Map<String, Object> pageData) {
    Object rawContent = pageData.get("content");
    if (rawContent instanceof List<?> list) {
      return (List<Map<String, Object>>) list;
    }
    return Collections.emptyList();
  }

  private void addPagination(Model model, Map<String, Object> pageData, int fallbackPage, int size) {
    int currentPage = asInt(pageData.get("number"), fallbackPage);
    int totalPages = Math.max(asInt(pageData.get("totalPages"), 1), 1);
    long totalItems = asLong(pageData.get("totalElements"), 0L);

    model.addAttribute("error", pageData.get("error"));
    model.addAttribute("page", currentPage);
    model.addAttribute("size", size);
    model.addAttribute("totalPages", totalPages);
    model.addAttribute("totalItems", totalItems);
    model.addAttribute("hasPrevious", currentPage > 0);
    model.addAttribute("hasNext", currentPage + 1 < totalPages);
    model.addAttribute("previousPage", Math.max(currentPage - 1, 0));
    model.addAttribute("nextPage", Math.min(currentPage + 1, totalPages - 1));
  }

  private int asInt(Object value, int fallback) {
    if (value instanceof Number n) return n.intValue();
    return fallback;
  }

  private long asLong(Object value, long fallback) {
    if (value instanceof Number n) return n.longValue();
    return fallback;
  }

  private String buildFilterSuffix(String paramName, String paramValue) {
    if (paramValue == null || paramValue.isBlank()) return "";
    String encoded = URLEncoder.encode(paramValue, StandardCharsets.UTF_8);
    return "&" + paramName + "=" + encoded;
  }
}
