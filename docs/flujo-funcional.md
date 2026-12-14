# Flujo funcional

## Objetivo del sistema

Credit Simulator permite determinar si un cliente tiene una oferta crediticia vigente y seleccionar una única oferta para continuar el proceso comercial.

## Actores

### Cliente

Interactúa mediante un documento de identidad de ocho dígitos.

### API

Procesa el documento, obtiene datos del cliente y las ofertas, controla el acceso temporal y registra la selección.

### Customer Database

Contiene los datos maestros de los clientes.

### Credit Database

Contiene las ofertas, la selección realizada y las estructuras posteriores de cuenta y desembolso.

## Casos funcionales

### 1. Consultar elegibilidad

**Entrada:** número de documento.

**Proceso:**

1. Buscar el cliente en `customer_db`.
2. Consultar ofertas cuyo periodo de vigencia contiene la fecha actual.
3. Si existen ofertas, generar un token temporal de tres minutos.

**Resultados:**

- `200`: cliente elegible y token emitido.
- `404`: documento inexistente o sin ofertas activas.

El documento no se utiliza dentro del token; el token queda asociado al UUID interno del cliente.

### 2. Consultar ofertas

**Entrada:** token recibido en el encabezado `X-Access-Token`.

**Proceso:**

1. Verificar que el token exista y no haya vencido.
2. Resolver el UUID del cliente asociado.
3. Buscar únicamente ofertas activas de ese cliente.

**Resultados:**

- `200`: listado de ofertas activas.
- `401`: token ausente, desconocido o vencido.

Una oferta activa cumple simultáneamente:

```text
valid_from <= fecha_actual
fecha_actual <= valid_until
```

### 3. Seleccionar una oferta

**Entrada:** token temporal y código de oferta.

**Proceso:**

1. Validar el token.
2. Validar que el código no esté vacío.
3. Verificar si el cliente ya tiene una selección.
4. Verificar que el código corresponda a una oferta vigente del mismo cliente.
5. Registrar la selección con estado `SELECTED`.

**Resultados:**

| Resultado | Estado |
|---|---:|
| Selección registrada | `201` |
| Token inválido o vencido | `401` |
| Código vacío | `400` |
| Oferta inexistente, ajena o vencida | `404` |
| Selección previa existente | `409` |

### 4. Ejecutar el desembolso

**Entrada:** token temporal, identificador de la cuenta destino y aceptación de términos.

**Proceso:**

1. Validar el token.
2. Obtener la selección vigente del cliente.
3. Verificar que la selección tenga estado `SELECTED`.
4. Confirmar que la oferta siga vigente.
5. Validar que la cuenta pertenezca al cliente, esté activa y tenga la misma moneda que la oferta.
6. Obtener el riesgo del cliente.
7. Registrar la aplicación.

**Resultados según el riesgo:**

- Riesgo `R`: la aplicación queda `CANCELLED`; no se genera desembolso ni movimiento.
- Riesgo `N`: la aplicación queda `DISBURSED`; se crea el desembolso, se acredita la cuenta y se registra un movimiento `CREDIT`.

**Estados adicionales:**

| Resultado | Estado |
|---|---:|
| Solicitud válida | `201` |
| Datos o aceptación inválidos | `400` |
| Token inválido o vencido | `401` |
| Selección, oferta o cuenta no disponibles | `404` |
| Selección ya procesada o operación concurrente | `409` |

## Flujo completo

```text
Cliente
  -> envía documento
  -> recibe token temporal
  -> consulta ofertas con el token
  -> selecciona una oferta
  -> recibe confirmación con el identificador y estado
```

```text
POST consultas
  -> buscar cliente
  -> buscar ofertas activas
  -> existe elegibilidad
      -> generar token
      -> consultar ofertas
      -> seleccionar oferta
      -> desembolsar sobre una cuenta activa
  -> no existe elegibilidad
      -> 404
```

## Datos semilla

| Documento | Cliente | Oferta disponible |
|---|---|---|
| `70000001` | Ana Torres | 3 ofertas vigentes |
| `70000002` | Bruno Flores | 2 ofertas vigentes |
| `70000003` | Carla Mendoza | Sin ofertas |
| `70000004` | Diego Salazar | 1 oferta vigente |
| `70000005` | Elena Vargas | 1 oferta vencida |

## Reglas importantes

- Un cliente solo puede realizar una selección.
- Una selección no permite reutilizar el flujo para otra oferta.
- El token expira después de tres minutos.
- El token es específico del cliente asociado.
- El código de oferta debe pertenecer al cliente autenticado.
- Las ofertas vencidas no pueden seleccionarse.
- El riesgo `R` cancela la aplicación.
- El riesgo `N` permite desembolsar.
- La cuenta destino debe pertenecer al cliente y utilizar la moneda de la oferta.
- El monto desembolsado corresponde al monto de la oferta.
- La selección cambia de `SELECTED` a `DISBURSED` después de un desembolso exitoso.

## Alcance no implementado

No se exponen actualmente operaciones REST para:

- Consultar movimientos.
- Consultar aplicaciones.
- Revertir una selección.
- Renovar o revocar tokens.
