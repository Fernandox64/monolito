# Resumo de Portas e Aplicacoes

Este documento resume as portas configuradas no projeto e apresenta um apanhado geral do trabalho desenvolvido na Monografia 2.

## Estado atual das portas

No momento da verificacao, nenhuma das portas principais do projeto apareceu como `LISTENING` no `netstat`. Isso indica que as aplicacoes do projeto nao estavam rodando localmente naquele momento.

Tambem foi tentado consultar os containers com `docker ps`, mas o Docker nao respondeu corretamente: houve erro de acesso ao arquivo de configuracao do Docker e o daemon/pipe do Docker nao estava disponivel.

Assim, as portas abaixo representam o que esta configurado nos arquivos `compose.yaml` e `microservices_java/docker-compose.yml`, ou seja, as portas esperadas quando os servicos forem iniciados.

## Monolito Django

| Aplicacao | Porta externa | Porta interna | URL |
|---|---:|---:|---|
| Django monolitico | `8000` | `8000` | `http://localhost:8000` |
| PostgreSQL do monolito | sem porta publica | `5432` | acessado internamente como `db:5432` |

### Endpoints principais

| URL | Tipo | Descricao |
|---|---|---|
| `http://localhost:8000/` | JSON | Links raiz da API |
| `http://localhost:8000/products/` | HTML | Pagina UI de produtos (Bootstrap) |
| `http://localhost:8000/categories/` | HTML | Pagina UI de categorias |
| `http://localhost:8000/orders/` | HTML | Pagina UI de pedidos |
| `http://localhost:8000/results/` | HTML | Pagina de resultados da monografia |
| `http://localhost:8000/admin/` | HTML | Django Admin |
| `http://localhost:8000/api/` | JSON | Raiz da REST API (DRF browsable) |
| `http://localhost:8000/api/products/` | JSON | REST API — lista paginada de produtos |
| `http://localhost:8000/api/categories/` | JSON | REST API — lista de categorias |
| `http://localhost:8000/api/orders/` | JSON | REST API — lista paginada de pedidos |
| `http://localhost:8000/api/results/` | JSON | REST API — snapshot de resultados experimentais |

Parametros de paginacao: `?page=1&page_size=20`

### Como subir

```bash
docker compose up --build
```

## Microservicos Java

| Aplicacao | Porta externa | Porta interna | URL |
|---|---:|---:|---|
| API Gateway | `9000` | `8080` | `http://localhost:9000` |
| Catalog Service | `8081` | `8081` | `http://localhost:8081` |
| Order Service | `8082` | `8082` | `http://localhost:8082` |
| UI Service | `8085` | `8085` | `http://localhost:8085` |
| Kafka / Redpanda | `9092` | `9092` | `localhost:9092` |
| Redpanda Admin/Metrics | `9644` | `9644` | `http://localhost:9644` |
| OpenTelemetry Collector gRPC | `4317` | `4317` | `localhost:4317` |
| OpenTelemetry Collector HTTP | `4318` | `4318` | `localhost:4318` |
| Jaeger UI | `16686` | `16686` | `http://localhost:16686` |
| Jaeger extra | `14250`, `14268`, `9411` | iguais | tracing/coleta |
| Prometheus | `9090` | `9090` | `http://localhost:9090` |
| Grafana | `3000` | `3000` | `http://localhost:3000` |

### Explicacao dos servicos de interface, mensageria e observabilidade

#### UI Service

O `ui-service` roda na porta `8085` e representa a camada visual dos microservicos. Ele e uma aplicacao Spring Boot com paginas HTML usando Thymeleaf e Bootstrap.

Sua funcao e oferecer uma interface web para consultar produtos, categorias e pedidos sem precisar chamar a API manualmente pelo navegador, Postman ou `curl`. Internamente, essa interface conversa com o `api-gateway`, que por sua vez encaminha as requisicoes para os servicos corretos.

No contexto da monografia, o `ui-service` ajuda a demonstrar que a arquitetura de microservicos nao e composta apenas por APIs isoladas. Ela tambem pode ter uma camada de apresentacao separada, consumindo os dados por meio do gateway.

URL principal:

- `http://localhost:8085`

#### Kafka / Redpanda

O Kafka, neste projeto implementado com Redpanda, roda na porta `9092`. Ele e o barramento de mensagens usado para comunicacao assincrona entre os microservicos.

Em vez de um servico chamar o outro diretamente para concluir todo o fluxo de negocio, os servicos podem publicar e consumir eventos. Por exemplo, quando um pedido e criado no `order-service`, um evento pode ser enviado para o Kafka. O `catalog-service` pode consumir esse evento para validar ou reservar estoque e depois publicar outro evento informando se o pedido foi confirmado ou rejeitado.

Esse modelo reduz acoplamento direto entre servicos, mas tambem aumenta a complexidade operacional. E necessario garantir que os eventos sejam publicados, consumidos, processados na ordem esperada e que falhas sejam tratadas corretamente.

Na monografia, esse ponto e importante porque mostra uma diferenca central em relacao ao monolito: no monolito, a chamada costuma acontecer dentro do mesmo processo; nos microservicos, parte da comunicacao pode atravessar rede, filas e eventos.

Porta principal:

- `localhost:9092`

#### Redpanda Admin/Metrics

A porta `9644` e usada pelo Redpanda para expor recursos administrativos e metricas internas.

Ela permite observar informacoes sobre o funcionamento do broker, como estado do cluster, metricas tecnicas e dados de saude do servico. No dia a dia do projeto, essa porta e menos usada pelo usuario final, mas e util para diagnostico e monitoramento.

No contexto academico, ela reforca que sistemas baseados em microservicos dependem de infraestrutura de apoio. Nao basta que a API esteja funcionando; tambem e preciso que a mensageria esteja saudavel.

URL:

- `http://localhost:9644`

#### OpenTelemetry Collector

O OpenTelemetry Collector recebe dados de observabilidade gerados pelas aplicacoes. Neste projeto, ele esta exposto em duas portas:

- `4317`: recebimento via protocolo OTLP/gRPC.
- `4318`: recebimento via protocolo OTLP/HTTP.

Na pratica, os servicos Java enviam informacoes de rastreamento para o collector. O collector centraliza esses dados e encaminha para ferramentas como o Jaeger.

Isso e importante porque, em microservicos, uma unica requisicao pode passar por varios componentes: gateway, servico de catalogo, servico de pedidos, Kafka e banco de dados. Sem rastreamento distribuido, fica dificil entender onde ocorreu lentidao ou falha.

No trabalho, o OpenTelemetry ajuda a mostrar a necessidade de observabilidade em arquiteturas distribuidas.

Portas:

- `localhost:4317`
- `localhost:4318`

#### Jaeger UI

O Jaeger UI roda na porta `16686` e fornece uma interface visual para consultar traces distribuidos.

Um trace mostra o caminho de uma requisicao dentro do sistema. Por exemplo, uma chamada feita ao `api-gateway` pode aparecer no Jaeger com seus passos internos, mostrando quanto tempo foi gasto em cada servico.

Isso ajuda a responder perguntas como:

- A lentidao ocorreu no gateway?
- O problema esta no `catalog-service`?
- O `order-service` demorou para responder?
- Alguma etapa da comunicacao entre servicos falhou?

Na comparacao com monolito, o Jaeger evidencia uma caracteristica dos microservicos: ha mais componentes envolvidos, entao tambem ha mais necessidade de rastrear o fluxo completo das requisicoes.

URL:

- `http://localhost:16686`

#### Jaeger extra

As portas `14250`, `14268` e `9411` sao portas adicionais usadas pelo Jaeger para receber dados de tracing em diferentes formatos/protocolos.

Elas nao sao, em geral, acessadas diretamente pelo usuario. Servem para integracao entre ferramentas de observabilidade, collectors e aplicacoes.

Resumo das funcoes:

- `14250`: recebimento de traces via gRPC.
- `14268`: recebimento de traces via HTTP.
- `9411`: compatibilidade com formato Zipkin.

No projeto, essas portas fazem parte da infraestrutura de tracing, permitindo que os dados coletados sejam enviados e consultados depois pela interface do Jaeger.

#### Prometheus

O Prometheus roda na porta `9090` e e responsavel por coletar metricas das aplicacoes e da infraestrutura.

Enquanto o Jaeger ajuda a enxergar o caminho de uma requisicao especifica, o Prometheus trabalha com metricas agregadas ao longo do tempo. Ele pode coletar dados como:

- quantidade de requisicoes;
- tempo de resposta;
- taxa de erro;
- consumo de recursos;
- metricas dos endpoints `/actuator/prometheus` dos servicos Spring Boot.

No contexto da monografia, o Prometheus e relevante porque permite observar o comportamento do sistema durante testes de carga. Ele ajuda a sustentar analises sobre desempenho, estabilidade e gargalos.

URL:

- `http://localhost:9090`

#### Grafana

O Grafana roda na porta `3000` e e usado para visualizar metricas em dashboards.

Ele normalmente consome dados do Prometheus e transforma esses dados em graficos, paineis e indicadores visuais. Enquanto o Prometheus armazena e consulta metricas, o Grafana facilita a interpretacao.

Durante os testes comparando monolito e microservicos, o Grafana pode ser usado para acompanhar visualmente:

- latencia;
- volume de requisicoes;
- taxa de erro;
- uso de CPU e memoria;
- comportamento dos servicos ao longo do tempo.

Na monografia, ele ajuda a apresentar os resultados de forma mais clara e visual.

URL:

- `http://localhost:3000`
- Login padrao configurado: `admin`
- Senha padrao configurada: `admin`

### Bancos dos microservicos

- `catalog-db`: PostgreSQL interno na porta `5432`, sem porta publica.
- `order-db`: PostgreSQL interno na porta `5432`, sem porta publica.

### Endpoints via API Gateway (porta 9000)

| URL | Metodo | Descricao |
|---|---|---|
| `http://localhost:9000/api/products` | GET | Lista paginada de produtos |
| `http://localhost:9000/api/categories` | GET | Lista de categorias |
| `http://localhost:9000/api/orders` | GET | Lista paginada de pedidos |
| `http://localhost:9000/api/orders` | POST | Criar pedido |

Parametros de paginacao: `?page=0&size=20`

### Endpoints UI Service (porta 8085)

| URL | Descricao |
|---|---|
| `http://localhost:8085/` | Pagina inicial |
| `http://localhost:8085/products` | Lista de produtos com busca e paginacao |
| `http://localhost:8085/categories` | Lista de categorias com busca e paginacao |
| `http://localhost:8085/orders` | Lista de pedidos com filtro por status e paginacao |

O UI Service consome o API Gateway internamente (`http://localhost:9000`).

### Como subir

```bash
cd microservices_java
docker compose up -d --build
```

## Apanhado geral do trabalho

O projeto compara duas arquiteturas para uma mesma ideia de sistema: um monolito em Django com PostgreSQL e uma versao em microservicos usando Java/Spring Boot.

No monolito, a aplicacao concentra catalogo, categorias, pedidos, API e paginas Bootstrap em um unico backend Django. Foram feitas melhorias importantes para deixar o experimento mais justo e robusto, incluindo paginacao dos produtos, ajuste dos serializers de pedidos, criacao transacional de pedidos, calculo de total no servidor, uso de `select_related` para reduzir consultas e testes basicos de API.

Nos microservicos, o sistema foi separado em componentes independentes:

- `catalog-service`: produtos, categorias e estoque.
- `order-service`: criacao e gestao de pedidos.
- `api-gateway`: entrada unica da API.
- `ui-service`: interface web em Thymeleaf/Bootstrap.
- Kafka/Redpanda: comunicacao assincrona entre pedido e catalogo.
- Prometheus, Grafana, OpenTelemetry e Jaeger: observabilidade.

## Comparacao observada

A comparacao registrada nos documentos mostra um ponto importante para a monografia: o monolito inicialmente parecia lento porque retornava muitos dados sem paginacao. Depois da paginacao, o resultado melhorou muito, chegando a aproximadamente `p95 ~= 29 ms` e `0%` de erro no teste citado.

Os microservicos apresentaram boa latencia nas rotas funcionais, mas em alguns testes houve falhas em `GET orders`. Isso evidencia o custo extra de contratos, gateway, roteamento e integracao entre servicos.

## Conclusao resumida

O trabalho mostra que microservicos podem entregar boa performance e melhor separacao de responsabilidades, mas exigem mais maturidade operacional. O monolito, por ser mais simples e ter menos pontos de falha, tende a ser mais estavel em cenarios menores ou controlados, especialmente quando a API esta bem desenhada com paginacao e contratos corretos.
