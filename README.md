# AsistenteDelVelde

App Android en Kotlin para consultar el consumo estimado de batería por app y facilitar acciones de ahorro sin root.

## Funciones

- Conexión con Shizuku mediante ADB o root.
- Lectura de `dumpsys batterystats` mediante un Shizuku UserService.
- Lista de apps ordenadas por consumo estimado en mAh desde la última carga.
- Acceso a los ajustes de batería, datos de fondo y detalles de cada app.
- Activación o desactivación confirmada de Data Saver del sistema.
- Indicador de red medida y recomendaciones para reducir el consumo con datos móviles.
- Interfaz rediseñada con lista eficiente, tarjetas y tema claro/oscuro.
- Acceso al Battery Saver del sistema y consejos adicionales de ahorro.
- Funcionamiento local: la app no envía datos a ningún servidor.

## Requisitos

- Android 8.0 o superior.
- Android Studio con JDK 17 y Android SDK 34.
- Shizuku instalado y iniciado con ADB o root para las funciones que requieren permisos de shell.

## Configuración de Shizuku

1. Instala Shizuku desde su fuente oficial.
2. Vincula el depurado inalámbrico con `adb pair` si tu versión de Android lo permite, o conecta el teléfono por USB.
3. Inicia Shizuku siguiendo su guía oficial para tu versión de Android.
4. Abre AsistenteDelVelde, pulsa **Conectar Shizuku** y concede el permiso cuando Shizuku lo solicite.

En Android 11 o superior también puedes iniciar Shizuku directamente desde el depurado inalámbrico del dispositivo. Los permisos exactos de ADB pueden variar según la versión de Android y la personalización del fabricante.

## Compilación

Abre el proyecto en Android Studio o ejecuta con JDK 17 y SDK 34 instalado:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/`.

## Uso

- **Actualizar consumo**: consulta y ordena las apps por mAh estimados. Si el teléfono está cargando, Android puede no incluir la estimación; en ese caso, desconecta el cargador e inténtalo de nuevo.
- **Optimizar app**: abre los ajustes del paquete para revisar su batería y restricción de datos de fondo. Android requiere que el usuario confirme estos cambios.
- **Ajustes de optimización**: abre la pantalla del sistema para gestionar la optimización de batería.
- **Data Saver**: el interruptor solicita confirmación antes de cambiar el ajuste global. Data Saver limita la actividad de red en segundo plano y puede reducir el consumo con datos móviles, pero también puede retrasar sincronizaciones y notificaciones.

## Limitaciones

- Las cifras de `batterystats` son estimaciones y no equivalen a una medición exacta de cada app.
- ADB no permite todas las operaciones de sistema. Esta app no intenta modificar buckets de standby ni whitelists de Doze.
- El mapa UID–paquete se obtiene con `dumpsys package` dentro del UserService; la app no declara `QUERY_ALL_PACKAGES`.
- Las pruebas de integración con Shizuku requieren un dispositivo real; las pruebas unitarias del parser no lo requieren.
- Si la app se cierra, al volver a abrirla mostrará el último error capturado para que puedas copiar la traza y diagnosticar el fallo.

## Referencias de ahorro

- [SaverTuner en F-Droid](https://f-droid.org/packages/s1m.savertuner/): perfiles de ahorro y controles finos del Battery Saver.
- [Guía oficial de batería de Android](https://support.google.com/android/answer/7664692?hl=es): brillo, tema oscuro, actividad en segundo plano, conexión y ubicación.

La app prioriza acciones seguras y revisables por el usuario. No fuerza standby, desactiva sensores ni modifica whitelists agresivos de Doze.
