package com.example.gateway.security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
public class SecurityConfig {
  @Value("${security.disabled:true}") boolean disabled;

  @Bean
  SecurityWebFilterChain web(ServerHttpSecurity http) {
    if (disabled) {
      http.csrf(ServerHttpSecurity.CsrfSpec::disable)
          .authorizeExchange(a -> a.anyExchange().permitAll());
      return http.build();
    }
    http.csrf(ServerHttpSecurity.CsrfSpec::disable)
        .authorizeExchange(a -> a.pathMatchers("/actuator/**").permitAll()
                                 .anyExchange().authenticated())
        .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()));
    return http.build();
  }
}
