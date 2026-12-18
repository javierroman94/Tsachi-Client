<div align="center">

# TSÁCHI Client

**Cliente Fabric, HUD y módulos para Minecraft; proyecto en migración a TSÁCHI.**<br />
Menú dentro del juego y módulos de HUD, para **36 versiones** de Minecraft: la 1.15.2 y de la 1.16.5 a la 26.3.

[![Compilación](https://img.shields.io/github/actions/workflow/status/javierroman94/Tsachi-Client/build.yml?style=for-the-badge&labelColor=0e1220&label=build)](https://github.com/javierroman94/Tsachi-Client/actions)
[![Última versión](https://img.shields.io/github/v/release/javierroman94/Tsachi-Client?style=for-the-badge&color=f2b84b&labelColor=0e1220&label=versi%C3%B3n)](https://github.com/javierroman94/Tsachi-Client/releases/latest)
[![Licencia MIT](https://img.shields.io/badge/licencia-MIT-5fd38d?style=for-the-badge&labelColor=0e1220)](LICENSE)
![Fabric](https://img.shields.io/badge/Fabric-1.15.2%20%E2%86%92%2026.3-4cc9f0?style=for-the-badge&labelColor=0e1220)

### [Consultar las versiones históricas](https://github.com/javierroman94/Tsachi-Client/releases/latest)

Integración futura con **[TSÁCHI Launcher](https://github.com/javierroman94/Tsachi-Launcher)**. No se ha publicado todavía una versión reidentificada.

La CI de TSÁCHI produce artefactos de prueba (accesibles según los permisos del repositorio) y un catálogo de previsualización `tsachi-client-preview-catalog` con versión de Minecraft, Java, familia Fabric, nombre exacto del JAR, tamaño y SHA-256 de cada compilación. La matriz actual contiene 39 objetivos (incluidos tres Legacy experimentales). La publicación automática de releases y Modrinth heredada está deshabilitada durante la migración. El canal interno describe su estado de desarrollo, no un control de acceso. El catálogo no está firmado, no es un canal de instalación y no certifica el arranque del juego; la integración pública requiere identidad y firma propias, licencias revisadas y pruebas reales.

</div>

---

## Ecosistema TSÁCHI

Proyecto independiente de Javier Román, Ecuador. No es una actualización oficial de NOVA PX.

| Repositorio | Función | Estado |
|---|---|---|
| [TSÁCHI Launcher](https://github.com/javierroman94/Tsachi-Launcher) | Launcher, núcleo Rust, perfiles y mods | Desarrollo |
| [TSÁCHI Client](https://github.com/javierroman94/Tsachi-Client) | Cliente Fabric, HUD y módulos | Base heredada; migración |
| [TSÁCHI Server](https://github.com/javierroman94/Tsachi-Server) | Administración local de motores, métricas y respaldos | Alpha experimental |
| [TSÁCHI Deploy](https://github.com/javierroman94/Tsachi-Deploy) | Instalación, integridad y rollback de binarios | Alpha experimental |

TSÁCHI Core API, Bridge, servicios independientes y red multijugador son objetivos de desarrollo, no servicios de producción confirmados. Horizon es un motor externo cuya compatibilidad completa aún debe validarse. Las versiones publicadas anteriormente mantienen su nombre e historial. Consulta [la política de migración](docs/IDENTITY-MIGRATION.md).

## Funciones de la base heredada

La sección siguiente describe la compilación histórica Nova Client, no una versión TSÁCHI validada. Los nombres de interfaz, rutas, funciones de eventos y arte mencionados son históricos y requieren migración o desactivación antes de distribuir una compilación independiente.

Abre el menú con **Shift derecho** y activa o desactiva cada módulo. Tu elección se guarda en `config/nova-client.json`.

Cada mod con opciones tiene un **engranaje** en su tarjeta: formato del FPS, color del texto, fondo (Oscuro, Nova o sin fondo), barra espaciadora de las teclas, durabilidad en número o porcentaje, nivel de zoom… con vista previa en directo. Con **Editar HUD** arrastras cada elemento (FPS, CPS, coordenadas, teclas, armadura) a donde quieras; se pega a los bordes, al centro y a los demás elementos, y se mantiene en su sitio aunque cambies el tamaño de la ventana. **Reiniciar** lo devuelve todo arriba a la izquierda.

El menú es un panel de mods con pestañas (Todos, Activos, Modos, HUD, Visual, Cámara, Rendimiento, Jugador y Utilidades), buscador y tarjetas **ACTIVADO / DESACTIVADO**. Cada módulo se puede encender o apagar con una tecla propia: están en *Opciones → Controles → Nova Client* (sin asignar al principio).

En **Editar HUD** hay tres **perfiles**: elige un hueco (1, 2 o 3) y pulsa **Guardar** para guardar qué elementos están encendidos y dónde está cada uno; al pulsar un hueco con perfil, se aplica. Sirve, por ejemplo, para una distribución al jugar y otra al grabar.

En todas las versiones, la pantalla de inicio de Nova sustituye a la de Minecraft: botón **JUGAR**, versión de Minecraft, perfil (modo PvP o Clásico), tu cuenta el **evento de Nova PX** en curso o el próximo (con cuenta atrás; se entra desde el Nova PX Event Launcher) y una campana con avisos: evento, **versión nueva de Nova Client**, si falta **Sodium** y el estado del texture pack Nova. **Menú de Minecraft** abre la pantalla original.

| Módulo | Qué hace |
|---|---|
| **FPS** | Fotogramas por segundo. |
| **CPS** | Clics por segundo (izquierdo \| derecho), contados cada tick, sin depender de los FPS. |
| **Coordenadas** | Posición y hacia dónde miras. |
| **Teclas** | W A S D y espacio en pantalla; se iluminan al pulsarlas. |
| **Armadura** | Tu armadura y el objeto en mano con su durabilidad. |
| **Modo PvP** | Lo máximo de FPS al momento: gráficos bajos, sin nubes ni sombras, sin balanceo de cámara, con CPS y teclas en pantalla. Apaga el modo Clásico. |
| **Modo Rendimiento** | Para ordenadores modestos: lo más ligero (distancia 6, o 4 en el nivel «Máximo»; gráficos rápidos, sin iluminación suave, nubes, sombras ni mipmaps). Apaga los otros modos. Su engranaje abre **Mods de optimización**. |
| **Modo Clásico** | Para construir y explorar: gráficos bonitos, nubes, sombras, coordenadas y animaciones suaves. Apaga el modo PvP. |
| **Tiempos de fotograma** | Milisegundos por fotograma y el «1 % bajo» (los FPS del 1 % de fotogramas más lentos, que es lo que se nota como tirones). Sirve para medir antes y después de optimizar. |
| **Bioma** | El bioma en el que estás, con su nombre en el idioma del juego. |
| **Información del servidor** | «Un jugador» o «Multijugador». La dirección o el nombre del servidor son opcionales (apagados por defecto para no enseñarlos en directos). |
| **Pociones** | Efectos activos con su nivel y el tiempo que queda. |
| **Ping** | Tu latencia con el servidor. |
| **Reloj** | La hora de tu ordenador (24 o 12 horas). |
| **Memoria** | Memoria que usa el juego. |
| **Zoom** | Mantén **C** para acercar la vista (suave, normal o fuerte); al soltar vuelve tu FOV. |
| **Correr siempre** | Corres al avanzar sin mantener la tecla de correr. |
| **Animaciones suaves** | El jugador respira, gira el torso al caminar y se inclina al correr (1.16.5 a 1.21.1). |

**Menos carga en ordenadores modestos:** activa el **Modo Rendimiento** y, sobre todo, instala los **mods de optimización** (engranaje del Modo Rendimiento, o el aviso de la campana): con un clic Nova Client descarga de Modrinth **Sodium, Lithium, FerriteCore, ModernFix, Entity Culling, ImmediatelyFast, C2ME** (genera y carga chunks en paralelo), **Not Enough Crashes** (si falla un mod, el juego no se cierra) y **Log Cleaner** para tu versión de Minecraft, comprueba la huella SHA-512 de cada archivo y solo descarga desde `cdn.modrinth.com`. Reinicia el juego al terminar. (El perfil Nova del launcher ya los instala.) Nova Client no promete una cifra de FPS: depende del equipo. Mídelo tú con el módulo **Tiempos de fotograma** (milisegundos y «1 % bajo») antes y después de instalar los mods.

Si tienes **Mod Menu**, Nova Client aparece en la lista de mods con su botón de configuración, que abre el panel de Nova.

Con Nova Client la ventana se llama **Nova PX · Minecraft …** y F3 muestra **nova** como cliente.

El HUD se oculta solo con F1 y con el menú de depuración (F3).

## 🎨 Texture pack Nova

Un texture pack propio para que los menús combinen con el cliente: **azul noche con acento cian**, botones con brillo al pasar el ratón, hotbar con selector luminoso, mira cian, inventario y cofres en panel claro (el texto sigue leyéndose) y fondo de menús con estrellas.

- **Un solo archivo para todas las versiones:** `Nova-Pack.zip` (en cada [release](https://github.com/javierroman94/Tsachi-Client/releases/latest)). Funciona de la 1.15.2 a la 26.x.
- **Instalación:** ponlo en la carpeta `resourcepacks` y actívalo en *Opciones → Paquetes de recursos*. Si el juego avisa «hecho para otra versión», se puede usar igual.
- Cambia: botones, hotbar, barra de XP arcoíris, mira, inventario, cofres y fondos de menú (con animaciones RGB desde la 1.20.2), **todos los ores con marco brillante** y los **ítems de minerales y comida** con dibujo sombreado.
- Se genera con `python3 tools/gen_pack.py` (necesita Pillow); los dibujos son propios, no copian los de Minecraft.

## 📥 Instalación

1. Instala [Fabric Loader](https://fabricmc.net/use/) y el [Fabric API](https://modrinth.com/mod/fabric-api) de tu versión (en 26.x hace falta Java 25).
2. Descarga de [Releases](https://github.com/javierroman94/Tsachi-Client/releases/latest) el `.jar` que coincide con tu versión de Minecraft.
3. Ponlo en la carpeta `mods` de tu perfil.

**Modpack de Modrinth:** cada release incluye un `Nova-Client-<versión>.mrpack` (Nova Client, Fabric API y los mods de optimización). Se abre con la app de Modrinth, Prism Launcher o ATLauncher y lo instala todo de una vez.

La instalación automática con TSÁCHI Launcher está pendiente; las instrucciones anteriores se refieren a los artefactos históricos.

## 🎮 Versiones compatibles

| Minecraft | Java | Archivo |
|---|---|---|
| 1.7.10 (Legacy Fabric, experimental) | Java 8 | `nova-client-0.10.0+mc1.7.10.jar` |
| 1.8.9 (Legacy Fabric, experimental) | Java 8 | `nova-client-0.10.0+mc1.8.9.jar` |
| 1.12.2 (Legacy Fabric, experimental) | Java 8 | `nova-client-0.10.0+mc1.12.2.jar` |
| 1.15.2 | Java 8 | `nova-client-0.10.0+mc1.15.2.jar` |
| 1.16.5 | Java 8 | `nova-client-0.10.0+mc1.16.5.jar` |
| 1.17 | Java 16 | `nova-client-0.10.0+mc1.17.jar` |
| 1.17.1 | Java 16 | `nova-client-0.10.0+mc1.17.1.jar` |
| 1.18 | Java 17 | `nova-client-0.10.0+mc1.18.jar` |
| 1.18.1 | Java 17 | `nova-client-0.10.0+mc1.18.1.jar` |
| 1.18.2 | Java 17 | `nova-client-0.10.0+mc1.18.2.jar` |
| 1.19 | Java 17 | `nova-client-0.10.0+mc1.19.jar` |
| 1.19.1 | Java 17 | `nova-client-0.10.0+mc1.19.1.jar` |
| 1.19.2 | Java 17 | `nova-client-0.10.0+mc1.19.2.jar` |
| 1.19.3 | Java 17 | `nova-client-0.10.0+mc1.19.3.jar` |
| 1.19.4 | Java 17 | `nova-client-0.10.0+mc1.19.4.jar` |
| 1.20 | Java 17 | `nova-client-0.10.0+mc1.20.jar` |
| 1.20.1 | Java 17 | `nova-client-0.10.0+mc1.20.1.jar` |
| 1.20.2 | Java 17 | `nova-client-0.10.0+mc1.20.2.jar` |
| 1.20.3 | Java 17 | `nova-client-0.10.0+mc1.20.3.jar` |
| 1.20.4 | Java 17 | `nova-client-0.10.0+mc1.20.4.jar` |
| 1.20.5 | Java 21 | `nova-client-0.10.0+mc1.20.5.jar` |
| 1.20.6 | Java 21 | `nova-client-0.10.0+mc1.20.6.jar` |
| 1.21 | Java 21 | `nova-client-0.10.0+mc1.21.jar` |
| 1.21.1 | Java 21 | `nova-client-0.10.0+mc1.21.1.jar` |
| 1.21.2 | Java 21 | `nova-client-0.10.0+mc1.21.2.jar` |
| 1.21.3 | Java 21 | `nova-client-0.10.0+mc1.21.3.jar` |
| 1.21.4 | Java 21 | `nova-client-0.10.0+mc1.21.4.jar` |
| 1.21.5 | Java 21 | `nova-client-0.10.0+mc1.21.5.jar` |
| 1.21.6 | Java 21 | `nova-client-0.10.0+mc1.21.6.jar` |
| 1.21.7 | Java 21 | `nova-client-0.10.0+mc1.21.7.jar` |
| 1.21.8 | Java 21 | `nova-client-0.10.0+mc1.21.8.jar` |
| 1.21.9 | Java 21 | `nova-client-0.10.0+mc1.21.9.jar` |
| 1.21.10 | Java 21 | `nova-client-0.10.0+mc1.21.10.jar` |
| 1.21.11 | Java 21 | `nova-client-0.10.0+mc1.21.11.jar` |
| 26.1 | Java 25 | `nova-client-0.10.0+mc26.1.jar` |
| 26.1.1 | Java 25 | `nova-client-0.10.0+mc26.1.1.jar` |
| 26.1.2 | Java 25 | `nova-client-0.10.0+mc26.1.2.jar` |
| 26.2 | Java 25 | `nova-client-0.10.0+mc26.2.jar` |
| 26.3 | Java 25 | `nova-client-0.10.0+mc26.3.jar` |

Cada versión se compila por separado en GitHub Actions (pestaña *Actions*) y al subir una etiqueta `vX.Y.Z` se publican todos los `.jar` en una sola release.

## 🛠️ Para desarrolladores

Requisitos: Java 21 y Gradle 9.2 o superior.

```bash
gradle build                                   # compila la versión de gradle.properties
gradle build -Pminecraft_version=1.20.4 \
  -Pyarn_mappings=1.20.4+build.3 -Pfabric_version=0.97.3+1.20.4 \
  -Pjava_version=17 -Pmc_range="~1.20.4" -Pcompat=base
```

Los parámetros de cada versión están en [`versions.json`](versions.json), que también usa la compilación automática.

### Añadir un módulo
1. Crea una clase en `src/main/java/com/novapx/client/modules/` que extienda `Module`.
2. Regístrala en `ModuleManager`.

### Diferencias entre versiones
El código es común; lo que cambia entre versiones de Minecraft vive en clases pequeñas por «familia» (`src/fam-*`) y en una clase `Compat` con variantes en `src/compat/` (1.20 en adelante). Las versiones 26.x usan nombres oficiales de Mojang y tienen su propio proyecto en [`mj26/`](mj26) (Gradle 9.8 y Java 25).

| Familia | Versiones |
|---|---|
| `ms15` | 1.15.2 |
| `ms16` | 1.16.5 – 1.17 |
| `ms17` / `ms18` / `ms180` | 1.17.1 – 1.18.2 |
| `ms19` / `ms193` / `ms194` | 1.19 – 1.19.4 |
| `dc` + `compat` | 1.20 – 1.21.11 |
| `mj26` (a/b) | 26.1 – 26.3 |

## 📄 Licencia

[MIT](LICENSE), con copyright original conservado. TSÁCHI Client no está afiliado a Mojang Studios ni a Microsoft.
