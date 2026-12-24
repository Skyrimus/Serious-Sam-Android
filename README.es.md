# SeriousAndroid

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android)
![Architecture](https://img.shields.io/badge/Target-ARM64-blue)
![Language](https://img.shields.io/badge/Language-C%2B%2B-00599C?logo=cplusplus)
![Language](https://img.shields.io/badge/Language-Java-orange)
![Status](https://img.shields.io/badge/Status-In%20Development-yellow)
![Version](https://img.shields.io/badge/Version-0.5-yellow)

**Classic gameplay. Modern handheld experience.**

[English](README.md) | [Español](README.es.md)

<p align="center"><img src="app/src/main/res/drawable-nodpi/seriousandroid_logo.png" alt="SeriousAndroid" width="128"></p>

## Acerca de

SeriousAndroid es un port nativo no oficial de código abierto de Serious Sam Classic para Android, basado en Serious Engine de Croteam y el trabajo abierto anterior para Android. Se centra en los mandos, la usabilidad en consolas portátiles, el rendimiento y el mantenimiento, sin emulación.

Ambos encuentros se ejecutan en un APK (`com.seriousandroid`), con motores nativos, datos y ajustes independientes.

## Juegos compatibles

- Serious Sam Classic: The First Encounter (TFE)
- Serious Sam Classic: The Second Encounter (TSE)

Los recursos de las versiones HD y XBLA no son compatibles.

## Objetivos de desarrollo

- Ejecución nativa ARM64 y ARM32.
- Asignación accesible de mandos físicos, perfiles JSON, calibración y navegación fiable.
- Distribuciones táctiles editables, skins, opacidad individual y visibilidad automática.
- Recursos originales de los juegos clásicos, importador integrado y verificación de integridad.
- Presets gráficos, resolución interna, límites de FPS y evaluación de rendimiento.
- Interfaces coherentes en inglés y español, lanzador para consolas portátiles y carátulas originales.
- Estabilidad, compilaciones reproducibles, código mantenible y futura compatibilidad multijugador.

## Estado del proyecto

La versión 0.5 es la candidata a primera release pública. Las compilaciones anteriores se probaron en Retroid Pocket 6. Esta revisión añade tema oscuro común, mapper categorizado, importación de carátulas originales, correcciones nativas y configuración de CI. El APK completo más reciente y los nuevos cambios requieren compilación y validación física antes de distribuirse públicamente.

## Dispositivos objetivo

El desarrollo se centra inicialmente en consolas Android, en particular Retroid Pocket 6. El sistema de entrada admite mandos integrados, USB y Bluetooth; la compatibilidad depende del dispositivo. Android 7.0 (API 24) es el mínimo configurado. Otros dispositivos requieren pruebas.

## Instalación

SeriousAndroid requiere una copia legítima de los juegos originales de PC. Los recursos comerciales no están incluidos. Cuando se publiquen, los APK estarán disponibles en [GitHub Releases](https://github.com/mnarvaezl1999/Serious-Android/releases). Instala una sola vez el APK e importa cada juego por separado.

### Serious Sam Classic: The First Encounter

1. Obtén una copia legítima de [TFE](https://store.steampowered.com/app/41050/Serious_Sam_Classic_The_First_Encounter/).
2. Localiza la instalación y copia sus `.gro` originales y la carpeta `Levels/`, si está presente, a una carpeta accesible desde Android.
3. Abre SeriousAndroid, selecciona **Importar carpeta del juego** debajo de TFE y concede acceso.
4. En **Datos del juego**, verifica o repara los archivos instalados y elige **Jugar**.

El archivo principal original puede ser `1_00_a.gro` o `1_00c.gro`. No renombres ni mezcles ediciones. Ejemplo de estructura (otras ediciones legítimas pueden variar):

```text
SeriousSamTFE/
├── Levels/            (si se incluye)
├── 1_00_a.gro         (o 1_00c.gro)
├── 1_00_music.gro
├── 1_00_scripts.gro   (el nombre puede variar)
├── 1_00_ExtraTools.gro
└── 1_04_patch.gro
```

### Serious Sam Classic: The Second Encounter

1. Obtén una copia legítima de [TSE](https://store.steampowered.com/app/41060/Serious_Sam_Classic_The_Second_Encounter/).
2. Copia sus `.gro` originales a una carpeta separada accesible desde Android.
3. Selecciona **Importar carpeta del juego** debajo de TSE, concede acceso, verifica los datos y elige **Jugar**.

```text
SeriousSamTSE/
├── SE1_00.gro
├── SE1_00_Extra.gro
├── SE1_00_ExtraTools.gro
├── SE1_00_Levels.gro
├── SE1_00_Logo.gro
├── SE1_00_Music.gro
├── 1_04_patch.gro
└── 1_07_tools.gro
```

Los nombres y archivos opcionales dependen de la edición. El CRC detecta archivos instalados dañados, pero no garantiza que estén completos. No mezcles recursos de TFE y TSE. El importador copia los archivos sin borrar el origen. Instala actualizaciones con el mismo certificado y respalda los datos importantes.

### Controles y gráficos

- **Port → Mando físico:** asigna acciones, calibra, guarda y exporta/importa perfiles JSON compartidos. Se utiliza un mando activo durante el juego. Los conflictos se pueden aceptar explícitamente.
- **Port → Controles táctiles:** elige Automático, Siempre o Nunca; abre el editor durante una partida para mover, redimensionar, añadir o quitar controles y ajustar su opacidad individual. Selecciona Automático si antes estaba en Siempre. Se conservan los tres skins y los JSON existentes.
- **NETRICSA:** usa cruceta/sticks, L1/R1, L2/R2 y botones frontales; B/START cierra la interfaz. La navegación se inspira en consolas, sin reproducir la interfaz XBLA.
- **Port → Gráficos:** elige un preset y ejecuta la evaluación de 30 segundos (objetivo de 30/60 FPS). Aplica la recomendación solo tras confirmar.
- **Datos del juego → Elegir carátula original:** selecciona una imagen local de la carátula de cada juego clásico. Quedan en el dispositivo, se optimizan a un máximo de 768 px en su lado mayor y no se redistribuyen con el APK.

### Estructura de almacenamiento

| Datos | Ubicación |
|---|---|
| Archivos originales | `Android/obb/com.seriousandroid/{sstfe,sstse}/` |
| Datos modificables y partidas | `Android/data/com.seriousandroid/files/{sstfe,sstse}/` |
| Distribución táctil | `MobileControls/TouchControls.json` dentro de cada carpeta modificable |
| Perfiles de mandos compartidos | `files/controller-profiles/` privado de la aplicación |
| Carátulas | `files/cover-sstfe.png`, `files/cover-sstse.png` privados |

## Compilación desde el código fuente

### Requisitos

| Componente | Versión |
|---|---|
| JDK | 17 |
| Gradle Wrapper | 8.9 |
| Android Gradle Plugin | 8.7.2 |
| Android SDK | compile / target 30, min 24 |
| Android Build Tools | 34.0.0 |
| Android NDK | 27.0.12077973 |
| CMake | 3.22.1 |
| ABI | arm64-v8a, armeabi-v7a |

### Clonar el repositorio

```bash
git clone --recurse-submodules https://github.com/mnarvaezl1999/Serious-Android.git
cd Serious-Android
git submodule update --init --recursive
```

### Usando Android Studio

1. Instala [Android Studio](https://developer.android.com/studio), abre el repositorio y configura JDK 17.
2. Instala los paquetes SDK, NDK y CMake indicados y sincroniza Gradle.
3. Conecta un dispositivo Android con depuración USB. Usa el módulo unificado `app`.

### Usando la línea de comandos

Instala Android SDK Command-line Tools y los paquetes requeridos:

```bash
sdkmanager "platforms;android-30" "build-tools;34.0.0" "ndk;27.0.12077973" "cmake;3.22.1" "platform-tools"
sdkmanager --licenses
```

En Windows (entorno de compilación de referencia):

```powershell
.\gradlew.bat :app:testReleaseUnitTest :app:assembleRelease -PdevSigning --no-configuration-cache --no-parallel --stacktrace
```

Salida: `app/build/outputs/apk/release/`. `local.properties` debe apuntar al SDK. Otros sistemas requieren validación independiente; existen herramientas de generación de código nativo específicas del sistema anfitrión.

### Firma del APK

`-PdevSigning` usa el certificado local de depuración para pruebas. Para distribución pública independiente, configura tu clave privada de release mediante `signing.properties.example` (cópialo a `signing.properties`, excluido de Git) o las variables de entorno admitidas. Compila con:

```powershell
.\gradlew.bat :app:assembleRelease -PstandaloneRelease --no-configuration-cache --no-parallel --stacktrace
```

Mantén claves y credenciales fuera del control de versiones. Cambiar el certificado impide actualizar la aplicación instalada. El SDK objetivo actual se destina a instalación manual, no implica elegibilidad para Google Play.

### GitHub Actions

El [flujo de CI](.github/workflows/android-ci.yml) configura compilaciones en Windows, pruebas unitarias y artefactos de prueba firmados con clave de desarrollo. CI no publica releases automáticamente. Consulta [Actions](https://github.com/mnarvaezl1999/Serious-Android/actions) para ver el estado y la [validación de release](docs/RELEASE-QUALITY-0.5.md) para las pruebas.

## Hoja de ruta

- [x] Crear SeriousAndroid y unificar ambos encuentros en un APK.
- [x] Implementar versionado independiente.
- [x] Incorporar asignación de mandos físicos y perfiles JSON.
- [x] Incorporar editor táctil, skins y visibilidad automática.
- [x] Incorporar navegación de NETRICSA y deduplicación de entradas.
- [x] Incorporar presets gráficos y evaluador durante la partida.
- [x] Incorporar tema visual común e importación local de carátulas.
- [x] Incorporar correcciones nativas y configuración de CI.
- [ ] Validar la candidata 0.5 en dispositivos físicos y completar CI.
- [ ] Publicar la primera release pública firmada.
- [ ] Ampliar compatibilidad de mandos, vibración, combinaciones y curvas de respuesta.
- [ ] Medir y mejorar rendimiento, frame pacing, memoria y latencia.
- [ ] Evaluar tecnologías modernas de SDK y renderizado.
- [ ] Validar multijugador LAN e IP directa; evaluar servidores dedicados autohospedados y crossplay Android/PC.

## Contribuciones

Las contribuciones, informes de errores y pull requests son bienvenidos. Incluye modelo de dispositivo, versión de Android, encuentro, versión de app, mando, pasos para reproducir y registros pertinentes. No adjuntes recursos comerciales ni credenciales.

[Reportar un problema](https://github.com/mnarvaezl1999/Serious-Android/issues)

## Créditos

- [Croteam](https://github.com/Croteam-official/Serious-Engine) — motor Serious Engine original.
- [Mauricio Narváez](https://github.com/mnarvaezl1999) — responsable de SeriousAndroid.
- [Colaboradores](CONTRIBUTORS.txt) — autores históricos de ports Android y demás colaboradores.

## Licencia

SeriousAndroid conserva licencias originales y atribuciones de terceros. Serious Engine se distribuye bajo la [GNU General Public License versión 2](Serious-Engine/LICENSE). Los recursos comerciales originales y carátulas no se distribuyen con este proyecto. Serious Sam y las marcas asociadas pertenecen a sus respectivos propietarios. Es un proyecto comunitario no oficial, no afiliado ni respaldado por Croteam.

---

**SeriousAndroid — Classic gameplay. Modern handheld experience.**
