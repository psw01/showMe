# ShowMe

An Android app that catches anything shared or opened with it, shows exactly what arrived (action, type, data, extras, clip data, file name, size and preview), keeps a history, and passes the share on to the app you actually meant.

## Build

There's no Gradle and no IDE. `build.sh` calls the SDK tools directly (aapt2, javac, d8, zipalign, apksigner).

```
export ANDROID_HOME=/path/to/sdk     # needs platforms;android-34 and build-tools;34.0.0
bash build.sh                        # -> build/app.apk, debug-signed (debug.keystore is created on first run)
adb install -r build/app.apk
```

## Layout

- `AndroidManifest.xml`: all the intent filters. The share sheet uses `SEND`/`SEND_MULTIPLE` with `*/*`. "Open with" uses `VIEW`/`EDIT` with `*/*`. Links, `SENDTO` and `PROCESS_TEXT` have their own filters.
- `MainActivity`: renders the incoming intent, logs it, and handles Save, Copy and Send it on.
- `HistoryActivity`: settings (how many shares to keep), the Saved and Recent lists, and the detail view.
- `Store`: history as JSON arrays in SharedPreferences.
- `Ui`: all styling in code, no XML layouts.
- `res/drawable*`: the vector icon.

## Things learned the hard way

- **Keep the Java plain.** No lambdas, method references, anonymous classes or non-static inner classes. d8 from build-tools 34 crashes on classes that javac 21+ compiles from those (`NullPointerException ... String.length()`), and `--release 8` doesn't help.
- **No wildcard for URL schemes.** Android has no way to match every scheme, so each one is listed in the manifest. Add more there.
- **Forwarding.** The app copies the original intent, clears its component, package and selector, keeps only the URI grant flags, and opens it through `Intent.createChooser` with `EXTRA_EXCLUDE_COMPONENTS` so ShowMe doesn't offer itself.
- **File access is temporary.** Read access to a shared `content://` file lasts only while ShowMe has it open. History stores the text report plus `Intent.toUri(URI_INTENT_SCHEME)`, and that URI string drops Parcelable extras such as `EXTRA_STREAM`. So "Send again" from history resends text and links in full but not files.
- **Xiaomi/MIUI installs.** `INSTALL_FAILED_USER_RESTRICTED` means the phone wants on-screen approval, or "Install via USB" needs to be enabled in developer options. Retry after approving.
- **Testing without a share sheet:** `adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "'hi'" -n dev.psw.showme/.MainActivity`, then `adb exec-out screencap -p > shot.png`.
