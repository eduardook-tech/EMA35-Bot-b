# EMA35 Bot — Android privado (Alpha 0.3 · base de captura en vivo)

Proyecto fuente Android Studio orientado a HONOR CMA-LX3 / Android 13, para uso local y privado.

## Novedades Alpha 0.3
- Selector de estrategia independiente: EMA35, estrategia del video y comparación.
- Estado de captura actualizado continuamente en la interfaz mientras la app está abierta.
- Indicador de antigüedad del último fotograma para detectar captura detenida.
- Registro de estado separado para no habilitar la estrategia del video antes de verificar sus reglas.

## Novedades Alpha 0.2
- Pipeline inicial de captura real de pantalla mediante MediaProjection, ImageReader y VirtualDisplay.
- Analizador preliminar de píxeles que busca posibles píxeles turquesa (referencia visual inicial de EMA35) y colores de velas verdes/rojas en la región del gráfico.
- Panel muestra el último informe de lectura y nivel de confianza.
- Botón para detener la captura.
- Sigue sin enviar órdenes, pulsar CALL/PUT ni conectarse a Olymp Trade.

## Limitaciones importantes
Este detector es experimental. Identifica grupos de píxeles por color, no reconstruye todavía velas OHLC, no determina qué vela está abierta/cerrada, no calcula la EMA35 desde precios ni confirma que la línea turquesa detectada sea realmente la EMA35. Tampoco cuenta contactos, rechazos o rupturas. La imagen facilitada por el usuario sirve como referencia visual inicial, pero una sola captura no basta para calibrar todas las escalas, temas, zooms y desplazamientos.

La captura de pantalla completa se inicia al conceder el permiso y continúa mientras el servicio está activo; al cambiar a Olymp Trade, el servicio recibe fotogramas de esa pantalla. La interfaz muestra si los fotogramas siguen llegando. El selector de estrategias es funcional como selección, pero la estrategia del video aún no genera señales porque faltan reglas habladas verificadas.

La clasificación de colores NO es una señal de trading. No debe usarse para operar. El modo automático sigue sin implementarse y debe permanecer bloqueado hasta validar muchas capturas consecutivas en DEMO y verificar que el análisis es estable.

## Compilar
Abrir la carpeta en Android Studio (JDK 17 recomendado), sincronizar Gradle y ejecutar `app` > `assembleDebug`. Se requiere Android SDK instalado y acceso a repositorios para descargar dependencias. El entorno de generación no dispone de Android SDK ni Gradle; no se adjunta APK compilado ni se afirma que el proyecto haya sido probado en el teléfono.

## Privacidad y seguridad
No usa API, token ni servidor. La captura requiere consentimiento explícito del sistema Android y muestra una notificación de servicio. Utilizar exclusivamente cuenta DEMO durante el desarrollo.

## Calibración visual EMA35 (actualización)
- Color configurado por el usuario: turquesa.
- El detector busca inicialmente tonos HSV entre 160° y 205°, además de comprobar presencia de velas verdes y rojas.
- El color es solo una pista de localización: no demuestra por sí mismo que la línea detectada sea EMA35. La calibración deberá verificarse con capturas reales del HONOR y con cambios de zoom/tema antes de emitir señales.

## Compilar APK sin instalar Android Studio (GitHub Actions)

Este proyecto incluye `.github/workflows/build-apk.yml`. Para compilarlo en un servidor de GitHub:

1. Crea un repositorio nuevo en GitHub.
2. Sube el contenido de esta carpeta `EMA35_Bot_Android` al repositorio (incluida la carpeta oculta `.github`).
3. Abre la pestaña **Actions** y selecciona **Build EMA35 Bot APK**.
4. Pulsa **Run workflow** si no comenzó automáticamente tras subir los archivos.
5. Cuando termine correctamente, abre la ejecución y descarga el artefacto **EMA35-Bot-debug-APK**.
6. Dentro del ZIP descargado estará `app-debug.apk`, que puedes pasar al teléfono e instalar.

El flujo genera un APK de depuración. La compilación no certifica que la lectura de gráficos ni la ejecución de operaciones estén completas o sean fiables; primero debe probarse en DEMO.
