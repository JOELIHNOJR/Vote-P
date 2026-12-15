# Voting System API

API RESTful desarrollada con **Java 17+**, **Spring Boot 3**, **Spring Data JPA**, **Flyway** y **PostgreSQL** para gestionar votantes, candidatos, emisión de voto único y estadísticas de votación.

## Stack Tecnológico

- **Lenguaje:** Java 17+
- **Framework:** Spring Boot 3.3.5 (Web, Data JPA, Validation)
- **Base de datos:** PostgreSQL 16 + Flyway (`V1__init.sql`)
- **Documentación API:** `springdoc-openapi-starter-webmvc-ui` 2.6.0 (Swagger UI)
- **Pruebas:** JUnit 5 + Mockito + AssertJ
- **Contenerización:** Docker Compose

---

## Requisitos

- **JDK 17** o superior
- **Docker** y **Docker Compose** (para levantar PostgreSQL)
- **No necesitas instalar Maven:** el proyecto incluye Maven Wrapper (`mvnw` / `mvnw.cmd`)

---

## Configuración de la base de datos

Por defecto la aplicación se conecta al PostgreSQL definido en `docker-compose.yml` (`localhost:5432`, base `voting_db`, usuario `voting_user`).

Para usar otra base de datos externa, define estas variables de entorno antes de arrancar:

- `DB_URL` (ejemplo: `jdbc:postgresql://<host>:5432/<db>?sslmode=require`)
- `DB_USER`
- `DB_PASSWORD`

---

## Arquitectura y Estructura del Proyecto

Arquitectura en capas estricta bajo `com.voting.api`:

```text
src/
├── main/
│   ├── java/com/voting/api/
│   │   ├── config/       # Configuración OpenAPI (Swagger)
│   │   ├── controller/   # Endpoints REST y códigos HTTP
│   │   ├── dto/          # Contratos inmutables (record) de entrada/salida y errores
│   │   ├── entity/       # Entidades JPA (Voter, Candidate, Vote)
│   │   ├── exception/    # Excepciones de dominio y @RestControllerAdvice
│   │   ├── mapper/       # Conversión explícita Entity <-> DTO
│   │   ├── repository/   # Spring Data JPA y updates atómicos (@Modifying)
│   │   ├── service/      # Lógica de negocio, transacciones y estadísticas
│   │   └── util/         # Normalización de nombres y correos
│   └── resources/
│       ├── application.yml
│       └── db/migration/V1__init.sql
└── test/
    └── java/com/voting/api/
        ├── service/      # Pruebas unitarias de servicios (Mockito)
        └── util/         # Pruebas unitarias de normalización
```

---

## Decisiones Técnicas y Limitaciones Conscientes

1. **Unicidad de voto y concurrencia (doble capa):**
   - En `VoteService.castVote` se ejecuta un `UPDATE` condicional atómico (`WHERE id = :id AND has_voted = false`) verificando que las filas afectadas sean `1` (si es `0`, responde `409 Conflict`) e incrementando `votes = votes + 1` directamente en SQL. Ambos `@Modifying` usan `clearAutomatically = true` para evitar lecturas obsoletas en el contexto de persistencia.
   - Adicionalmente, la tabla `votes` tiene una restricción `UNIQUE (voter_id)` en PostgreSQL y se usa `saveAndFlush` como red de seguridad dentro de `@Transactional`.
2. **Regla "votante no puede ser candidato y viceversa":**
   - Como el modelo `Candidate` no posee `email` ni documento de identidad, la validación bidireccional se realiza mediante `normalized_name` (trim, colapso de espacios, sin tildes y en minúsculas).
   - **Limitación consciente:** dos personas distintas con el mismo nombre completo (homónimos) generarán un falso `409 Conflict`. En un sistema productivo real se resolvería mediante un documento único nacional (cédula/DNI) o una tabla `Person` compartida.
3. **Integridad en `DELETE /voters/{id}` y `DELETE /candidates/{id}`:**
   - Si un votante ya votó (`has_voted = true`) o un candidato ya recibió votos (`votes > 0`), la eliminación se rechaza con `409 Conflict` para preservar la integridad histórica y las estadísticas del escrutinio.
4. **Cálculo de estadísticas:**
   - Todo el cálculo de porcentajes se realiza en `BigDecimal` con escala `2` y `RoundingMode.HALF_UP`, manejando `total_votes = 0` sin división por cero e incluyendo candidatos con `0` votos ordenados de mayor a menor.
5. **Convención JSON e integridad de entrada:**
   - Toda la API usa `snake_case` (`spring.jackson.property-naming-strategy=SNAKE_CASE`), normaliza correos a minúsculas antes de persistir/consultar y utiliza DTOs dedicados para impedir que el cliente envíe `has_voted` o `votes`.

---

## Ejecución Local

### 1. Levantar PostgreSQL con Docker Compose

```bash
docker compose up -d
```

### 2. Ejecutar la aplicación

En Linux / macOS:
```bash
./mvnw spring-boot:run
```

En Windows PowerShell:
```powershell
.\mvnw.cmd spring-boot:run
```

La API quedará disponible en `http://localhost:8080`.

### 3. Documentación Swagger UI

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

---

## Pruebas

El proyecto cuenta con **19 pruebas unitarias** (JUnit 5 + Mockito + AssertJ) que cubren la lógica de negocio de `VoterService`, `CandidateService`, `VoteService` (incluyendo concurrencia simulada y cálculo de porcentajes con 0 votos) y `NormalizationUtils`, sin pruebas de integración contra base de datos real.

En Linux / macOS:
```bash
./mvnw test
```

En Windows PowerShell:
```powershell
.\mvnw.cmd test
```

---

## Endpoints de la API

| Método | Ruta | Éxito | Errores |
| :--- | :--- | :--- | :--- |
| `POST` | `/voters` | `201` | `400`, `409` |
| `GET` | `/voters` | `200` | — |
| `GET` | `/voters/{id}` | `200` | `404` |
| `DELETE` | `/voters/{id}` | `204` | `404`, `409` |
| `POST` | `/candidates` | `201` | `400`, `409` |
| `GET` | `/candidates` | `200` | — |
| `GET` | `/candidates/{id}` | `200` | `404` |
| `DELETE` | `/candidates/{id}` | `204` | `404`, `409` |
| `POST` | `/votes` | `201` | `400`, `404`, `409` |
| `GET` | `/votes` | `200` | — |
| `GET` | `/votes/statistics` | `200` | — |

### Formato de respuesta de error (`@RestControllerAdvice`)

Ejemplo de respuesta `409 Conflict` cuando un votante intenta votar por segunda vez:

```json
{
  "timestamp": "2026-12-15T04:50:15.879184200Z",
  "status": 409,
  "error": "Conflict",
  "message": "Voter with id 1 has already voted",
  "path": "/votes"
}
```

---

## Ejemplos de Uso (`curl`)

> **Nota para Windows:** En Windows PowerShell, `curl` es un alias de `Invoke-WebRequest` y las comillas simples fallan. Usa `curl.exe` (escapando comillas dobles) o prueba directamente desde **Swagger UI** (`http://localhost:8080/swagger-ui.html`) / **Postman**.

### Votantes (`/voters`)

**Registrar votante (`201 Created` + header `Location`):**
```bash
curl -i -X POST http://localhost:8080/voters \
  -H "Content-Type: application/json" \
  -d '{"name": "Ana Pérez", "email": "Ana.Perez@mail.com"}'
```

**Listar votantes (`200 OK`):**
```bash
curl -s http://localhost:8080/voters
```

**Obtener votante por ID (`200 OK` / `404 Not Found`):**
```bash
curl -s http://localhost:8080/voters/1
```

**Eliminar votante (`204 No Content` / `409 Conflict` si ya votó):**
```bash
curl -i -X DELETE http://localhost:8080/voters/1
```

### Candidatos (`/candidates`)

**Registrar candidato (`201 Created` + header `Location`):**
```bash
curl -i -X POST http://localhost:8080/candidates \
  -H "Content-Type: application/json" \
  -d '{"name": "Laura Díaz", "party": "Partido Verde"}'
```

**Listar candidatos (`200 OK`):**
```bash
curl -s http://localhost:8080/candidates
```

**Obtener candidato por ID (`200 OK` / `404 Not Found`):**
```bash
curl -s http://localhost:8080/candidates/1
```

**Eliminar candidato (`204 No Content` / `409 Conflict` si ya tiene votos):**
```bash
curl -i -X DELETE http://localhost:8080/candidates/1
```

### Votos y Estadísticas (`/votes`)

**Emitir un voto (`201 Created` / `409 Conflict` si el votante ya votó):**
```bash
curl -i -X POST http://localhost:8080/votes \
  -H "Content-Type: application/json" \
  -d '{"voter_id": 1, "candidate_id": 1}'
```

**Listar todos los votos (`200 OK`):**
```bash
curl -s http://localhost:8080/votes
```

**Consultar estadísticas (`200 OK`):**
```bash
curl -s http://localhost:8080/votes/statistics
```

Ejemplo de respuesta de estadísticas:
```json
{
  "total_voters_who_voted": 3,
  "total_votes": 3,
  "candidates": [
    {
      "candidate_id": 1,
      "name": "Carlos Ruiz",
      "party": "Partido Azul",
      "votes": 2,
      "percentage": 66.67
    },
    {
      "candidate_id": 2,
      "name": "Sofía Mejía",
      "party": "Partido Verde",
      "votes": 1,
      "percentage": 33.33
    },
    {
      "candidate_id": 3,
      "name": "Julián Vega",
      "party": null,
      "votes": 0,
      "percentage": 0
    }
  ]
}
```

---

## Capturas de Estadísticas

![Estadísticas de votación](docs/statistics.png)

---

## Extras y Mejoras Futuras

Los extras opcionales del enunciado (**autenticación básica / JWT** y **filtrado/paginación** en listas) no se implementaron para priorizar la solidez e integridad de los requisitos obligatorios. Como siguientes pasos en una evolución hacia producción se proponen:

- **Autenticación y autorización:** protección de endpoints administrativos (`POST`/`DELETE` de candidatos y votantes) con Spring Security + JWT.
- **Paginación y filtros:** uso de `Pageable` en `GET /voters` y `GET /candidates` con filtros por nombre o partido.
- **Identificador único compartido:** incorporar documento de identidad (cédula/DNI) o entidad `Person` para eliminar falsos conflictos por homónimos entre votantes y candidatos.
- **Pruebas de integración y concurrencia:** tests con `@SpringBootTest` + Testcontainers (PostgreSQL real) y `ExecutorService` / `CountDownLatch` para verificar la atomicidad del voto bajo múltiples hilos simultáneos.
