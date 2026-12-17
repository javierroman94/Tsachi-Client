# Migración de identidad — TSÁCHI

Proyecto personal independiente de Javier Román, Ecuador. Los nombres públicos de los cuatro repositorios son Tsachi-Launcher, Tsachi-Client, Tsachi-Server y Tsachi-Deploy. La marca visible es TSÁCHI; los identificadores técnicos nuevos deben usar ASCII (tsachi). No se modifica el repositorio original NOVA PX Event Launcher.

## Límites de esta etapa

- Se actualizan referencias y documentación, preservando el historial, créditos y avisos de licencia originales.
- Los binarios de releases anteriores no se consideran compilaciones TSÁCHI. No se reasignan ni se sustituyen etiquetas antiguas.
- No usar servicios, Discord, OAuth, endpoints, bases de datos, secretos, telemetría, arte o identificadores operativos de NOVA PX como servicios TSÁCHI.
- Preparar servicios propios y credenciales nuevas antes de habilitar las integraciones. No migrar sesiones ni datos de usuarios.
- Verificar redistribución y licencias de terceros en cada revisión exacta; conservar los avisos existentes.

## Migración técnica pendiente

| Área | Actual / legado | Objetivo |
|---|---|---|
| Client | `com.novapx`, IDs y nombres de JAR/config antiguos | Identidad propia, integración Fabric/Legacy, compatibilidad de perfiles mediante importación explícita |
| Server | variables `NOVA_*`, contenedores y panel anterior | Contratos TSÁCHI, variables compatibles durante transición y control de acceso independiente |
| Deploy | `NOVA_ROOT`, nombres de eggs e imágenes anteriores | Rutas/artefactos TSÁCHI independientes; validar actualización y rollback |
| Launcher | Core Rust TSÁCHI, escritorio Alpha experimental | Identidad definitiva, firma, instalación y lanzamiento real |
| Servicios | Integraciones anteriores no migradas | Cloudflare, Microsoft OAuth y Discord propios; permisos separados |

Antes de publicar: validar builds, pruebas, permisos, seguridad, compatibilidad, instalación limpia y actualización; inventariar referencias restantes y aislar cualquier integración antigua. No borrar datos existentes ni cambiar credenciales automáticamente.

