# Flujo técnico

## Stack

- Java 17
- Spring Boot 4.1.2
- Spring Web MVC
- Spring Security
- Spring Data JPA
- Hibernate
- PostgreSQL 17
- Flyway
- HikariCP
- Maven
- JUnit 5
- Testcontainers

## Arquitectura

El proyecto usa módulos por capacidad de negocio y aplica separaciones propias de arquitectura hexagonal.

```text
src/main/java/org/yasmani/io/creditsimulator/
├── access/          # Generación y validación de tokens
├── account/         # Dominio y persistencia de cuentas
├── credit/          # Elegibilidad, ofertas y selección
├── customer/        # Clientes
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

## Flujo de ejecución

### Consulta de elegibilidad

```text
AccessController
  -> GenerarAccessTokenUseCase
    -> ConsultarElegibilidadUseCase
      -> CustomerRepositoryPort
        -> CustomerPersistenceAdapter
        -> CustomerJpaRepository
        -> customer_db
      -> CreditOfferRepositoryPort
        -> CreditOfferPersistenceAdapter
        -> CreditOfferJpaRepository
        -> credit_db
    -> ConcurrentHashMap<String, AccessToken>
```

`GenerarAccessTokenUseCase` consulta elegibilidad y transforma el resultado en un `AccessToken` de UUID aleatorio con expiración UTC.

### Consulta de ofertas

```text
CreditOfferController
  -> GenerarAccessTokenUseCase.validate()
  -> CreditOfferRepositoryPort.findActiveByCustomerId()
  -> CreditOfferJpaRepository
  -> credit_db
```

El controlador extrae el `customerId` asociado al token y lo entrega a la consulta de ofertas.

### Selección de oferta

```text
CreditOfferSelectionController
  -> validar token
  -> SeleccionarOfertaUseCase
    -> verificar selección previa
    -> buscar oferta activa del cliente
    -> CreditOfferSelectionRepositoryPort.save()
    -> credit_db
```

La selección usa una operación en memoria para comprobar duplicados y una restricción única física en PostgreSQL sobre `customer_id`.

### Desembolso

```text
DisbursementController
  -> validar token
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

El caso de uso está marcado con `@Transactional(transactionManager = "creditTransactionManager")`. Un cliente con riesgo `R` crea una aplicación `CANCELLED` y termina sin desembolso. Un cliente con riesgo `N` crea el desembolso y actualiza la cuenta.

La selección se obtiene mediante una consulta bloqueada para reducir carreras concurrentes, y el adaptador de cuenta valida la versión antes de guardar el nuevo balance.

## Puertos y adaptadores

Los casos de uso dependen de interfaces:

- `CustomerRepositoryPort`
- `CreditOfferRepositoryPort`
- `CreditOfferSelectionRepositoryPort`
- `AccountRepositoryPort`

Las implementaciones JPA traducen entidades Hibernate a records de dominio. Esto evita que los casos de uso conozcan directamente JPA.

Ejemplo de traducción:

```text
CreditOfferEntity -> CreditOffer
CustomerEntity -> Customer
AccountEntity -> Account
```

## Fuentes de datos

### Configuración dual

`CustomerPersistenceConfig` configura:

- `customerDataSource`
- `customerEntityManagerFactory`
- `customerTransactionManager`
- repositorios bajo `customer.infrastructure.persistence`

`CreditPersistenceConfig` configura:

- `creditDataSource`
- `creditEntityManagerFactory`
- `creditTransactionManager`
- repositorios bajo `credit.infrastructure.persistence`
- repositorios bajo `account.infrastructure.persistence`

Ambos usan `HikariDataSource`.

### URLs locales

```text
customer_db:
jdbc:postgresql://localhost:5433/customer_db

credit_db:
jdbc:postgresql://localhost:5434/credit_db
```

Las credenciales se leen desde variables de entorno configuradas mediante `.env`.

## Flyway

`FlywayConfig` crea dos instancias independientes:

- Migraciones de cliente desde `classpath:db/migration/customer`.
- Migraciones de crédito desde `classpath:db/migration/credit`.

El orden de ejecución usa `FlywayMigrationInitializer` para asegurarse de que las migraciones terminan antes de crear los `EntityManagerFactory`.

El esquema está dividido en:

### Customer database

- `customers`

### Credit database

- `credit_offers`
- `credit_applications`
- `accounts`
- `disbursements`
- `account_transactions`
- `credit_offer_selection`

La relación entre cliente y crédito es lógica, no física: `credit_db.credit_offers.customer_id` no tiene una clave foránea hacia `customer_db.customers.id`.

## Documentación de la API

El proyecto configura SpringDoc:

- Documentación JSON: `/v3/api-docs`
- Swagger UI: `/swagger-ui.html`
- Contrato manual adicional: `openapi/credit-simulator.yaml`

El esquema OpenAPI define el token `X-Access-Token` como un esquema API key propio llamado `AccessToken`.

## Modelo REST

Los controladores usan `ResponseEntity` y devoluciones específicas:

- `200 OK`
- `201 Created`
- `400 Bad Request`
- `401 Unauthorized`
- `404 Not Found`
- `409 Conflict`

Las selecciones inválidas utilizan respuestas JSON con código y mensaje:

```json
{
  "code": "OFFER_ALREADY_PROCESSED",
  "message": "Ya se procesó una selección de oferta..."
}
```

## Seguridad

`OAuth2ResourceServerConfig` deshabilita CSRF y configura una lista blanca para los tres endpoints HTTP implementados.

Todos los demás métodos y rutas se deniegan.

La autenticación funcional posterior no usa Spring Security OAuth:

- El token se genera como UUID.
- Se almacena en memoria.
- Se valida contra el mapa local.
- Expira después de tres minutos.

Limitaciones técnicas:

- Los tokens se pierden al reiniciar la aplicación.
- No hay soporte horizontal entre múltiples instancias.
- No hay revocación explícita.
- No hay sesión distribuida ni almacenamiento persistente.

## Persistencia

### Comportamiento JPA

- `open-in-view` está desactivado.
- Hibernate usa `ddl-auto=validate`.
- Los esquemas son gestionados por Flyway.
- Las entidades pertenecen a paquetes de persistencia separados.

### Concurrencia

La selección usa una comprobación de existencia y luego una inserción. La tabla contiene además:

```sql
CONSTRAINT uk_credit_offer_selection_customer
UNIQUE (customer_id)
```

Esto protege duplicados aunque la comprobación inicial pueda enfrentar solicitudes concurrentes.

## Pruebas

### Pruebas unitarias

Los casos de uso se prueban con repositorios y datos simulados.

### Pruebas de integración

Utilizan Testcontainers con PostgreSQL:

- Persistencia de clientes.
- Persistencia de ofertas.
- Persistencia de cuentas.
- Persistencia de desembolsos.
- Configuración de Spring Boot.

La clase `support.IntegrationTest` activa el perfil `test` y puede reutilizarse mediante anotación.

Ejecutar:

```bash
./mvnw test
```

## Cambiar de motor de base de datos

La capa JPA reduce el acoplamiento funcional, pero el cambio no es completamente transparente.

Para reemplazar PostgreSQL se requiere al menos:

1. Agregar el driver del nuevo motor.
2. Crear un perfil específico.
3. Definir las URLs y credenciales.
4. Agregar una migración compatible con el motor.
5. Ajustar tipos PostgreSQL como `UUID`, `TIMESTAMPTZ` y `CHAR`.
6. Cambiar restricciones SQL basadas en expresiones regex.
7. Configurar el dialecto Hibernate apropiado.
8. Ejecutar migraciones e integración completa.

Los perfiles `h2` y `sqlserver` existen como archivos de configuración vacíos o incompletos y no deben considerarse soportados actualmente.
