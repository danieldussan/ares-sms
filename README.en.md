# Ares Complementos

Formerly **Ares SMS**. It updates the installed app in place and keeps its link.

Receive SMS on your Android phone and send verification codes to
[Ares Connect](https://github.com/danieldussan/ares-connect-releases), without copying them by hand.

English · [Español](README.md)

[**Download the APK**](https://github.com/danieldussan/ares-sms/releases/latest) · Android 11 or newer

## What it does

- Takes the place of the phone's SMS app: stores every message, notifies you and lists them with
  their SIM and time.
- Detects codes and copies them with one tap.
- Linked with Ares Connect, sends it the supported verification codes only.
- Tells which SIM each message arrived to.
- If Ares Connect sets it up, turns wireless debugging back on after a restart or a Wi-Fi change.

It does not send SMS or open MMS. The interface is in Spanish.

## Compatibility

It runs on phones with Android 11 or newer and a SIM; it is not tied to any brand. It has been
tested on **Redmi Note 8** and **Redmi Note 9S**. Some makers limit background apps: see
[phone settings](#phone-settings).

Automatic detection of the SIM number works with **Tigo Colombia** only. With any other operator
you type it by hand.

## Install

1. Download `ares-sms-<version>.apk` from the
   [releases](https://github.com/danieldussan/ares-sms/releases/latest). The `.sha256` file lets you
   check the download.
2. Open it on the phone and allow the installation.
3. Open Ares Complementos, tap **Usar como app predeterminada** (use as default app) and grant the
   permissions.
4. Save the number of each SIM, with `+` and the country code. Each SIM has its own.

If Android refuses the role or a permission because the app was installed from a file, open the
app's settings, tap the three dot menu, choose **Allow restricted settings** and try again.

## Link with Ares Connect

Only needed to send the codes; it requires an active [Ares](https://aresbot.app) subscription.

1. In Ares Connect, ask for a link code (valid 10 minutes, one use).
2. In the app, type or paste it, keep or change the phone name and tap **Vincular** (link).
3. If the app offers to lift the battery restriction, accept: a code older than 5 minutes is
   dropped.

## Wi-Fi for Ares Connect

Android turns wireless debugging off on restart and when Wi-Fi is lost or changes. The app can turn
it back on once the phone is on an unmetered Wi-Fi network, with no process kept open. It needs the
`WRITE_SECURE_SETTINGS` permission, which only a computer can grant over `adb`: Ares Connect does
that, there is no switch in the app. Without the permission it does nothing.

If Android turns it off again, it retries up to five times after a restart; after a Wi-Fi change it
tries once per connection. If the phone passed through a Wi-Fi where debugging is not allowed, it
turns on within a couple of minutes of reaching another one; while it is off, the app looks at the
Wi-Fi every minute or two.

If you turn wireless debugging off by hand in Android's settings, the app may turn it back on, at most
once per Wi-Fi connection. To stop that, use the switch in Ares Connect.

## Privacy

SMS stay on the phone. Once linked, for each supported verification code this leaves it:

- the number of the SIM it arrived to,
- the 6 digits,
- how long ago it arrived.

Ares also gets the saved SIM numbers, the phone name and whether forwarding is on. No other SMS and
no message text is sent. The app's sending switch stops the
codes; **Desvincular** (unlink) removes the phone from Ares.

An SMS is supported when it names the service being verified and has exactly one 6 digit code.

## Phone settings

On any brand, keep notifications on and set Ares Complementos battery use to **unrestricted**.
[dontkillmyapp.com](https://dontkillmyapp.com) explains how for each maker.

**Xiaomi, Redmi and POCO (MIUI):** in *Settings > Apps > Manage apps > Ares Complementos*:

- **Autostart:** on, so messages are still received and wireless debugging comes back.
- **Battery saver:** *No restrictions*.
- **Other permissions:** allow **Service SMS** (without it codes can be hidden) and, if you want the
  notice on the lock screen, **Show on lock screen**.

Menu names change a little between versions.

## Go back to your previous SMS app

In *Settings > Apps > Default apps > SMS app* pick the old one (the **Abrir apps predeterminadas**
button goes there). Do this **before** uninstalling. Messages received meanwhile stay on the phone
and show up in the other app.

## Development

Needs JDK 21 and the Android SDK.

```bash
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To install over `adb`, turn on **USB debugging**. On MIUI also turn on **Install via USB** (it may
ask for a Mi account) and, to drive the screen over `adb`, **USB debugging (Security settings)**.

A debug build can talk to a local server: add `-PapiBase=http://localhost:8787` and run
`adb reverse tcp:8787 tcp:8787`. A release build only talks to `https://connect.aresbot.app`.

Release and debug builds have different signatures: to switch, restore the previous SMS app,
uninstall, install and link again.

### Publishing a release

Every push to `main` runs the tests and builds a signed APK. Release `v<versionName>` is published
if it does not exist yet: raise `versionName` and `versionCode` in `app/build.gradle.kts`.

Once per repository, with `gh` logged in: `scripts/set-release-secrets.sh`. It creates the signing
key in `~/.config/ares-sms/` (back it up) and uploads it as Actions secrets.

## License

[MIT](LICENSE). Third party notices: [THIRD_PARTY.md](THIRD_PARTY.md).
