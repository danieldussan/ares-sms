# Ares SMS

Android app (`app.aresbot.sms`, Android 11 or newer) that takes the place of the phone's SMS app.
It stores every SMS, shows a notification and lists the messages with their SIM and time. You type
the number of each SIM by hand (or asks Tigo for it). Linked with Ares Connect, it sends it the
WhatsApp verification codes.

It does not send SMS and cannot open MMS.

## Link with Ares

1. In Ares Connect, ask for a link code (valid 10 minutes, one use).
2. In the app, type or paste it, keep or change the phone name, and tap **Vincular**.
3. Save the number of each SIM. The two must be different.
4. If the app offers to lift the battery restriction, accept: a code older than 5 minutes is dropped.

**What leaves the phone:** for each WhatsApp code, the number of the SIM it arrived to, the 6 digits
and how long ago it arrived. Ares also gets the saved numbers of the SIMs, the phone name and whether
forwarding is on. No other SMS and no message text is sent. The switch **Enviar códigos de WhatsApp**
stops the codes; **Desvincular** removes the phone from Ares.

An SMS is taken as a WhatsApp code when it says "WhatsApp" and has exactly one code of 6 digits.

## Build

Needs JDK 21 and the Android SDK.

```
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew testDebugUnitTest lintDebug assembleDebug
```

A debug build can talk to a local server: add `-PapiBase=http://localhost:8787` and run
`adb reverse tcp:8787 tcp:8787`. A release build only talks to `https://connect.aresbot.app`.

## Release

Every push to `main` runs the tests and builds a signed APK. A GitHub release `v<versionName>` is
published when that version has none yet: raise `versionName` and `versionCode` in
`app/build.gradle.kts` to publish the next one.

Once per repository, with `gh` logged in: `scripts/set-release-secrets.sh`. It creates the signing key
in `~/.config/ares-sms/` (back it up) and uploads it as Actions secrets.

## Install

Download `ares-sms-<version>.apk` from the releases and open it on the phone. A phone with a debug
build must uninstall it first (other signature): set the previous SMS app as default, uninstall, and
link again. The SMS stay on the phone.

A debug build, with USB debugging enabled on the phone:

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

## License

[MIT](LICENSE). Third party notices: [THIRD_PARTY.md](THIRD_PARTY.md).
