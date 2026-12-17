# Flujo funcional

## Objetivo del sistema

Credit Simulator permite consultar la elegibilidad de un cliente, sus ofertas vigentes, seleccionar una oferta y continuar con el desembolso y consulta de movimientos.

## Actores

### Cliente o consumidor HTTP

Se autentica con el proveedor OIDC y envía a la API un JWT de acceso.

### API

Valida el JWT y el rol requerido, vincula la identidad federada con un cliente y ejecuta las operaciones disponibles para ese cliente.

### Proveedor OIDC

Emite los JWT que la API acepta. En el entorno local se utiliza Keycloak.

### Customer Database

Contiene los datos maestros de clientes y las vinculaciones de identidades federadas.

### Credit Database

Contiene ofertas, selecciones, cuentas, aplicaciones, desembolsos y movimientos.

## Autenticación y autorización

Todas las rutas de negocio requieren un JWT válido emitido por el proveedor OIDC configurado, una audiencia válida y la claim superior `roles` con el rol `credit-user`. El token se envía en el encabezado HTTP `Authorization` con esquema OAuth2 `Bearer`.

El cliente se identifica con la pareja `(iss, sub)` del JWT y la fila correspondiente de `customer_identities`. No se envía el documento de identidad en las operaciones REST; la API tampoco genera un token temporal propio. Swagger UI en perfil `local` utiliza Authorization Code con PKCE. La API solo publica ese flujo y no configura Client Credentials ni acepta el antiguo encabezado `X-Access-Token`.

Respuestas comunes de seguridad:

- `401`: JWT ausente, inválido o expirado.
- `403`: rol requerido ausente o identidad federada no vinculada.

## Casos funcionales

### 1. Consultar elegibilidad

**Ruta:** `POST /api/v1/creditos/consultas/v2`

**Entrada:** JWT; no requiere body.

**Proceso:**

1. Validar JWT, audiencia y rol.
2. Resolver el cliente mediante `iss` y `sub`.
3. Consultar ofertas activas del cliente.

**Resultados:**

- `200`: devuelve `OFFERS_AVAILABLE` o `NO_OFFERS_AVAILABLE`.
- `401`: JWT ausente, inválido o expirado.
- `403`: rol insuficiente o identidad no vinculada.

La falta de ofertas se informa en el resultado, no como un `404`.

### 2. Consultar ofertas

**Ruta:** `GET /api/v1/creditos/ofertas`

**Entrada:** JWT.

La API resuelve el cliente autenticado y devuelve solo sus ofertas activas. Una oferta está activa cuando:

```text
valid_from <= fecha_actual
fecha_actual <= valid_until
```

Resultados: `200` con las ofertas o una lista vacía; `401` si el JWT no es válido; `403` si falta el rol o la identidad no está vinculada.

### 3. Seleccionar una oferta

**Ruta:** `POST /api/v1/creditos/ofertas/selecciones`

**Entrada:** JWT y código de oferta.

```json
{"offerCode":"A3F91C72B8E04D65"}
```

**Proceso:**

1. Resolver el cliente federado.
2. Validar que el código no esté vacío y que el cliente no tenga una selección previa.
3. Confirmar que la oferta pertenezca al cliente y siga vigente.
4. Registrar la selección con estado `SELECTED`.

| Resultado | HTTP |
|---|---:|
| Selección registrada | `201` |
| Solicitud inválida | `400` |
| JWT inválido o ausente | `401` |
| Rol insuficiente o identidad no vinculada | `403` |
| Oferta inexistente, ajena o vencida | `404` |
| Ya existe una selección | `409` |

### 4. Ejecutar el desembolso

**Ruta:** `POST /api/v1/creditos/desembolsos`

**Entrada:** JWT, cuenta destino y aceptación de términos.

```json
{
  "destinationAccountId": "<uuid>",
  "termsAccepted": true
}
```

**Proceso:**

1. Resolver el cliente autenticado y obtener su selección.
2. Verificar que la selección esté en estado `SELECTED` y que la oferta siga vigente.
3. Comprobar que la cuenta destino pertenezca al cliente, esté activa y use la moneda de la oferta.
4. Obtener el riesgo y registrar la aplicación.

- Riesgo `R`: aplicación `CANCELLED`; no se genera desembolso ni movimiento.
- Riesgo `N`: aplicación `DISBURSED`; se crea el desembolso, se acredita la cuenta y se registra un movimiento `CREDIT`.

| Resultado | HTTP |
|---|---:|
| Solicitud registrada | `201` |
| Datos o aceptación inválidos | `400` |
| JWT inválido o ausente | `401` |
| Rol insuficiente o identidad no vinculada | `403` |
| Selección, oferta o cuenta no disponibles | `404` |
| Selección procesada u operación concurrente | `409` |

### 5. Consultar movimientos

**Ruta:** `GET /api/v1/cuentas/movimientos`

**Entrada:** JWT y filtro opcional `accountId` (UUID).

Devuelve los movimientos del cliente autenticado, ordenados por fecha descendente. Si se especifica una cuenta, debe pertenecer al cliente. Una cuenta no disponible devuelve `404`, un identificador mal formado devuelve `400` y una consulta sin movimientos devuelve una lista vacía.

## Flujo completo

```text
Cliente / consumidor HTTP
  -> obtiene un JWT del proveedor OIDC
  -> consulta elegibilidad
  -> consulta ofertas
  -> selecciona una oferta
  -> solicita el desembolso
  -> consulta movimientos
```

La misma identidad del JWT se utiliza en cada operación: la API no emite un token secundario entre pasos.

## Datos semilla

| Documento | Cliente | Oferta disponible |
|---|---|---|
| `70000001` | Ana Torres | 3 ofertas vigentes |
| `70000002` | Bruno Flores | 2 ofertas vigentes |
| `70000003` | Carla Mendoza | Sin ofertas |
| `70000004` | Diego Salazar | 1 oferta vigente |
| `70000005` | Elena Vargas | 1 oferta vencida |

Los documentos describen datos de ejemplo y no son entrada para los endpoints actuales. El JWT debe presentar un `iss` y `sub` vinculados a un cliente en `customer_identities`.

## Reglas importantes

- Todas las rutas de negocio requieren JWT y el rol `credit-user`.
- La identidad del cliente depende de la pareja `(iss, sub)` y no del documento.
- Un cliente solo puede registrar una selección.
- Las ofertas vencidas o pertenecientes a otro cliente no se pueden seleccionar.
- La cuenta destino debe pertenecer al cliente, estar activa y tener la moneda de la oferta.
- El riesgo `R` cancela la aplicación; el riesgo `N` permite el desembolso.
- La selección pasa de `SELECTED` a `DISBURSED` tras un desembolso exitoso.

## Alcance no implementado

No se exponen operaciones REST para consultar aplicaciones, revertir una selección ni renovar o revocar tokens OAuth2. La emisión y ciclo de vida de los JWT corresponde al proveedor OIDC.
