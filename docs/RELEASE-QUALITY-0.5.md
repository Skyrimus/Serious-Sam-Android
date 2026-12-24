# SeriousAndroid 0.5 — guía de integración y validación

Base: `Serious-Android-feature-branding-input-v1.zip`, con versión visible 0.5 y código interno anterior 50. El cambio fija `VERSION_CODE=1055` para superar también las compilaciones históricas 1053/1054. Si tu dispositivo tiene una compilación con código mayor, incrementa el valor antes de compilar. El identificador, certificados, directorios, perfiles y claves de preferencias se conservan.

## Compilación local

```powershell
.\gradlew.bat :app:testReleaseUnitTest :app:assembleRelease -PdevSigning --no-configuration-cache --no-parallel --stacktrace
explorer.exe .\app\build\outputs\apk\release\
```

Para distribución usa una clave privada propia, no la efímera del CI. Copia `signing.properties.example` a `signing.properties` (fuera de Git), configura los valores de tu clave o las variables de entorno correspondientes y usa:

```powershell
.\gradlew.bat :app:assembleRelease -PstandaloneRelease --no-configuration-cache --no-parallel --stacktrace
```

La opción `standaloneRelease` requiere firma y permite el SDK objetivo 30 únicamente para distribución independiente. No es una afirmación de compatibilidad con Google Play. La compilación con una clave distinta no puede actualizar la app instalada: respalda primero partidas y perfiles. Conserva el mismo certificado para futuras publicaciones. CI genera APK de prueba con la clave de depuración del runner, no un APK público.

## Interfaz y carátulas

- Tema oscuro común en launcher, Port, mapper y diagnóstico; amarillo, foco visible, medidas dp, EN/ES. El motor conserva su estética clásica.
- En pantallas anchas aparecen ambas tarjetas lado a lado. En pantallas estrechas aparecen en columna. Cada tarjeta tiene Jugar, Importar (si faltan datos), Datos del juego y Port.
- **Datos del juego → Elegir carátula original** permite seleccionar la imagen de la caja de tu edición clásica mediante el selector de Android. La imagen se decodifica en segundo plano con dimensiones acotadas, se reduce hasta 768 px en su lado mayor y se almacena localmente. Se mantiene su relación de aspecto; la copia no necesita conexión. También se puede quitar. No se incluyen imágenes comerciales de terceros sin autorización.
- Referencias visuales de las cajas originales (no una licencia de redistribución): [TFE PC](https://www.mobygames.com/game/3512/serious-sam-the-first-encounter/cover/group-4353/cover-117557/) y [TSE PC](https://www.mobygames.com/game/5623/serious-sam-the-second-encounter/cover/group-4356/cover-11360/).
- Mapper: pestañas por acción, menú de edición/limpieza/inversión, aviso de duplicados, calibración y exportación JSON. Se conserva el esquema versión 1. No se implementan combinaciones ni curvas independientes todavía.
- Editor táctil: opacidad individual opcional, compatible con el JSON anterior; selecciona un control y usa Herramientas → Opacidad. Guardar conserva los cambios; descartar restaura el layout anterior. 0% deja el control invisible; durante la selección se muestra al 100%. Se mantienen los tres skins y el modo automático. No añade nuevos perfiles táctiles por dispositivo.
- Menús del motor: navegación direccional por stick o cruceta y deduplicación. NETRICSA conserva su estado de entradas. Audio, red, partidas y opciones propias del motor siguen en sus menús originales.

## Cambios técnicos

- Corrige lectura/escritura de los cinco bytes del mapa TGA, `sscanf` sin límite, referencia a cadena temporal, referencia nula en cámara libre y máscaras de bits de ambos jugadores. Conserva la API de renderizado original.
- No solicita el mismo tamaño de búfer de SurfaceView repetidamente. Se cachean perfiles de navegación por dispositivo y se invalidan al cambiar estado/dispositivo. Los controles táctiles dejan de reservar bitmaps auxiliares persistentes por vista, y sus listeners de preferencias se desregistran al retirar la vista. No se ha medido mejora de FPS o memoria en hardware.
- Se centraliza `version.properties`, se añade CI de Windows con JDK 17, NDK 27 y CMake 3.22.1, y se traducen comentarios del código propio tocado sin cambiar licencias ni avisos de autoría.

## Puerta de salida de la release (ejecutar en RP6)

1. Instalar sobre una compilación anterior con la misma firma. Confirmar nombre 0.5, datos y partidas intactos.
2. Importar carátulas TFE/TSE, rotar el launcher, navegar con cruceta, stick y botones A/B. Probar importación y reparación GRO; iniciar TFE con `1_00_a.gro` y TSE con `SE1_00.gro`.
3. Jugar al menos 10 minutos en cada encuentro, completar un nivel, guardar/cargar y probar cámara libre si está disponible.
4. Probar NETRICSA: pulsación y liberación de L1/R1, L2/R2, cruceta; ninguna doble entrada. Comprobar pausa/consola y navegación en menús.
5. Probar perfiles existentes, edición de un botón/eje, conflictos, exportar/importar y reconectar mando. Seleccionar Auto, comprobar que se oculta el overlay, desconectar y probar Siempre/Nunca.
6. Editar distribución, tamaño y opacidad de botón y joystick; guardar, salir, reiniciar, verificar cambios; comprobar que Descartar restaura el layout.
7. Comparar preset Calidad y Rendimiento en la misma escena de cada juego. Registrar FPS, estabilidad, RAM y temperatura (sin afirmar mejoras antes de medir). El evaluador actual mide a objetivos 30/60 FPS.
8. Revisar Git diff, CI, firma del APK y archivos sensibles. Publicar solamente tras pasar las pruebas.

## Pendientes y límites

El cambio es una candidata de release: falta compilación Android/NDK completa y ejecución física. No se migra el SDK objetivo, no se sustituye el renderizador, no se reescribe el sistema de red ni la interfaz clásica de cada pantalla. Se debe auditar el resto de comentarios heredados, los menús específicos, perfiles avanzados y compatibilidad multijugador. No se modifica el historial ni los tags existentes.
