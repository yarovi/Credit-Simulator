# Flujo técnico

## Stack

- JDK 21 y Spring Boot 4.1.2
- Spring Web MVC y Spring Security OAuth2 Resource Server
- Spring Data JPA / Hibernate
- PostgreSQL 17 y Flyway
- HikariCP, Maven y SpringDoc OpenAPI
- JUnit 5 y Testcontainers
- Keycloak como proveedor OIDC local

## Arquitectura

El proyecto usa módulos por capacidad de negocio y separaciones propias de arquitectura hexagonal.

```text
src/main/java/org/yasmani/io/creditsimulator/
├── access/          # Endpoint de elegibilidad del cliente autenticado
├── account/         # Dominio, consulta de movimientos y persistencia de cuentas
├── credit/          # Elegibilidad, ofertas, selección y desembolso
├── customer/        # Clientes y vínculo de identidad federada
└── shared/          # Configuración técnica compartida
```

Cada dominio principal se divide en:

```text
domain/
  model/       # Objetos de dominio
  port/out/    # Contratos hacia infraestructura

application/
  usecase/     # Orquestación y reglas de aplicación

infrastructure/
  persistence/ # Entidades, repositorios JPA y adaptadores
  web/         # Controladores REST
```

## Autenticación y resolución de identidad

```text
JWT HTTP
  -> Spring Security OAuth2 Resource Server
    -> validación de firma, issuer y audiencia
    -> autorización con claim roles
  -> Controller
    -> ResolveCustomerIdentityUseCase (iss + sub)
    -> caso de uso del dominio
```

`OAuth2ResourceServerConfig` configura una aplicación stateless. Los valores `OIDC_ISSUER_URI`, `OIDC_JWK_SET_URI` y `OIDC_AUDIENCE` definen issuer, claves públicas y audiencia aceptados. `JwtAuthenticationConverter` lee el array superior `roles` y le antepone `ROLE_`; cada endpoint de negocio requiere `credit-user`.

`ResolveCustomerIdentityUseCase` busca un vínculo activo en `customer_identities` por `(issuer, subject)`, que corresponde a las claims `iss` y `sub`. Por tanto, un JWT con firma, issuer y audiencia válidos todavía necesita el rol requerido y una identidad asociada a un cliente.

La API no emite ni almacena tokens propios y no acepta `X-Access-Token`. El contrato OpenAPI configura OAuth2 Authorization Code; en perfil `local`, Swagger UI usa PKCE y el cliente `credit-simulator`. No está configurado el flujo OAuth2 Client Credentials. Los consumidores de la API deben enviar un JWT válido en el encabezado `Authorization`, usando el esquema `Bearer`.

Keycloak se inicia mediante Compose en el puerto `8180`, pero Compose no importa un realm ni configura sus clientes o usuarios. El realm, issuer, audiencia, cliente y claim de roles deben coincidir con las variables de aplicación. Las migraciones de customer incluyen dos vínculos de identidad de ejemplo.

## Flujo de ejecución

### Consulta de elegibilidad

```text
AccessController
  -> ResolveCustomerIdentityUseCase (iss + sub)
  -> ConsultarElegibilidadUseCase
    -> CustomerRepositoryPort -> customer_db
    -> CreditOfferRepositoryPort -> credit_db
```

`POST /api/v1/creditos/consultas/v2` no recibe body. Devuelve `OFFERS_AVAILABLE` o `NO_OFFERS_AVAILABLE`; no genera un token y la ausencia de ofertas no produce un `404`.

### Consulta de ofertas

```text
CreditOfferController
  -> @AuthenticationPrincipal Jwt
  -> ResolveCustomerIdentityUseCase
  -> CreditOfferRepositoryPort.findActiveByCustomerId()
  -> CreditOfferJpaRepository
  -> credit_db
```

El repositorio filtra las ofertas cuyo periodo de vigencia contiene la hora actual.

### Selección de oferta

```text
CreditOfferSelectionController
  -> JWT validado por Spring Security
  -> ResolveCustomerIdentityUseCase
  -> SeleccionarOfertaUseCase
    -> verificar selección previa
    -> buscar oferta activa del cliente
    -> CreditOfferSelectionRepositoryPort.save()
    -> credit_db
```

La tabla de selección posee una restricción única sobre `customer_id`, además de la comprobación funcional de selección previa.

### Desembolso

```text
DisbursementController
  -> JWT validado por Spring Security
  -> ResolveCustomerIdentityUseCase
  -> DesembolsarCreditoUseCase
    -> bloquear/obtener selección por cliente
    -> verificar oferta activa
    -> validar cuenta destino
    -> obtener riesgo del cliente
    -> registrar aplicación
    -> si riesgo N:
       -> registrar desembolso
       -> actualizar balance con control de versión
       -> registrar transacción CREDIT
       -> cambiar selección a DISBURSED
```

El caso de uso es transaccional con `creditTransactionManager`. Un cliente con riesgo `R` crea una aplicación `CANCELLED` y termina sin desembolso. Con riesgo `N`, se registra el desembolso y se actualiza la cuenta.

La selección se obtiene mediante una consulta bloqueada para reducir carreras concurrentes. El adaptador de cuenta valida la versión antes de guardar el nuevo balance.

### Consulta de movimientos

```text
AccountMovementController
  -> JWT validado por Spring Security
  -> ResolveCustomerIdentityUseCase
  -> ConsultarMovimientosUseCase
    -> AccountRepositoryPort (validar accountId y pertenencia)
    -> AccountTransactionRepositoryPort
    -> credit_db
```

El filtro `accountId` es opcional; al proporcionarlo, el caso de uso verifica que la cuenta pertenezca al cliente autenticado.

## Puertos y adaptadores

Los casos de uso dependen de interfaces:

- `CustomerRepositoryPort` y `CustomerIdentityRepositoryPort`
- `CreditOfferRepositoryPort`
- `CreditOfferSelectionRepositoryPort`
- `AccountRepositoryPort`
- `AccountTransactionRepositoryPort`

Las implementaciones JPA traducen entidades Hibernate a objetos de dominio, evitando que los casos de uso dependan directamente de JPA.

## Fuentes de datos

### Configuración dual

`CustomerPersistenceConfig` configura `customerDataSource`, `customerEntityManagerFactory`, `customerTransactionManager` y los repositorios de customer.

`CreditPersistenceConfig` configura `creditDataSource`, `creditEntityManagerFactory`, `creditTransactionManager` y los repositorios de credit y account. Ambos usan HikariCP.

### URLs locales

```text
customer_db: jdbc:postgresql://localhost:5433/customer_db
credit_db:   jdbc:postgresql://localhost:5434/credit_db
```

Las credenciales y los parámetros OIDC se configuran mediante variables de entorno cargadas desde `.env` en el perfil local.

## Flyway

`FlywayConfig` crea instancias independientes:

- Customer: `classpath:db/migration/customer`
- Credit: `classpath:db/migration/credit`

El esquema de customer incluye `customers` y `customer_identities`. El esquema credit incluye `credit_offers`, `credit_applications`, `accounts`, `disbursements`, `account_transactions` y `credit_offer_selection`.

La relación entre clientes y operaciones crediticias es lógica, no física: `credit_db` no tiene una clave foránea hacia `customer_db`.

## API y seguridad HTTP

El proyecto publica documentación SpringDoc en `/v3/api-docs` y Swagger UI en `/swagger-ui.html`. El contrato manual está en `openapi/credit-simulator.yaml`. Swagger UI se permite sin autenticación únicamente con perfil `local`; sus operaciones de negocio sí requieren JWT.

Endpoints protegidos por `credit-user`:

| Método | Ruta |
|---|---|
| `POST` | `/api/v1/creditos/consultas/v2` |
| `GET` | `/api/v1/creditos/ofertas` |
| `POST` | `/api/v1/creditos/ofertas/selecciones` |
| `POST` | `/api/v1/creditos/desembolsos` |
| `GET` | `/api/v1/cuentas/movimientos` |

Las demás rutas y métodos se deniegan. CSRF, form login y HTTP Basic están deshabilitados; la política de sesión es stateless.

## Persistencia y concurrencia

- `open-in-view` está desactivado.
- Hibernate usa `ddl-auto=validate`.
- Flyway administra los esquemas.
- La selección tiene una restricción única por `customer_id`.
- La actualización de balance usa control de versión.
- El desembolso se ejecuta en una transacción de la base `credit_db`.

## Pruebas

### Pruebas unitarias

Los casos de uso se prueban con repositorios y datos simulados.

### Pruebas de integración

Utilizan Testcontainers con PostgreSQL y cubren persistencia de clientes, ofertas, cuentas y desembolsos, así como la configuración de Spring Boot y autorización JWT.

```bash
./mvnw test
```

## Cambiar de motor de base de datos

La capa JPA reduce el acoplamiento funcional, pero el cambio no es completamente transparente. Para reemplazar PostgreSQL se requiere:

1. Agregar el driver y un perfil para el nuevo motor.
2. Definir URLs y credenciales.
3. Agregar migraciones compatibles.
4. Ajustar tipos PostgreSQL como `UUID`, `TIMESTAMPTZ` y `CHAR`.
5. Revisar restricciones SQL específicas del motor y configurar el dialecto Hibernate.
6. Ejecutar migraciones y pruebas de integración.

Los perfiles `h2` y `sqlserver` no deben considerarse soportados actualmente.
