# Monografia BCC393 — Comparação Monolítico vs Microsserviços em E-commerce

**Autor:** Fernando Martins Rodrigues da Silva  
**Instituição:** Universidade Federal de Ouro Preto (UFOP)  
**Ano:** 2026

Repositório do Trabalho de Conclusão de Curso que compara experimentalmente duas arquiteturas de software em uma plataforma de e-commerce: um **monolito em Django** e uma solução em **microsserviços Java (Spring Boot)**.

---

## Estrutura do repositório

```
.
├── monolito_django_postgres_full/   # Protótipo monolítico (Django + PostgreSQL)
├── microservices_java/              # Protótipo em microsserviços (Java/Spring Boot)
├── documentacao/                    # Monografia, artigo científico e resumos
├── loadtest_k6.js                   # Script de carga k6 (ambas arquiteturas)
└── README.md
```

---

## O que cada protótipo faz

### Monolítico (Django)

Aplicação única que centraliza todas as funcionalidades em um único processo Python:

- **Catálogo de produtos** com paginação (20 itens por página, 10.000 produtos no banco)
- **Categorias** de produtos
- **Pedidos** com criação transacional e cálculo de total no servidor
- **API REST** completa (Django REST Framework)
- **Interface web** com Bootstrap para navegar produtos, categorias e pedidos
- **Painel administrativo** Django Admin
- **Página de resultados** da monografia com dados dos experimentos

Toda a aplicação e o banco de dados rodam em 2 containers Docker (web + PostgreSQL).

### Microsserviços (Java/Spring Boot)

Sistema decomposto em serviços independentes, cada um com seu próprio banco de dados:

| Serviço | Responsabilidade |
|---|---|
| `catalog-service` | Catálogo de produtos e categorias (10.000 produtos, 100 categorias) |
| `order-service` | Criação e gestão de pedidos |
| `api-gateway` | Ponto único de entrada da API, roteamento entre serviços |
| `ui-service` | Interface web (Thymeleaf + Bootstrap) |
| `kafka/redpanda` | Comunicação assíncrona entre order-service e catalog-service |
| `prometheus` | Coleta de métricas dos serviços |
| `grafana` | Dashboards de monitoramento |
| `jaeger` | Rastreamento distribuído de requisições |
| `otel-collector` | Coleta e encaminhamento de telemetria |

---

## Pré-requisitos

- [Docker](https://www.docker.com/) com Docker Compose (v2+)
- [k6](https://k6.io/) para rodar os testes de carga (opcional)
- Mínimo **4 GB de RAM** para o monolítico, **8 GB** para os microsserviços

---

## Como rodar — Monolítico Django

```bash
cd monolito_django_postgres_full

# Cria o arquivo de variáveis de ambiente
cp .env.example .env

# Sobe os containers (build + start)
docker compose up --build
```

Aguarde a mensagem `Iniciando servidor Django...` nos logs.

### Portas — Monolítico

| Serviço | Porta | URL |
|---|---|---|
| Django (API + UI) | `8000` | http://localhost:8000 |
| PostgreSQL | interno | `db:5432` (sem acesso externo) |

### Endpoints — Monolítico

| URL | Tipo | Descrição |
|---|---|---|
| `http://localhost:8000/` | JSON | Raiz da API |
| `http://localhost:8000/api/products/` | JSON | Lista paginada de produtos |
| `http://localhost:8000/api/categories/` | JSON | Lista de categorias |
| `http://localhost:8000/api/orders/` | JSON | Lista paginada de pedidos |
| `http://localhost:8000/products/` | HTML | Interface web — produtos |
| `http://localhost:8000/categories/` | HTML | Interface web — categorias |
| `http://localhost:8000/orders/` | HTML | Interface web — pedidos |
| `http://localhost:8000/results/` | HTML | Resultados da monografia |
| `http://localhost:8000/admin/` | HTML | Django Admin |

Paginação: `?page=1&page_size=20`

### Parar o monolítico

```bash
docker compose down
```

---

## Como rodar — Microsserviços Java

```bash
cd microservices_java

# Sobe todos os serviços (leva 2-4 minutos no primeiro build)
docker compose up -d --build

# Acompanhar os logs
docker compose logs -f catalog-service order-service api-gateway
```

Aguarde todos os serviços mostrarem `Started ... in X seconds` nos logs.

> O `catalog-service` popula automaticamente o banco com **10.000 produtos** e **100 categorias** na primeira inicialização.

### Portas — Microsserviços

| Serviço | Porta externa | Descrição |
|---|---|---|
| **API Gateway** | `9000` | Entrada principal da API |
| Catalog Service | `8081` | API de produtos e categorias |
| Order Service | `8082` | API de pedidos |
| UI Service | `8085` | Interface web |
| Grafana | `3000` | Dashboards (login: `admin` / `admin`) |
| Prometheus | `9090` | Métricas |
| Jaeger UI | `16686` | Rastreamento distribuído |
| Kafka (Redpanda) | `9092` | Broker de mensagens |
| OTel Collector gRPC | `4317` | Telemetria |
| OTel Collector HTTP | `4318` | Telemetria |

> Use **sempre a porta `9000` (API Gateway)** para acessar a API. As portas individuais dos serviços (8081, 8082) são para desenvolvimento e diagnóstico.

### Endpoints via API Gateway (porta 9000)

| URL | Método | Descrição |
|---|---|---|
| `http://localhost:9000/api/products` | GET | Lista paginada de produtos |
| `http://localhost:9000/api/categories` | GET | Lista de categorias |
| `http://localhost:9000/api/orders` | GET | Lista paginada de pedidos |
| `http://localhost:9000/api/orders` | POST | Criar pedido |

Paginação: `?page=0&size=20`

### Endpoints da Interface Web (porta 8085)

| URL | Descrição |
|---|---|
| `http://localhost:8085/` | Página inicial |
| `http://localhost:8085/products` | Produtos com busca e paginação |
| `http://localhost:8085/categories` | Categorias |
| `http://localhost:8085/orders` | Pedidos com filtro por status |

### Parar os microsserviços

```bash
docker compose down
```

---

## Como rodar os testes de carga (k6)

Instale o k6: https://k6.io/docs/get-started/installation/

### Monolítico

```bash
k6 run --vus 10 --duration 60s loadtest_k6.js
```

### Microsserviços

Edite a variável `BASE_URL` no `loadtest_k6.js` para `http://localhost:9000` ou passe via flag:

```bash
k6 run --vus 10 --duration 60s -e BASE_URL=http://localhost:9000 loadtest_k6.js
```

---

## Resultados experimentais (cenário C2 — 10 VUs, 60 s)

| Métrica | Monolítico (Django) | Microsserviços (Java) |
|---|---|---|
| Requisições totais | 2.597 | 2.839 |
| Throughput | 43,13 req/s | 47,17 req/s |
| Latência p95 | 53,65 ms | 18,56 ms |
| Taxa de erro | 0% | 0% |
| RAM média | 176,7 MB | 2.572,3 MB |
| CPU média (soma) | 96,3% | 154,3% |

Os microsserviços apresentaram latência p95 **2,9× menor**, mas consumiram **14,5× mais RAM**.

---

## Testes automatizados (microsserviços)

Os serviços Java possuem testes unitários de camada web (`@WebMvcTest`):

```bash
# catalog-service (3 testes)
cd microservices_java/catalog-service
docker run --rm -v "$PWD:/workspace" -v "$HOME/.m2:/root/.m2" -w /workspace maven:3.9-eclipse-temurin-17 mvn clean test

# order-service (3 testes)
cd microservices_java/order-service
docker run --rm -v "$PWD:/workspace" -v "$HOME/.m2:/root/.m2" -w /workspace maven:3.9-eclipse-temurin-17 mvn clean test
```

Resultado esperado: `Tests run: 3, Failures: 0` em cada serviço.

---

## Documentação

| Arquivo | Descrição |
|---|---|
| `documentacao/monografia.tex` | Monografia completa (LaTeX) |
| `documentacao/artigo.tex` | Artigo científico (formato SBC) |
| `documentacao/resumo_trabalho_realizado.md` | Resumo de tudo que foi implementado |
