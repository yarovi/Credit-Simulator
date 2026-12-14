# Credit Simulator

API REST desarrollada con Java 17 y Spring Boot para simular la elegibilidad, consulta y selección de ofertas crediticias.

## Funcionalidad

La aplicación permite identificar a un cliente mediante su número de documento, validar si tiene ofertas vigentes y, mediante un token temporal, consultar y seleccionar una sola oferta.

El alcance implementado actualmente incluye:

- Consulta de cliente por documento.
- Evaluación de ofertas activas.
- Generación de un token de acceso temporal.
- Consulta de ofertas vigentes.
- Selección de una oferta.
- Registro de una aplicación crediticia y desembolso.
- Evaluación básica de riesgo: clientes con riesgo `R` quedan cancelados y clientes con riesgo `N` son desembolsados.
- Actualización optimista de la cuenta y registro de la transacción de crédito.
- Persistencia de cuentas, aplicaciones, desembolsos y movimientos mediante el esquema SQL existente.
- Migraciones Flyway y datos semilla para pruebas.
 - Documentación OpenAPI y Swagger UI.

## Arquitectura resumida

El proyecto combina un diseño modular con principios de arquitectura hexagonal:

- `domain`: modelos de negocio y puertos.
- `application/usecase`: casos de uso y reglas de aplicación.
- `infrastructure/web`: controladores REST.
- `infrastructure/persistence`: entidades JPA, repositorios y adaptadores.
- `shared/infrastructure/config`: fuentes de datos, JPA y Flyway.

```text
HTTP
  -> Controller
  -> Use Case
  -> Repository Port
  -> Persistence Adapter
  -> PostgreSQL
```

Se utilizan dos bases PostgreSQL independientes:

| Base | Puerto local | Contenido |
|---|---:|---|
| `customer_db` | `5433` | Clientes |
| `credit_db` | `5434` | Ofertas, cuentas, aplicaciones, desembolsos y transacciones |

Las bases están aisladas: en `credit_db` el `customer_id` se conserva como referencia lógica y no existe una clave foránea hacia `customer_db`.

## Tecnologías

- Java 17
- Spring Boot 4.1.2
- Spring Web MVC
- Spring Security
- Spring Data JPA / Hibernate
- Flyway
- PostgreSQL 17
- HikariCP
- SpringDoc OpenAPI
- Maven
- Podman Compose
- JUnit 5 y Testcontainers

## Requisitos

- Java 17
- Maven Wrapper incluido
- Podman o Docker Compose compatible
- Puerto disponible `5433`
- Puerto disponible `5434`

## Inicio local

1. Crear o verificar el archivo `.env`:

```properties
CUSTOMER_DB_USER=customer_user
CUSTOMER_DB_PASSWORD=customer_local_password
CREDIT_DB_USER=credit_user
CREDIT_DB_PASSWORD=credit_local_password
```

El `.env` es local y está excluido de Git.

2. Levantar las bases:

```bash
podman compose up -d
```

3. Ejecutar la aplicación:

```bash
./mvnw spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

## Perfiles

El perfil predeterminado es `local`.

| Perfil | Propósito |
|---|---|
| `local` | PostgreSQL local mediante los puertos `5433` y `5434` |
| `test` | Configuración utilizada por pruebas |
| `h2` | Esquema pendiente; no está listo para uso inmediato |
| `sqlserver` | Esquema pendiente; no está configurado actualmente |

Cambiar de perfil:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

## API

### Consultar elegibilidad y obtener acceso

```http
POST /api/v1/creditos/consultas
Content-Type: application/json

{"documentNumber":"70000001"}
```

Respuesta exitosa:

```json
{
  "accessToken": "UUID",
  "expiresAt": "2026-12-14T00:00:00Z"
}
```

El token dura tres minutos y se almacena en memoria dentro del proceso.

### Consultar ofertas

```http
GET /api/v1/creditos/ofertas
X-Access-Token: <token>
```

Devuelve las ofertas cuyo periodo de vigencia contiene la hora actual.

### Seleccionar una oferta

```http
POST /api/v1/creditos/ofertas/selecciones
X-Access-Token: <token>
Content-Type: application/json

{"offerCode":"A3F91C72B8E04D65"}
```

La selección queda registrada una sola vez por cliente. Los casos principales devuelven:

| Situación | Estado HTTP |
|---|---:|
| Selección creada | `201` |
| Token ausente o vencido | `401` |
| Oferta inválida o vencida | `404` |
| El cliente ya realizó una selección | `409` |
| Código de oferta vacío | `400` |

### Desembolsar una selección

```http
POST /api/v1/creditos/desembolsos
X-Access-Token: <token>
Content-Type: application/json

{
  "destinationAccountId": "<uuid>",
  "termsAccepted": true
}
```

La cuenta debe pertenecer al cliente, estar activa y usar la misma moneda de la oferta seleccionada.

El riesgo `R` genera una aplicación con estado `CANCELLED`. El riesgo `N` genera la aplicación `DISBURSED`, crea el desembolso, acredita la cuenta y registra el movimiento `CREDIT`.

## Datos semilla

Los datos ficticios permiten probar los siguientes escenarios:

| Documento | Resultado |
|---|---|
| `70000001` | Tiene tres ofertas vigentes |
| `70000002` | Tiene dos ofertas vigentes |
| `70000003` | No tiene ofertas |
| `70000004` | Tiene una oferta vigente |
| `70000005` | Tiene una oferta vencida |

## Pruebas

Ejecutar todas las pruebas:

```bash
./mvnw test
```

Las pruebas abarcan casos de uso, adaptadores JPA, seguridad básica y contenedores PostgreSQL.

## Documentación técnica

- [Índice de documentación](docs/README.md)
- [Flujo funcional](docs/flujo-funcional.md)
- [Flujo técnico](docs/flujo-tecnico.md)
