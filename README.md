# shapeless-shop

API REST de uma loja com catálogo de produtos sem esquema fixo, desenvolvida com Kotlin, Spring Boot e MongoDB.

Cada produto tem um `type` livre e uma lista de atributos (`attrs`) com nome, valor e unidade opcional, então celulares, livros e camisetas convivem na mesma coleção sem uma tabela por tipo. Em cima desse catálogo o projeto tem variantes com estoque e preço, busca por atributo, reviews, pedidos com snapshot e relatórios por aggregation. Os detalhes de cada funcionalidade ficam na [Documentação Adicional](#documentação-adicional).

---

## Estrutura do Projeto

O código é organizado **por funcionalidade**: cada pacote tem as suas camadas (`controller`, `service`, `repository`, `domain`, `dto`, `exception`).

```
src/main/kotlin/dev/rogerbertan/shapeless_shop
├── product          # produtos, variantes, estoque, preço e busca por atributo
│   ├── controller   # ProductController, VariantController e tratamento de erros
│   ├── domain       # Product, Variant, Attr e regras de validação
│   ├── dto          # corpos das requisições
│   ├── exception
│   ├── migration    # migração que dá preço às variantes antigas
│   ├── repository   # repositórios e criação de índices
│   ├── seed         # dados de exemplo do perfil dev
│   └── service
├── review           # reviews e resumo de nota no produto
├── order            # pedidos com snapshot e baixa de estoque em transação
└── report           # relatórios calculados por aggregation
```

Os testes em `src/test/kotlin` seguem a mesma divisão. Os testes de integração terminam em `IT`.

---

## Stack do Projeto

| Tecnologia | Versão | Justificativa |
|------------|--------|---------------|
| Kotlin | 2.4.21 | Linguagem do projeto, com null safety e data classes para o domínio |
| Java (toolchain) | 25 | JVM usada para compilar e rodar |
| Spring Boot | 4.2.0 | Web MVC, validação, Problem Details e integração com MongoDB |
| MongoDB | `mongo:latest` | Documentos flexíveis para atributos sem esquema fixo, aggregations e transações |
| Gradle | 9.9.3 | Build com Kotlin DSL, via wrapper |
| Docker Compose | — | Sobe o MongoDB como replica set de um nó |
| Testcontainers | gerenciado pelo Spring Boot | MongoDB real nos testes de integração |

---

## Dependências

| Dependência | Descrição | Artefato |
|-------------|-----------|----------|
| Spring Web MVC | Controllers REST | `spring-boot-starter-webmvc` |
| Spring Data MongoDB | Repositórios, `MongoTemplate`, aggregations e transações | `spring-boot-starter-data-mongodb` |
| Bean Validation | Validação dos corpos das requisições | `spring-boot-starter-validation` |
| Actuator | Health check e métricas | `spring-boot-starter-actuator` |
| Jackson Kotlin | Serialização de classes Kotlin | `jackson-module-kotlin` |
| Kotlin Reflect | Reflexão exigida pelo Spring | `kotlin-reflect` |
| DevTools | Restart automático em desenvolvimento | `spring-boot-devtools` |
| Docker Compose support | Sobe o `compose.yaml` junto com a aplicação | `spring-boot-docker-compose` |
| JUnit 5 | Testes | `kotlin-test-junit5` |
| MockK | Mocks nos testes unitários | `mockk-jvm` |
| REST Assured | Testes de integração da API | `rest-assured`, `kotlin-extensions`, `json-path-gpath` |
| Testcontainers | MongoDB em container nos testes | `testcontainers-junit-jupiter`, `testcontainers-mongodb`, `spring-boot-testcontainers` |
| JaCoCo | Cobertura de testes | plugin `jacoco` |
| PIT | Testes de mutação | plugin `info.solidsoft.pitest` |

---

## Arquivos de Configuração

- `build.gradle.kts` — dependências, toolchain, regras de cobertura do JaCoCo e configuração do PIT
- `settings.gradle.kts` — nome do projeto
- `compose.yaml` — MongoDB como replica set `rs0`, na porta `27017`, sem senha
- `src/main/resources/application.yaml` — Problem Details, `BigDecimal` como `Decimal128` no MongoDB e opções do Jackson
- `gradle/wrapper/` — versão fixa do Gradle

---

## Subindo a aplicação

### 1. Clone o repositório

```bash
git clone git@github.com:rogerbertan/shapeless-shop.git
cd shapeless-shop
```

### 2. Rode a aplicação

Com o Docker rodando:

```bash
./gradlew bootRun
```

O `spring-boot-docker-compose` sobe o MongoDB do `compose.yaml` antes da aplicação. O `bootRun` usa o perfil `dev` por padrão. Para escolher outro perfil, use `-Pprofile=<nome>`.

> No perfil `dev`, com a coleção `products` vazia, o seed grava 3 produtos de exemplo e mais 50.000 produtos gerados.

A API fica em `http://localhost:8080`, e o health check em `http://localhost:8080/actuator/health`.

---

## Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/api/v1/products` | Cria um produto |
| `GET` | `/api/v1/products?attr=&op=&value=` | [Busca por atributo](docs/product-search.md) |
| `POST` | `/api/v1/products/{productId}/variants` | Adiciona uma variante |
| `PATCH` | `/api/v1/products/{productId}/variants/{sku}/stock` | Ajusta o estoque da variante |
| `PATCH` | `/api/v1/products/{productId}/variants/{sku}/price` | [Troca o preço da variante](docs/variant-price.md) |
| `POST` | `/api/v1/products/{productId}/reviews` | [Cria uma review](docs/reviews.md) |
| `GET` | `/api/v1/products/{productId}/reviews` | [Lista as reviews do produto](docs/reviews.md) |
| `POST` | `/api/v1/orders` | [Cria um pedido](docs/orders.md) |
| `GET` | `/api/v1/orders` | [Lista os pedidos](docs/orders.md) |
| `GET` | `/api/v1/orders/{orderId}` | [Busca um pedido](docs/orders.md) |
| `GET` | `/api/v1/reports/average-price-by-type` | [Preço médio por tipo](docs/reports.md) |
| `GET` | `/api/v1/reports/sales-by-product` | [Vendas por produto](docs/reports.md) |

Os erros respondem no formato Problem Details (RFC 9457).

---

## Testes e qualidade

```bash
./gradlew test     # testes unitários e de integração (precisa do Docker)
./gradlew check    # testes + cobertura mínima de 80% de linhas e branches
./gradlew pitest   # testes de mutação, com limite de 80%
```

- Relatório de cobertura: `build/reports/jacoco/test/html/index.html`
- Relatório de mutação: `build/reports/pitest/index.html`

---

## Documentação Adicional

### Funcionalidades

- **[Busca por atributo](docs/product-search.md)** — operadores, regras de comparação e erros
- **[Preço da variante](docs/variant-price.md)** — formato do preço, troca de preço e migração
- **[Reviews](docs/reviews.md)** — criação, listagem e resumo de nota no produto
- **[Pedidos](docs/orders.md)** — snapshot de nome e preço, transação e retentativas
- **[Relatórios](docs/reports.md)** — preço médio por tipo e vendas por produto

### Experimentos

- **[O efeito do índice de atributos no `explain()`](docs/attribute-index-explain.md)**
