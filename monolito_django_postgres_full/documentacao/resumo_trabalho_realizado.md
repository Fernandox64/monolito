# Resumo do Trabalho Realizado — Monografia BCC393 (2026-1)

**Data:** 11 de junho de 2026  
**Autor:** Fernando Martins Rodrigues da Silva  
**Tema:** Comparação experimental entre arquitetura monolítica (Django) e microsserviços (Java/Spring Boot) em plataforma de e-commerce

---

## 1. Experimentos de carga com k6

### Problema inicial
O endpoint de produtos do monólito retornava **10.000 itens** por resposta (sem paginação), distorcendo completamente as métricas: p95 de **5,41 s** e throughput de **0,18 req/s**. Os resultados eram incomparáveis com os microsserviços.

### Solução aplicada
Habilitada paginação de 20 itens no monólito. Após a correção:
- p95 caiu de 5.410 ms para **29,14 ms** (redução de ~186×)
- throughput subiu de 0,18 para **4,44 req/s**

### Cenários executados

| Cenário | Arquitetura | Config | Req. | Throughput | p95 | Erro |
|---|---|---|---|---|---|---|
| C0 (baseline) | Monólito | 1 VU, 5s | 23 | 4,44 req/s | 29,14 ms | 0% |
| C0 | Microsserviços | 1 VU, 5s | — | — | — | — |
| C2 | Monólito | 10 VUs, 60s | 2.597 | 43,13 req/s | 53,65 ms | 0% |
| C2 | Microsserviços | 10 VUs, 60s | 2.839 | 47,17 req/s | 18,56 ms | 0% |

> O cenário C0 dos microsserviços não foi executado (comparação feita no C2 que é o cenário relevante).

---

## 2. Coleta de uso de recursos (docker stats)

Métricas coletadas via `docker stats` durante o cenário C2 (10 VUs, 60s).

| Métrica | Monolítico | Microsserv. (todos) | Microsserv. (negócio*) |
|---|---|---|---|
| CPU média [%] | 96,3 | 154,3 | 150,2 |
| CPU máxima [%] | 125,9 | 200,9 | 199,8 |
| RAM média [MB] | 176,7 | 2.572,3 | 1.903,0 |
| RAM máxima [MB] | 180,9 | 2.578,5 | 1.909,3 |

\* Negócio: apenas `catalog-service`, `order-service`, `api-gateway` e bancos PostgreSQL. Exclui Kafka, Prometheus, Grafana e Jaeger.

### Principais conclusões dos dados de recursos
- O monólito é **14,5× mais eficiente em RAM** (176,7 MB vs 2.572,3 MB)
- Os microsserviços consomem **1,6× mais CPU** somada
- Os microsserviços têm latência p95 **2,89× menor** (18,56 ms vs 53,65 ms)
- Ambas as arquiteturas operam com **taxa de erro nula** no C2

---

## 3. Testes funcionais automatizados — Java (microsserviços)

### Problema inicial
Os serviços Java não tinham testes. O ambiente de execução (container Docker de runtime) não possui Maven instalado.

### Solução: Maven via Docker
Execução dos testes usando a imagem oficial `maven:3.9-eclipse-temurin-17` montando o código-fonte como volume.

```powershell
docker run --rm `
  -v "<caminho>/catalog-service:/workspace" `
  -v "$env:USERPROFILE\.m2:/root/.m2" `
  -w /workspace `
  maven:3.9-eclipse-temurin-17 `
  mvn clean test
```

### Testes criados e corrigidos

#### catalog-service — `CatalogApiTest.java`
3 testes `@WebMvcTest` cobrindo `ProductController` e `CategoryController`:

| Teste | Endpoint | Resultado esperado |
|---|---|---|
| `getProducts_returns200WithPagedResponse` | `GET /api/products` | 200, lista paginada |
| `getProducts_withSearch_returns200` | `GET /api/products?q=teste` | 200, filtro por busca |
| `getCategories_returns200WithPagedResponse` | `GET /api/categories` | 200, lista paginada |

**Resultado:** ✅ 3/3 passando

#### order-service — `OrderApiTest.java`
3 testes `@WebMvcTest` cobrindo `OrderController`:

| Teste | Endpoint | Resultado esperado |
|---|---|---|
| `postOrder_validPayload_returns202` | `POST /api/orders` | 202 Accepted |
| `postOrder_emptyItems_returns400` | `POST /api/orders` (items: []) | 400 Bad Request |
| `getOrders_returns200WithPagedResponse` | `GET /api/orders` | 200, lista paginada |

**Resultado:** ✅ 3/3 passando

### Bugs corrigidos durante o processo

#### Bug 1 — Inferência de tipo no `PageImpl<>`
```java
// Antes (PageImpl<Object> — erro de compilação em alguns contextos):
var page = new PageImpl<>(List.of(), Pageable.ofSize(20), 0);

// Depois (tipo explícito):
var page = new PageImpl<Product>(List.of(), Pageable.ofSize(20), 0);
```

#### Bug 2 — HTTP 401 nos testes (Spring Security ativo)
`@WebMvcTest` não carrega beans `@Configuration` regulares. O `SecurityConfig` da aplicação (que tem `security.disabled=true` por padrão) não era carregado, e a auto-configuração padrão do Spring Security assumia o controle exigindo autenticação.

**Solução:** `@AutoConfigureMockMvc(addFilters = false)` na classe de teste — desabilita todos os servlet filters (incluindo segurança) no MockMvc sem precisar de dependências adicionais.

```java
@WebMvcTest(
    controllers = {ProductController.class, CategoryController.class},
    excludeAutoConfiguration = OAuth2ResourceServerAutoConfiguration.class
)
@AutoConfigureMockMvc(addFilters = false)
class CatalogApiTest { ... }
```

#### Bug 3 — Validação Bean não executava no order-service
O `@NotEmpty` em `CreateOrderRequest.items` não disparava porque `spring-boot-starter-validation` não estava no `pom.xml`. Em Spring Boot 2.3+, o Hibernate Validator precisa ser declarado explicitamente.

**Solução:** adicionado ao `order-service/pom.xml`:
```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

Isso também corrigiu um bug real de produção: pedidos com `items: []` eram aceitos (202) em vez de rejeitados (400).

---

## 4. Atualização da monografia (`documentacao/monografia.tex`)

Todas as seções foram atualizadas com dados reais medidos nos experimentos. As seções anteriores continham valores ilustrativos ou placeholders.

### Seções atualizadas

| Seção | O que foi alterado |
|---|---|
| **Resumo** | Substituídos valores genéricos pelos dados medidos: p95 18,56 ms vs 53,65 ms, RAM 176,7 MB vs 2.572,3 MB, CPU 96,3% vs 154,3% |
| **`tab:comparacao-cenarios-k6`** | Corrigida descrição de "50 VUs" para "10 VUs"; 3 linhas com `0 reqs / --` substituídas pelos dados reais do C2 |
| **`tab:recursos-uso`** *(nova tabela)* | Adicionada tabela comparando CPU e RAM (média e máxima) para monólito vs microsserviços (todos e apenas negócio) |
| **`tab:desempenho-exemplo`** | Substituídos valores ilustrativos (250ms, 950ms) pelos dados reais do C2: latência média, p95, throughput, erros, CPU |
| **Parágrafo C0** | Reescrito: cenário executado apenas no monólito como baseline; comparação fica no C2 |
| **Parágrafo C2** | Reescrito com números reais: 2.597 vs 2.839 reqs, diferença 2,89× em latência, fator 14,5× em RAM |
| **Interpretação comparativa** | Reescrita com 4 itens: paginação como pré-condição, latência/throughput, eficiência de RAM, implicação TCO |
| **Limitações observadas** | Removida referência a "testes não executados"; substituída pelos resultados: 6 testes Java passando + reconhecimento das limitações reais restantes |
| **Conclusões** | Atualizada com números medidos: 2,9× menor p95, 14,5× mais RAM, 1,6× mais CPU; adicionada menção aos 6 testes unitários |
| **Trabalhos futuros** | Atualizado para focar em carga elevada (C1, 50+ VUs), análise detalhada de TCO e otimização JVM/GraalVM |

---

## 5. Estado atual do projeto

### O que funciona
- ✅ Monólito Django com paginação e métricas de desempenho coletadas
- ✅ Microsserviços Java com testes unitários passando (6/6)
- ✅ Testes k6 executados (C0 monólito, C2 ambas arquiteturas)
- ✅ Coleta de CPU/RAM via `docker stats`
- ✅ Monografia com todos os dados reais inseridos

### Limitações que permanecem
- Cenário C0 dos microsserviços não foi executado
- Sem cenários de alta carga (C1: 30–50+ VUs) para encontrar ponto de saturação
- Análise de TCO baseada em estimativas, não em dados reais de produção
- Sem integração contínua (CI) para execução automática dos testes
- Sem análise formal de cobertura de linha de código (coverage) em nenhum dos protótipos

### Próximos passos sugeridos
1. Executar cenários C1 (30–50 VUs) para identificar o ponto onde o monólito começa a degradar
2. Adicionar warmup JVM de 30–60s a 1–2 VUs antes do C2 nos microsserviços para comparação mais justa
3. Configurar pipeline de CI (GitHub Actions) para executar os testes Java automaticamente
4. Análise de cobertura com JaCoCo no catalog-service e order-service
