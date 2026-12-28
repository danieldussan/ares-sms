# Ares SMS

Android app (`app.aresbot.sms`, Android 11 or newer) that takes the place of the phone's SMS app.
It stores every SMS, shows a notification and lists the messages with their SIM and time. You type
the number of each SIM by hand.

It has no network access, does not send SMS and cannot open MMS.

## Build

Needs JDK 21 and the Android SDK.

```
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew testDebugUnitTest lintDebug assembleDebug
```

## Install

With USB debugging enabled on the phone:

```
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open the app, tap **Usar como app predeterminada**, grant the missing permissions and save the
number of each SIM.

### Xiaomi and Redmi (MIUI)

Before installing, in *Opciones de desarrollador* turn on **Depuración USB** and **Instalar vía USB**
(MIUI may ask for a Mi account). If tapping through `adb` is needed, also **Depuración USB (ajustes
de seguridad)**.

After installing, in the app's settings (*Ajustes > Aplicaciones > Administrar aplicaciones > Ares
SMS*):

- **Inicio automático**: on, so messages are still received after a restart.
- **Ahorro de batería**: *Sin restricciones*.
- **Otros permisos**: allow **SMS de servicio** (without it MIUI can hide verification codes), and
  **Mostrar en pantalla de bloqueo** if you want the notice on the lock screen.
- **Notificaciones**: on.

Menu names change a little between MIUI versions.

### Recent Android versions

If Android refuses the role or a permission for an app installed from a file, open the app's settings,
tap the three dot menu and choose **Permitir ajustes restringidos**, then try again.

## Go back to the previous SMS app

*Ajustes > Aplicaciones > Aplicaciones predeterminadas > App de SMS* and pick the old one (the app's
**Abrir apps predeterminadas** button goes there). Do this **before** uninstalling. The messages
received meanwhile stay in the phone and show up in the old app.
