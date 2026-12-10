# Recordatorios (Actividad 3) – Programación Mobile

Aplicación Android de recordatorios con Kotlin, Jetpack Compose y Material 3.
Esta versión agrega persistencia local (Room y DataStore), un repositorio local-first
y sincronización con un servicio remoto mediante Retrofit y OkHttp.

- Alumno: Anthon Noel Cueto Contreras
- Rama: `actividad-3`
- Probada en: emulador Pixel 7, Android 13 (API 33)

## Requisitos

- Android Studio con el SDK de Android 37 (`compileSdk 37`, `targetSdk 37`, `minSdk 33`).
- JDK incluido con Android Studio.
- Un dispositivo virtual o físico con Android 13 (API 33) o superior.

## Configuración

1. Abrir la carpeta del proyecto en Android Studio y esperar la sincronización de Gradle.
2. Abrir el archivo `local.properties` de la raíz (Android Studio lo crea con la línea `sdk.dir`).
3. Agregar las líneas de `local.properties.example`:

```properties
api.baseUrl=https://recordatorios.ejemplo.local/api/
api.key=
api.simulado=true
```

| Propiedad | Descripción |
|---|---|
| `api.baseUrl` | URL base del servicio remoto. Debe terminar en `/`. |
| `api.key` | Clave de acceso. Puede quedar vacía. Se envía en la cabecera `X-Api-Key` solo si tiene valor. |
| `api.simulado` | `true` usa el servicio simulado dentro de la app (no necesita servidor). `false` usa `api.baseUrl`. |

`local.properties` no se sube al repositorio. Si el archivo no tiene estas propiedades,
la app usa valores de ejemplo y el servicio simulado.

## Compilar y ejecutar

- Desde Android Studio: elegir la configuración `app`, el dispositivo y pulsar Run.
- APK de depuración desde la terminal:

```
gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Servicio remoto

Con `api.simulado=false` el servicio debe ofrecer:

| Método | Ruta | Descripción |
|---|---|---|
| GET | `recordatorios` | Lista de recordatorios. |
| PUT | `recordatorios/{id}` | Crea o actualiza (idempotente). |
| DELETE | `recordatorios/{id}` | Elimina. Un 404 se considera cumplido. |

Con el servicio simulado, la pantalla **Ajustes** permite elegir su comportamiento:
servicio normal, sin conexión, tiempo de espera agotado, error 500 y solicitud inválida.

## Arquitectura

- `ui/`: pantallas Compose, ViewModel y UiState (listado, creación, detalle y ajustes).
- `data/local/`: Room (entidad, DAO y base de datos).
- `data/preferences/`: DataStore (tema, mostrar completados y orden).
- `data/remote/`: Retrofit, OkHttp, DTO y servicio simulado.
- `data/mapper/`: mapeos entre DTO, entidad y modelo de dominio.
- `data/sync/`: sincronizador y observador de conectividad.
- `data/RecordatorioRepositorioLocalFirst.kt`: repositorio que coordina las fuentes de datos.

Room es la fuente de verdad de la interfaz. Cada cambio se guarda primero en Room como
`PENDIENTE` y luego se sincroniza sin duplicar registros.
