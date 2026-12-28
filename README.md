<p align="center">
  <img src="app/src/main/res/drawable-xxxhdpi/figueroa_593.png" width="120" alt="J.E.F.A +593">
</p>

# Inicio Figueroa-593

[Descargar APK firmado](https://figueroa-plataforma.vercel.app/figueroa.apk) · [Instalación con Downloader](https://figueroa-plataforma.vercel.app/#/plataformas)

La edición pública 3.10.0 usa el identificador `com.gathin.tvhome.figueroa593`. Se instala por separado de la versión de prueba. Al abrirla por primera vez puedes probarla o solicitar el cambio de inicio si la TV lo permite.

Para compilar la edición pública ejecuta `gradlew assembleRelease testReleaseUnitTest`. El APK optimizado se genera sin firmar. Las actualizaciones requieren la misma clave privada de distribución y un código de versión mayor.

Lanzador en español para Android TV y Google TV. El carrusel muestra cinco aplicaciones y destaca la seleccionada en el centro. Puedes recorrerlo en ambas direcciones sin detenerte en los extremos.

## Uso con el mando

| Acción | Control |
| --- | --- |
| Recorrer aplicaciones | Izquierda o derecha |
| Abrir la aplicación central | OK |
| Mover una aplicación | Mantén OK sobre ella y elige Mover |
| Abrir Entradas, Wi-Fi, Fotos o Configuración | Arriba |
| Cambiar de fuente | Fotos → Tipografía |
| Cambiar o eliminar un fondo | Fotos → Fondo de pantalla → Elegir foto de la TV |
| Ajustar los dos tonos y elegir fondo fijo o animado | Fotos → Fondo de pantalla → Fondos de colores → Personalizar |
| Elegir la fuente del protector en Google TV | Fotos → Protector de pantalla → Fuente |

### Fondos personales

Selecciona **Subir foto desde el móvil** en la galería. Conecta el móvil y el televisor a la misma red de confianza, escanea el QR y elige una foto. La vista previa permite guardarla, usarla fija o darle movimiento. El envío local usa HTTP sin cifrado y el código caduca a los tres minutos. La página reduce la imagen a un máximo de 1920 × 1080 y 1,5 MB por envío.

**Eliminar imagen** pide confirmación y borra solo la copia del lanzador. Al borrar el fondo activo se aplica Aurora fija. Al desinstalar el lanzador se pierde la galería local.

## Botón de configuración del mando

Inicio reconoce las teclas de notificaciones (83) y ajustes (176) como accesos a Configuración. En algunos mandos, el botón de notificaciones también abrirá Ajustes.

Si el botón falla dentro de otras aplicaciones, abre **Configuración → Accesibilidad → Botón Inicio** y activa el servicio de Inicio Figueroa-593. El servicio puede recibir pulsaciones en otras aplicaciones. Puedes desactivarlo en el mismo menú. La disponibilidad depende del televisor.

## Privacidad y TV en vivo

Estos ajustes son opcionales y se aplican en cada televisor. Instalar el APK no cambia los permisos del sistema ni desactiva aplicaciones.

- En **Configuración → Privacidad → Ubicación**, desactiva **Estado de ubicación** y, si aparece, **Búsqueda siempre disponible**. Las solicitudes recientes muestran un historial.
- En **Privacidad**, desactiva el acceso al micrófono y a la cámara. Puedes reactivarlos en el mismo menú cuando los necesites.
- En **Configuración → Aplicaciones → Google**, puedes desinstalar las actualizaciones y desactivar la aplicación. Esto puede impedir la búsqueda y el uso del Asistente. Para recuperarlos, habilita Google, actualízala desde Play Store y permite el micrófono si usas la voz.
- En **Configuración → Aplicaciones → TV en vivo**, elige **Forzar detención** para cerrarla temporalmente. Puede volver a iniciarse al usar el sintonizador.

## Compilación

Se necesitan JDK 17 y Android SDK 34 con Build Tools 34.0.0. Define `JAVA_HOME` y `ANDROID_HOME` o abre el proyecto en Android Studio. El mínimo de instalación es Android 8.0 (API 26). La personalización se ha probado en Google TV 14, placa Changhong DVB64.

En Windows, desde la raíz del proyecto, ejecuta

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

En macOS o Linux, usa `./gradlew assembleDebug testDebugUnitTest`. El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Instalación de prueba

Conecta por ADB un televisor propio y autorizado. En Windows, añade Android Platform Tools al PATH y sustituye IP y PUERTO por el destino que aparece en `adb devices`.

```powershell
.\compilar-instalar.ps1 -Destino "IP:PUERTO"
```

El script compila, instala para el usuario principal y abre el lanzador. Conserva el inicio anterior. El identificador de paquete es `com.gathin.tvhome`. Android exige la misma firma para actualizar una instalación previa. Conserva la clave original en privado.

Comprueba el botón Inicio, las entradas y el mando antes de elegir un inicio predeterminado. La instalación no desactiva paquetes del sistema. Los ajustes específicos de un modelo pueden afectar al Wi-Fi y al arranque en otros equipos.

## Recuperación y depuración

Desde Fotos → Configuración avanzada puedes comprobar el inicio predeterminado, gestionar aplicaciones y abrir los controles de privacidad. Para cambiar de lanzador, usa Volver al inicio anterior. El procedimiento por ordenador es específico de la placa DVB64. Revisa cada aplicación antes de habilitarla. El script `restaurar.ps1` requiere los archivos privados originales de esa TV, incluidos `backup/properties.txt`, `backup/disabled-0.txt` y `cambios.txt`. El marcador `inicio-modificado` habilita el paso que devuelve Inicio a Google TV. No se distribuyen esos archivos. Verifica que el inicio original funciona antes de desinstalar este lanzador.

Al terminar, desactiva la depuración inalámbrica, revoca las autorizaciones y desactiva la depuración USB y de red. Comprueba el puerto inalámbrico antes de reiniciar y el 5555 después con `python adb-closed.py IP PUERTO`. Un tiempo de espera no confirma el cierre.

## Créditos

Basado en [CleanYourTV de Gathin](https://github.com/Gathin23/cleanyourtv/tree/3fec8ad83ab18090aa54b6e74e224f738ab8a088), bajo [licencia MIT](LICENSE). La edición pública incluye Lora, Playfair Display, Cormorant Garamond, Manrope, Montserrat y Outfit. Las licencias de fuentes, iconos y ZXing se encuentran en [assets/licenses](app/src/main/assets/licenses), [FONT-LICENSE-OFL.txt](FONT-LICENSE-OFL.txt) e [ICONS-LICENSE-FLUENT-EMOJI.txt](ICONS-LICENSE-FLUENT-EMOJI.txt).
