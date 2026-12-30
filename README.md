# E-commerce API 🛒

[![CI - E-commerce API](https://github.com/ericvpereira/ecommerce-springboot/actions/workflows/ci.yml/badge.svg)](https://github.com/ericvpereira/ecommerce-springboot/actions/workflows/ci.yml)

API REST de e-commerce em **Java e Spring Boot**, com o fluxo de compra completo do catálogo ao pedido: autenticação JWT, produtos, categorias, carrinho, checkout e histórico de pedidos.

> **Status:** em evolução. Catálogo, autenticação, carrinho e pedidos estão implementados e cobertos por **93 testes automatizados**. Estoque e pagamento são os próximos passos.

## Funcionalidades

- **Autenticação:** cadastro e login com JWT, senhas protegidas por BCrypt e perfis `USER` e `ADMIN`
- **Catálogo:** CRUD de produtos e categorias, com escrita restrita a `ADMIN`
- **Busca:** filtros por nome, categoria e faixa de preço, com paginação e ordenação
- **Carrinho:** um por usuário, com inclusão, alteração de quantidade, remoção e limpeza
- **Pedidos:** checkout transacional que registra o preço do momento da compra e esvazia o carrinho
- **Isolamento de dados:** cada usuário consulta somente os próprios pedidos
- **Erros padronizados:** tratamento centralizado de exceções e validação das requisições

## Tecnologias

| Área | Ferramentas |
| --- | --- |
| Backend | Java 25, Spring Boot 4.1.1, Spring Web MVC, Bean Validation |
| Segurança | Spring Security, JWT (JJWT), BCrypt |
| Dados | PostgreSQL 17, Spring Data JPA, Flyway |
| Documentação | OpenAPI/Swagger (springdoc) |
| Testes | JUnit, Mockito, Spring Security Test, Testcontainers |
| Infraestrutura | Docker Compose, Maven Wrapper, GitHub Actions |

## Como executar

**Pré-requisitos:** JDK 25 e Docker com Docker Compose. O `docker-compose.yml` inicia somente o PostgreSQL.

### 1. Clone o projeto

```bash
git clone https://github.com/ericvpereira/ecommerce-springboot.git
cd ecommerce-springboot
```

### 2. Configure as variáveis de ambiente

| Variável | Descrição |
| --- | --- |
| `DB_URL` | URL JDBC do PostgreSQL |
| `DB_USERNAME` | Usuário do banco |
| `DB_PASSWORD` | Senha do banco |
| `JWT_SECRET` | Chave do JWT, em **Base64**, com pelo menos 32 bytes. **Obrigatória** |

As senhas abaixo servem apenas para desenvolvimento local.

**Linux/macOS:**

```bash
export DB_URL="jdbc:postgresql://localhost:5432/ecommerce"
export DB_USERNAME="postgres"
export DB_PASSWORD="postgres"
export JWT_SECRET="$(openssl rand -base64 32)"
```

**Windows (PowerShell):**

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/ecommerce"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="postgres"
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:JWT_SECRET=[Convert]::ToBase64String($bytes)
```

### 3. Inicie o banco e a aplicação

Use o mesmo terminal em que as variáveis foram definidas.

```bash
docker compose up -d
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd spring-boot:run`.

### 4. Abra a documentação interativa

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

### 5. Crie um administrador

Todo cadastro pela API recebe o perfil `USER`. Para cadastrar produtos e categorias, registre um usuário e promova-o no banco local:

```bash
docker exec ecommerce-db psql -U postgres -d ecommerce -c "UPDATE users SET role = 'ADMIN' WHERE email = 'maria@example.com';"
```

## Endpoints

Rotas protegidas exigem o cabeçalho `Authorization: Bearer <token>`. O token vale por 1 hora.

### Autenticação

| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| POST | `/auth/register` | Público | Cria uma conta |
| POST | `/auth/login` | Público | Autentica e devolve o JWT |

### Produtos

| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| GET | `/api/products` | Autenticado | Lista com filtros e paginação |
| GET | `/api/products/{id}` | Autenticado | Busca um produto |
| POST | `/api/products` | ADMIN | Cadastra um produto |
| PUT | `/api/products/{id}` | ADMIN | Atualiza um produto |
| DELETE | `/api/products/{id}` | ADMIN | Remove um produto |

Filtros opcionais: `nome`, `categoriaId`, `precoMin` e `precoMax`. Para filtrar por preço, envie **ambos** `precoMin` e `precoMax`.

```http
GET /api/products?nome=notebook&precoMin=1000&precoMax=5000&page=0&size=10
```

### Categorias

| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| GET | `/api/categories` | Autenticado | Lista categorias |
| GET | `/api/categories/{id}` | Autenticado | Busca uma categoria |
| POST | `/api/categories` | ADMIN | Cadastra uma categoria |
| PUT | `/api/categories/{id}` | ADMIN | Atualiza uma categoria |
| DELETE | `/api/categories/{id}` | ADMIN | Remove uma categoria sem produtos |

Excluir uma categoria com produtos associados devolve **409 Conflict**.

### Carrinho

| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| GET | `/api/cart` | Autenticado | Consulta o próprio carrinho |
| POST | `/api/cart/items` | Autenticado | Adiciona um produto |
| PUT | `/api/cart/items/{productId}` | Autenticado | Altera a quantidade |
| DELETE | `/api/cart/items/{productId}` | Autenticado | Remove um produto |
| DELETE | `/api/cart` | Autenticado | Esvazia o carrinho |

### Pedidos

| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| POST | `/api/orders/checkout` | Autenticado | Transforma o carrinho em pedido |
| GET | `/api/orders` | Autenticado | Lista os próprios pedidos, do mais recente ao mais antigo |
| GET | `/api/orders/{orderId}` | Autenticado | Consulta um pedido próprio |

## Exemplo de uso

**1. Criar a conta:** `POST /auth/register`

```json
{
  "nome": "Maria",
  "email": "maria@example.com",
  "password": "senha-de-teste"
}
```

**2. Entrar:** `POST /auth/login` com `email` e `password`. O JWT vem no campo `message` da resposta.

**3. Adicionar ao carrinho:** `POST /api/cart/items`, com um produto já cadastrado

```json
{
  "productId": 1,
  "quantidade": 2
}
```

**4. Finalizar a compra:** `POST /api/orders/checkout`, sem corpo.

## Testes e integração contínua

```bash
./mvnw test
```

No Windows, use `.\mvnw.cmd test`. O Docker precisa estar em execução, porque os testes de integração sobem um PostgreSQL real com Testcontainers.

A suíte cobre controllers, services, consultas dinâmicas, autorização por perfil e integração com o banco. O GitHub Actions a executa em cada `push` e `pull_request` para `main`.

## Estrutura do projeto

```text
src/main/java/com/eric/ecommerce/
├── config/          # Segurança e OpenAPI
├── controller/      # Endpoints REST
├── dto/             # Objetos de entrada e saída
├── exceptions/      # Exceções e tratamento global
├── model/           # Entidades
├── repository/      # Acesso a dados
├── security/        # Geração e validação de JWT
├── service/         # Regras de negócio
└── specification/   # Filtros dinâmicos de produtos

src/main/resources/db/migration/   # Migrations Flyway
```

## Próximos passos

- Controle de estoque no checkout
- Integração de pagamento e atualização do status do pedido
- Catálogo público para visitantes
- Tratamento da exclusão de produtos presentes em carrinhos ou pedidos
- Publicação em nuvem

---

**Autor:** [Eric Vieira](https://github.com/ericvpereira) · [LinkedIn](https://www.linkedin.com/in/ervp/) · [Phonebook, meu outro projeto](https://github.com/ericvpereira/springboot-phonebook)
