# Microservices Java (Spring Boot) â€” com Kafka, JWT, Observabilidade, CI e Helm + UI Bootstrap

ServiÃ§os:
- **catalog-service** (8081): produtos, categorias, reserva de estoque (assÃ­ncrona via Kafka); seed 10k/100.
- **order-service**   (8082): cria pedidos (assÃ­ncrono), recebe confirmaÃ§Ã£o/rejeiÃ§Ã£o via Kafka.
- **api-gateway**     (9000 externo): roteia /api/** para os serviÃ§os.
- **ui-service**      (8085): pÃ¡ginas HTML (Thymeleaf + **Bootstrap**) para listar **produtos** e **pedidos**.

Infra:
- **PostgreSQL** por serviÃ§o (catalog-db, order-db)
- **Kafka** single-node (KRaft) â€” tÃ³picos auto-criados
- **Prometheus** + **Grafana** (mÃ©tricas via `/actuator/prometheus`)
- **OpenTelemetry Collector** + **Jaeger** (tracing)

SeguranÃ§a:
- JWT via **OAuth2 Resource Server** (Keycloak). Para DEV Ã© possÃ­vel desabilitar com `SECURITY_DISABLED=true`.

CI/CD:
- **GitHub Actions** (`.github/workflows/build.yml`) â€” build Maven + Docker (Buildx).

Helm:
- **helm/** com charts bÃ¡sicos para k8s.

## Subir tudo (Docker)
```bash
docker compose build --no-cache
docker compose up -d
docker compose ps
# logs do gateway (atÃ© os serviÃ§os ficarem prontos):
docker compose logs -f api-gateway
```
UI (Bootstrap): <http://localhost:8085/>  
API (via gateway): <http://localhost:9000/api/products> â€¢ <http://localhost:9000/api/orders>

Prometheus: <http://localhost:9090>  
Grafana: <http://localhost:3000>  (login: admin / admin)  
Jaeger: <http://localhost:16686>  
Kafka broker: localhost:9092

## Testes rÃ¡pidos
```bash
# produtos via gateway
curl "http://localhost:9000/api/products?q=Alpha&page=0&size=10"

# criar pedido (assÃ­ncrono): retorna 202 com id; status serÃ¡ atualizado via eventos
curl -X POST http://localhost:9000/api/orders   -H "Content-Type: application/json"   -d '{"items":[{"productId":1,"qty":2},{"productId":2,"qty":1}]}'
```

## SeguranÃ§a (Keycloak/JWT)
- Configure `KEYCLOAK_ISSUER_URI` (ex.: `http://keycloak:8080/realms/meu-reino`) e `SECURITY_DISABLED=false` nos serviÃ§os.
- Para DEV, `SECURITY_DISABLED=true` (padrÃ£o) **nÃ£o exige** JWT.

## Observabilidade
- MÃ©tricas: `/actuator/prometheus` (Prometheus coleta automaticamente)
- Tracing: export para **otel-collector** via OTLP â†’ **Jaeger**

## VariÃ¡veis de Seed (catÃ¡logo)
- `SEED_CATEGORIES` (default 100)
- `SEED_PRODUCTS` (default 10000)

## Limpar
```bash
docker compose down -v
```

