# Analise de Consistencia - Microservices Java vs Monolito

## Objetivo
Documentar o estado atual do projeto `microservices_java`, as correcoes aplicadas para rodar em `9000`, e os pontos de melhoria para comparacao justa com o monolito Django.

## Ajustes aplicados nesta sessao

1. Porta publica do API Gateway alterada para `9000`.
- Arquivo: `microservices_java/docker-compose.yml`
- De: `8080:8080`
- Para: `9000:8080`

2. Kafka integrado no `docker-compose.yml` principal.
- Antes: servico `kafka` estava apenas em `compose.kafka.yaml`, mas `catalog-service` e `order-service` dependiam de `kafka` no compose principal.
- Agora: definicao do servico `kafka` (Redpanda) foi adicionada no arquivo principal, reduzindo risco de subida incompleta.

3. Script de carga unificado corrigido para o microservico.
- Arquivo: `loadtest_k6.js`
- `BASE_URL` default do micro: `http://localhost:9000`
- `PATH_PRODUCTS` e `PATH_CATEGORIES` do micro corrigidos para `/api/products` e `/api/categories`.
- `PATH_ORDERS` do micro corrigido para `/api/orders` (antes estava `/api/orders/orders`).
- Validacao de status do `POST /api/orders` ajustada para `202` no micro (fluxo assincrono).

4. README do micro atualizado para porta `9000` nos exemplos de uso.
- Arquivo: `microservices_java/README.md`

5. Correcao de seguranca reativa no API Gateway.
- Arquivo: `microservices_java/api-gateway/src/main/java/com/example/gateway/security/SecurityConfig.java`
- Ajuste de `HttpSecurity` (stack servlet) para `ServerHttpSecurity` + `SecurityWebFilterChain` (stack WebFlux do Spring Cloud Gateway).

6. Correcao de exportacao de traces no OTel Collector.
- Arquivo: `microservices_java/observability/otel-collector.yml`
- Exportador `jaeger` trocado por `otlp` apontando para `jaeger:4317`.

7. Estabilizacao do gateway para benchmark.
- Arquivo: `microservices_java/docker-compose.yml`
- `MANAGEMENT_TRACING_ENABLED=false` no `api-gateway` para evitar falha de inicializacao por incompatibilidade de classes OTEL no classpath atual.

## Verificacao de consistencia realizada

- `docker compose -f microservices_java/docker-compose.yml config`: OK
- Compose agora resolve `kafka` internamente e publica gateway em `9000`.
- `GET /api/products`, `GET /api/categories`, `GET /api/orders` via `http://localhost:9000`: `200`.
- `POST /api/orders` via `http://localhost:9000`: `202`.

## Diferencas arquiteturais relevantes para comparacao

1. Semantica de criacao de pedido diferente
- Monolito: `POST /api/orders/` retorna `200/201` com calculo de total imediato.
- Micro: `POST /api/orders` retorna `202 Accepted` (processamento assincrono via Kafka).
- Implicacao: comparacao de latencia de POST deve considerar essa diferenca de contrato temporal.

2. Persistencia de total no micro
- No `order-service`, pedidos sao criados com `total=0` inicialmente no fluxo assincrono.
- Para comparacao funcional mais forte com monolito, idealmente o total final deveria ser conciliado em evento de confirmacao.

3. Paginacao
- Ambos usam paginacao (`page`/`size` no micro; `page`/`page_size` no monolito).
- Para comparacao justa, manter tamanho equivalente (20 itens).

## Melhorias recomendadas (prioridade)

1. Normalizar contrato externo de API para experimentacao
- Opcao A: adaptar gateway para expor resposta harmonizada com monolito.
- Opcao B: manter contratos distintos, mas documentar e tratar no k6 (ja parcialmente feito).

2. Medicao de confiabilidade end-to-end no micro
- Medir tempo ate estado final (`PENDING -> CONFIRMED/REJECTED`) por pedido, alem de `http_req_duration`.

3. Registrar metricas de infraestrutura em ambos os lados
- CPU/RAM por container durante cada cenario (monolito e micro).
- Persistir junto ao snapshot de resultados.

4. Repeticao estatistica por cenario
- Executar 3-5 rodadas por cenario e consolidar: media, mediana, p95, desvio padrao.

5. Suite de testes no micro
- Adicionar testes automatizados de contrato para:
  - `GET /api/products`
  - `GET /api/categories`
  - `GET /api/orders`
  - `POST /api/orders` (202 + mudanca de estado por evento)

## Comando sugerido para subir o micro em 9000

```bash
docker compose -f microservices_java/docker-compose.yml up -d --build
```

## Endpoints de referencia (micro)

- Gateway: `http://localhost:9000`
- Produtos: `http://localhost:9000/api/products?page=0&size=20`
- Categorias: `http://localhost:9000/api/categories?page=0&size=20`
- Pedidos: `http://localhost:9000/api/orders?page=0&size=20`

## Execucao paralela com monolito (validado)

- Monolito: `http://localhost:8000`
- Microservicos: `http://localhost:9000`
- Ambos responderam `200` em consulta de produtos durante esta sessao.
