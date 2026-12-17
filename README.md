# Credit Simulator

API REST desarrollada con JDK 21 y Spring Boot para consultar elegibilidad, ofertas, selección, desembolso y movimientos de cuentas. La autenticación se delega a un proveedor OIDC (Keycloak en el entorno local).

## Funcionalidad

La identidad del cliente se obtiene del JWT validado por la API, mediante la combinación de las claims `iss` y `sub` vinculada a un cliente. La API no recibe el número de documento ni emite un token de acceso propio.

El alcance implementado incluye:

- Consulta de elegibilidad del cliente autenticado y de sus ofertas vigentes.
- Selección de una oferta y registro de una aplicación de crédito.
- Desembolso a una cuenta activa del cliente.
- Consulta de movimientos, opcionalmente filtrados por cuenta.
- Evaluación de riesgo: el riesgo `R` cancela la aplicación; el riesgo `N` permite el desembolso.
- Actualización optimista de la cuenta y registro de la transacción de crédito.
- Persistencia, migraciones Flyway y datos semilla para pruebas.
- Autenticación OAuth2/OIDC con JWT y autorización mediante el rol `credit-user`.

## Arquitectura resumida

El proyecto combina módulos por capacidad con principios de arquitectura hexagonal:

- `domain`: modelos de negocio y puertos.
- `application/usecase`: casos de uso y reglas de aplicación.
- `infrastructure/web`: controladores REST.
- `infrastructure/persistence`: entidades JPA, repositorios y adaptadores.
- `shared/infrastructure/config`: configuración técnica compartida.

```text
HTTP + JWT
  -> Spring Security
  -> Controller
  -> Use Case
  -> Repository Port
  -> Persistence Adapter
  -> PostgreSQL
```

Se utilizan dos bases PostgreSQL independientes:

| Base | Puerto local | Contenido |
|---|---:|---|
| `customer_db` | `5433` | Clientes e identidades federadas |
| `credit_db` | `5434` | Ofertas, cuentas, aplicaciones, desembolsos y movimientos |

Las bases están aisladas: `customer_id` en `credit_db` es una referencia lógica, no una clave foránea a `customer_db`.

## Tecnologías

- JDK 21, Spring Boot 4.1.2 y Spring Web MVC
- Spring Security OAuth2 Resource Server
- Spring Data JPA / Hibernate, Flyway y PostgreSQL 17
- SpringDoc OpenAPI / Swagger UI
- Maven, Podman Compose, JUnit 5 y Testcontainers
- Keycloak para autenticación OIDC local

## Requisitos

- JDK 21 y Podman o Docker Compose compatible
- Maven Wrapper incluido
- Puertos locales disponibles `5433`, `5434` y `8180`

## Inicio local

1. Crear o verificar `.env` con las variables requeridas:

```properties
CUSTOMER_DB_USER=customer_user
CUSTOMER_DB_PASSWORD=customer_local_password
CREDIT_DB_USER=credit_user
CREDIT_DB_PASSWORD=credit_local_password
KEYCLOAK_DB_USER=keycloak_user
KEYCLOAK_DB_PASSWORD=keycloak_local_password
KEYCLOAK_ADMIN_USER=admin
KEYCLOAK_ADMIN_PASSWORD=admin_local_password
OIDC_ISSUER_URI=http://localhost:8180/realms/credit-simulator
OIDC_JWK_SET_URI=http://localhost:8180/realms/credit-simulator/protocol/openid-connect/certs
OIDC_AUDIENCE=credit-simulator
```

El `.env` es local y está excluido de Git. Los valores son ejemplos y deben coincidir con la configuración del proveedor OIDC. Compose inicia Keycloak, pero no importa ni configura el realm `credit-simulator`; este debe emitir JWT con la audiencia configurada y una claim superior `roles` que incluya `credit-user`. `customer_identities` vincula la pareja `iss` + `sub` con el cliente.

2. Iniciar las bases y Keycloak:

```bash
podman compose up -d
```

3. Iniciar la API:

```bash
./mvnw spring-boot:run
```

Keycloak queda disponible en `http://localhost:8180` y la API en `http://localhost:8080`.

## Autenticación e invocación

Todas las rutas de negocio requieren un JWT válido emitido por el proveedor OIDC configurado, con audiencia válida y rol `credit-user`. El cliente se resuelve desde `iss` y `sub`; la consulta de elegibilidad no recibe documento ni credenciales. La API no emite tokens propios y no acepta el antiguo encabezado `X-Access-Token`.

La única configuración de flujo OAuth2 publicada por la API es Authorization Code. Swagger UI (`http://localhost:8080/swagger-ui.html`, perfil `local`) utiliza Authorization Code con PKCE y el cliente `credit-simulator`; autoriza desde **Authorize** y luego ejecuta las operaciones. Un cliente HTTP externo debe enviar un JWT válido en el encabezado `Authorization`, usando el esquema `Bearer`. OAuth2 Client Credentials no está configurado; no se debe asumir que un servicio puede obtener un token de máquina mediante el flujo publicado por la API.

Ejemplo de invocación con `curl`. Define `AUTHORIZATION_HEADER` en tu entorno con el encabezado `Authorization` completo, el esquema `Bearer` y un JWT válido:

```bash
curl -i -X POST http://localhost:8080/api/v1/creditos/consultas/v2 \
  -H "$AUTHORIZATION_HEADER"
```

## API

Todas las rutas siguientes requieren autenticación JWT y el rol `credit-user`.

| Operación | Ruta | Entrada / resultado |
|---|---|---|
| Consultar elegibilidad | `POST /api/v1/creditos/consultas/v2` | Sin body. Devuelve `OFFERS_AVAILABLE` o `NO_OFFERS_AVAILABLE` (`200`). |
| Consultar ofertas | `GET /api/v1/creditos/ofertas` | Ofertas vigentes del cliente autenticado; puede devolver `[]`. |
| Seleccionar oferta | `POST /api/v1/creditos/ofertas/selecciones` | `{"offerCode":"A3F91C72B8E04D65"}`; selección única por cliente (`201`). |
| Desembolsar selección | `POST /api/v1/creditos/desembolsos` | `{"destinationAccountId":"<uuid>","termsAccepted":true}` (`201`). |
| Consultar movimientos | `GET /api/v1/cuentas/movimientos` | Movimientos del cliente; filtro opcional `?accountId=<uuid>`. |

La cuenta destino del desembolso debe pertenecer al cliente, estar activa y tener la misma moneda de la oferta seleccionada. El riesgo `R` deja la aplicación `CANCELLED`; el riesgo `N` la deja `DISBURSED`, crea el desembolso, acredita la cuenta y registra un movimiento `CREDIT`.

Errores de autenticación o autorización: `401` si falta o no es válido el JWT; `403` si falta el rol requerido o no existe vínculo de identidad.

## Perfiles

El perfil predeterminado es `local`.

| Perfil | Propósito |
|---|---|
| `local` | PostgreSQL en `5433` y `5434`; Keycloak/OIDC en `8180` |
| `test` | Configuración utilizada por pruebas |
| `h2` | Esquema pendiente; no está listo para uso inmediato |
| `sqlserver` | Esquema pendiente; no está configurado actualmente |

## Datos semilla

| Documento | Resultado |
|---|---|
| `70000001` | Tiene tres ofertas vigentes |
| `70000002` | Tiene dos ofertas vigentes |
| `70000003` | No tiene ofertas |
| `70000004` | Tiene una oferta vigente |
| `70000005` | Tiene una oferta vencida |

La consulta REST no recibe esos documentos: para acceder a cada cliente, el JWT debe tener un `iss` y `sub` vinculados a su fila en `customer_identities`.

## Pruebas

```bash
./mvnw test
```

Las pruebas abarcan casos de uso, persistencia, autorización JWT y contenedores PostgreSQL.

## Documentación

- [Índice de documentación](docs/README.md)
- [Flujo funcional](docs/flujo-funcional.md)
- [Flujo técnico](docs/flujo-tecnico.md)
- [Contrato OpenAPI](openapi/credit-simulator.yaml)
