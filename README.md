## Placar Eletrônico em Tempo Real

Aplicação RESTful para gestão de placar eletrônico com atualização em tempo real, cache e mensageria.

### Visão Geral
- **Domínio**: Times e Placar com `hash_id` público seguro.
- **Tempo real**: Pontuações publicam eventos no RabbitMQ; consumidor atualiza o Redis.
- **Persistência**: PostgreSQL com procedures que manipulam JSONB.
- **Segurança**: Autenticação via JWT (Bearer). Registro e login públicos; demais endpoints protegidos.
- **Documentação**: OpenAPI + Swagger UI.

### Arquitetura (alto nível)
- API JAX-RS (Jakarta EE/Payara)
- JPA (EclipseLink) + DataSource `jdbc/placarDS`
- PostgreSQL (tabelas e procedures)
- RabbitMQ (fila `placar_eventos`)
- Redis (cache de placar `placar:{hash_id}`)

### Stack Técnica
- Java 17, Jakarta EE 10 (JAX-RS, CDI, JPA)
- Payara Server 6
- PostgreSQL 16 (JSONB + PL/pgSQL)
- RabbitMQ 3 (management)
- Redis 7
- MicroProfile OpenAPI (endpoint `/openapi`) + Swagger UI
- Flyway (migrações)
- JUnit 5 + Mockito

### Funcionalidades
- CRUD de Times (nome único; logo como URL/Base64)
- Placar: iniciar, pontuar, consultar, finalizar/remover
- Atualização em tempo real (AMQP → Redis)
- Cache Redis consultado primeiro em GET do placar
- Autenticação JWT com endpoints públicos de registro e login

---

## Endpoints

Base: `http://localhost:8080/placar/api`

### Autenticação
- POST `/auth/register`
  - Body: `{ "username": "user", "password": "pass" }`
  - 201 Created, retorna `{ id, username }`
- POST `/auth/login`
  - Body: `{ "username": "user", "password": "pass" }`
  - 200 OK, retorna `{ token, token_type: "Bearer" }`
- Uso: `Authorization: Bearer <token>`

### Times
- POST `/time`
  - Body: `{ "nome": "Time A", "logo": "http://..." }`
  - Regras: nome único
- GET `/time` → lista completa
- GET `/time/{id}` → 200/404
- PUT `/time/{id}` → atualiza nome/logo (valida nome único)
- DELETE `/time/{id}` → 204/404

### Placar
- POST `/placar/iniciar`
  - Body: `{ "timeDaCasaId": 1, "timeVisitanteId": 2 }`
  - 200 OK: `{ "hash_id": "...", "status": "ATIVO" }`
  - Efeitos: cria registro via `sp_inicia_placar`, popula cache Redis
- POST `/placar/pontuar/{hash_id}`
  - Body: `{ "lado": "CASA|VISITANTE", "delta": 1 }`
  - 202 Accepted: chama `sp_atualiza_placar` e publica evento em `placar_eventos`
- GET `/placar/{hash_id}`
  - Consulta cache Redis primeiro; fallback no PostgreSQL
- DELETE `/placar/{hash_id}`
  - Chama `sp_finaliza_placar` e remove cache

### Swagger / OpenAPI
- Swagger UI: `http://localhost:8080/placar/api/swagger-ui`
- OpenAPI: `http://localhost:8080/placar/api/openapi`

---

## Modelagem de Dados (resumo)
- `time(id, nome, logo, created_at)`
- `placar(id, hash_id, time_da_casa jsonb, time_visitante jsonb, data_inicio, status)`
- `app_user(id, username, password_hash, created_at)`

### Procedures PostgreSQL
- `sp_inicia_placar(p_time_casa jsonb, p_time_visitante jsonb) returns varchar` → insere e retorna `hash_id`
- `sp_atualiza_placar(p_hash varchar, p_lado varchar, p_delta int)` → incrementa pontos (CASA/VISITANTE)
- `sp_finaliza_placar(p_hash varchar)` → marca FINALIZADO e remove registro

### Mensageria e Cache
- Fila: `placar_eventos`
- Evento exemplo:
```json
{ "event": "pontuar", "hash_id": "abc123", "lado": "CASA", "delta": 1 }
```
- Chave Redis: `placar:{hash_id}`
```json
{
  "hash_id": "abc123",
  "time_da_casa": { "id": 1, "nome": "A", "logo": "...", "pontos": 10 },
  "time_visitante": { "id": 2, "nome": "B", "logo": "...", "pontos": 8 },
  "status": "ATIVO"
}
```

---

## Como Executar

### Requisitos
- Java 17+, Maven 3.9+, Docker e Docker Compose

### Build (opcional)
O Dockerfile faz build multi-stage e já compila o WAR internamente. Caso queira compilar localmente (forçando Maven Central e ignorando mirrors locais):
```bash
mvn -s .mvn/settings.xml clean package -DskipTests
```

### Subir ambiente completo
```bash
docker compose build --no-cache
docker compose up -d
```

### Serviços
- App (Payara): `http://localhost:8080/placar`
- Swagger UI: `http://localhost:8080/placar/api/swagger-ui`
- OpenAPI: `http://localhost:8080/placar/api/openapi`
- PostgreSQL: `localhost:5434` (db: placar, user: placar, pass: placar)
- RabbitMQ Mgmt: `http://localhost:15672` (guest/guest)
- Redis: `localhost:6379`

### Variáveis de Ambiente (principais)
- Observação: a porta EXTERNA (host) é 5434, mas entre containers (rede Docker) o Postgres expõe 5432.
- `DB_HOST=db`, `DB_PORT=5432`, `DB_NAME=placar`, `DB_USER=placar`, `DB_PASSWORD=placar`
- `RABBITMQ_HOST=rabbitmq`, `RABBITMQ_PORT=5672`
- `REDIS_HOST=redis`, `REDIS_PORT=6379`
- `JWT_SECRET=dev-secret-change-me`

---

## Exemplos (curl) – PowerShell (Windows)

Observação: use `curl.exe` (não o alias do PowerShell) e `ConvertFrom-Json` para capturar valores.

1) Registrar usuário:
```powershell
curl.exe -i -X POST "http://localhost:8080/placar/api/auth/register" `
  -H "Content-Type: application/json" `
  -d "{\"username\":\"admin\",\"password\":\"admin\"}"
```

2) Login e guardar o token:
```powershell
$TOKEN = (curl.exe -s -X POST "http://localhost:8080/placar/api/auth/login" `
  -H "Content-Type: application/json" `
  -d "{\"username\":\"admin\",\"password\":\"admin\"}" | ConvertFrom-Json).token
echo $TOKEN
```

3) Criar times e capturar IDs:
```powershell
$TIME_CASA = (curl.exe -s -X POST "http://localhost:8080/placar/api/time" `
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" `
  -d "{\"nome\":\"Brasil\",\"logo\":\"https://exemplo/bra.png\"}" | ConvertFrom-Json).id

$TIME_VISIT = (curl.exe -s -X POST "http://localhost:8080/placar/api/time" `
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" `
  -d "{\"nome\":\"Argentina\",\"logo\":\"https://exemplo/arg.png\"}" | ConvertFrom-Json).id

echo "CASA=$TIME_CASA VISIT=$TIME_VISIT"
```

4) Iniciar placar e obter o hash:
```powershell
$HASH = (curl.exe -s -X POST "http://localhost:8080/placar/api/placar/iniciar" `
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" `
  -d "{\"timeDaCasaId\":$TIME_CASA,\"timeVisitanteId\":$TIME_VISIT}" | ConvertFrom-Json).hash_id
echo $HASH
```

5) Consultar placar:
```powershell
curl.exe -s "http://localhost:8080/placar/api/placar/$HASH" -H "Authorization: Bearer $TOKEN" | ConvertFrom-Json
```

6) Pontuar (CASA +2, VISITANTE +1):
```powershell
curl.exe -i -X POST "http://localhost:8080/placar/api/placar/pontuar/$HASH" `
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" `
  -d "{\"lado\":\"CASA\",\"pontos\":2}"

curl.exe -i -X POST "http://localhost:8080/placar/api/placar/pontuar/$HASH" `
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" `
  -d "{\"lado\":\"VISITANTE\",\"pontos\":1}"
```

7) Finalizar partida:
```powershell
curl.exe -i -X DELETE "http://localhost:8080/placar/api/placar/$HASH" -H "Authorization: Bearer $TOKEN"
```

8) Listar/consultar times:
```powershell
curl.exe -s "http://localhost:8080/placar/api/time" -H "Authorization: Bearer $TOKEN" | ConvertFrom-Json
curl.exe -s "http://localhost:8080/placar/api/time/$TIME_CASA" -H "Authorization: Bearer $TOKEN" | ConvertFrom-Json
```

---

## Testes e Qualidade
- Unitários: `mvn test`
- Integração (sob demanda):
  - Pré-requisito: `mvn -DskipTests package` (gera o WAR)
  - Executar ITs: `mvn -Pit clean verify`
  - Observação: os testes de integração só rodam quando o profile `it` é usado. Em `mvn clean install` normal eles não executam.
- Cobertura: testes unitários abrangem autenticação, CRUD de time, fluxo do placar, filtro JWT, Redis e publisher AMQP.

## Testes de Integração (Testcontainers)
Os testes de integração validam o fluxo end-to-end com infraestrutura real em containers.

### Escopo coberto
- Registro e login (JWT)
- CRUD básico de times
- Iniciar placar, pontuar (publica evento no RabbitMQ), consultar (via Redis), e finalizar

### Infraestrutura sob teste
- PostgreSQL 16, Redis 7, RabbitMQ 3 (management), e a aplicação Payara construída a partir do `Dockerfile` do projeto.

### Classe de teste
- `src/test/java/com/placareletronico/placareletronico/it/FullStackIT.java`

### Como executar
1) Executar apenas os testes de integração (profile `it`):
```bash
mvn -s .mvn/settings.xml -Pit clean verify
```
2) Executar somente esta classe de integração:
```bash
mvn -s .mvn/settings.xml -Pit -Dit.test=FullStackIT verify
```

### Observações
- Os containers demoram alguns segundos para iniciar; o teste aguarda o endpoint `/api/swagger-ui` ficar disponível (timeout padrão ~3 min).
- É necessário Docker ativo durante os testes.
- A porta do PostgreSQL no host é `5434`, mas dentro da rede dos containers a aplicação acessa o Postgres em `db:5432`.

## Estrutura do Projeto (resumo)
```
src/main/java/com/placareletronico/placareletronico
  api/ (JAX-RS resources)
  domain/ (entidades JPA)
  infra/ (Redis, AMQP, bootstrap Flyway)
  security/ (JWT)
src/main/resources
  META-INF/ (persistence.xml, beans.xml, microprofile-config.properties)
  db/migration/ (V1__init.sql)
docker/ (Payara post-boot commands)
```

## Decisões Técnicas
- Jakarta EE + Payara para cumprir requisito Java EE/Jakarta EE.
- JWT custom (MicroProfile-config) por compatibilidade com Payara.
- Procedures manipulando JSONB para refletir os objetos dos times e pontos.
- Cache orientado a chave simples (`placar:{hash}`) para leitura rápida e simples invalidação.

