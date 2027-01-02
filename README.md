# Ares Complementos

Antes **Ares SMS**. Se actualiza sobre la app ya instalada y conserva la vinculación.

Recibe los SMS en tu teléfono Android y envía los códigos de verificación a
[Ares Connect](https://github.com/danieldussan/ares-connect-releases), sin copiarlos a mano.

[English](README.en.md) · Español

[**Descargar el APK**](https://github.com/danieldussan/ares-sms/releases/latest) · Android 11 o superior

## Qué hace

- Reemplaza la app de SMS del teléfono: guarda cada mensaje, avisa y los lista con su SIM y su hora.
- Detecta los códigos y permite copiarlos con un toque.
- Vinculada con Ares Connect, le envía solo los códigos de verificación compatibles.
- Distingue a qué SIM llegó cada mensaje.
- Si Ares Connect lo configura, vuelve a activar la depuración inalámbrica después de reiniciar o cambiar de Wi-Fi.

No envía SMS ni abre MMS. La interfaz está en español.

## Compatibilidad

Funciona en teléfonos con Android 11 o superior y SIM; no es exclusiva de ninguna marca. Se ha
probado en **Redmi Note 8** y **Redmi Note 9S**. Algunos fabricantes limitan las apps en segundo
plano: revisa [los ajustes del teléfono](#ajustes-del-teléfono).

La detección automática del número de la SIM solo está disponible con **Tigo Colombia**. Con
cualquier otro operador se escribe a mano.

## Instalación

1. Descarga `ares-sms-<version>.apk` de las
   [versiones publicadas](https://github.com/danieldussan/ares-sms/releases/latest). El archivo
   `.sha256` permite comprobar la descarga.
2. Ábrelo en el teléfono y autoriza la instalación.
3. Abre Ares Complementos, toca **Usar como app predeterminada** y concede los permisos.
4. Guarda el número de cada SIM, con `+` y el código del país. Cada SIM lleva el suyo.

Si Android rechaza la función o un permiso por ser una app instalada desde un archivo, abre los
ajustes de la app, toca el menú de tres puntos, elige **Permitir ajustes restringidos** y reintenta.

## Vincular con Ares Connect

Solo hace falta para enviar los códigos; requiere una suscripción activa de
[Ares](https://aresbot.app).

1. En Ares Connect, pide un código de vinculación (vale 10 minutos, un solo uso).
2. En la app, escríbelo o pégalo, deja o cambia el nombre del teléfono y toca **Vincular**.
3. Si la app ofrece quitar la restricción de batería, acepta: un código de más de 5 minutos se
   descarta.

## Wi-Fi para Ares Connect

Android apaga la depuración inalámbrica al reiniciar y cuando se pierde o cambia el Wi-Fi. La app
puede volver a activarla cuando el teléfono tenga una red Wi-Fi sin límite de datos, sin dejar ningún
proceso abierto. Requiere el permiso `WRITE_SECURE_SETTINGS`, que solo se concede desde un computador
por `adb`: lo hace Ares Connect, no hay interruptor en la app. Sin el permiso, no hace nada.

Si Android la vuelve a apagar, reintenta hasta cinco veces después de reiniciar; tras un cambio de
Wi-Fi lo intenta una vez por conexión. Si el teléfono pasó por un Wi-Fi donde la depuración no está
permitida, al llegar a otro la activa en un par de minutos; mientras está apagada, la app revisa el
Wi-Fi cada uno o dos minutos.

Si apagas la depuración inalámbrica a mano en los ajustes de Android, la app puede volver a activarla,
como mucho una vez por conexión Wi-Fi. Para detenerlo, usa el interruptor en Ares Connect.

## Privacidad

Los SMS se quedan en el teléfono. Al vincularla, por cada código de verificación compatible salen de él:

- el número de la SIM a la que llegó,
- los 6 dígitos,
- hace cuánto llegó.

Ares también recibe los números guardados de las SIM, el nombre del teléfono y si el envío está
activo. No se envía ningún otro SMS ni el texto de los mensajes. El interruptor de envío de la app
detiene los códigos; **Desvincular** quita el teléfono de Ares.

Un SMS es compatible cuando nombra al servicio que se está verificando y tiene exactamente un código
de 6 dígitos.

## Ajustes del teléfono

En cualquier marca, deja las notificaciones activas y la batería de Ares Complementos **sin restricciones**.
[dontkillmyapp.com](https://dontkillmyapp.com) explica cómo hacerlo según el fabricante.

**Xiaomi, Redmi y POCO (MIUI):** en *Ajustes > Aplicaciones > Administrar aplicaciones > Ares Complementos*:

- **Inicio automático:** activado, para seguir recibiendo y reactivar la depuración inalámbrica.
- **Ahorro de batería:** *Sin restricciones*.
- **Otros permisos:** permite **SMS de servicio** (sin esto pueden ocultarse los códigos) y, si
  quieres el aviso con el teléfono bloqueado, **Mostrar en pantalla de bloqueo**.

Los nombres de los menús cambian un poco entre versiones.

## Volver a tu app de SMS anterior

En *Ajustes > Aplicaciones > Aplicaciones predeterminadas > App de SMS* elige la anterior (el botón
**Abrir apps predeterminadas** lleva ahí). Hazlo **antes** de desinstalar. Los mensajes recibidos
quedan en el teléfono y aparecen en la otra app.

## Desarrollo

Requiere JDK 21 y el SDK de Android.

```bash
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Para instalar por `adb`, activa **Depuración USB**. En MIUI activa también **Instalar vía USB** (puede
pedir una cuenta Mi) y, para controlar la pantalla por `adb`, **Depuración USB (ajustes de
seguridad)**.

Una compilación debug puede usar un servidor local: añade `-PapiBase=http://localhost:8787` y
ejecuta `adb reverse tcp:8787 tcp:8787`. La versión publicada solo habla con
`https://connect.aresbot.app`.

La firma de la versión publicada es distinta de la debug: para pasar de una a otra hay que
restaurar la app de SMS anterior, desinstalar, instalar y vincular de nuevo.

### Publicar una versión

Cada push a `main` ejecuta las pruebas y compila un APK firmado. Se publica la release
`v<versionName>` si aún no existe: sube `versionName` y `versionCode` en `app/build.gradle.kts`.

Una vez por repositorio, con `gh` autenticado: `scripts/set-release-secrets.sh`. Crea la clave de
firma en `~/.config/ares-sms/` (haz una copia) y la sube como secretos de Actions.

## Licencia

[MIT](LICENSE). Avisos de terceros: [THIRD_PARTY.md](THIRD_PARTY.md).
