# Documentación técnica

Esta documentación describe el proyecto desde dos perspectivas complementarias:

- [Flujo funcional](flujo-funcional.md): qué hace el sistema, qué actores participan y qué respuestas produce.
- [Flujo técnico](flujo-tecnico.md): cómo está construido, cómo fluye una solicitud por las capas y cómo están conectadas las fuentes de datos.

## Alcance

El proyecto implementa consulta de elegibilidad, consulta y selección de ofertas, desembolso y consulta de movimientos. La identidad del cliente y el acceso a las rutas se resuelven mediante JWT OIDC; no se usa el token temporal propio descrito en documentación previa.
