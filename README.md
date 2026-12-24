# Task Manager for Android

A dark-themed, offline task manager that turns your tasks into a clean PDF table.

![Add Task, My Tasks and PDF screens](docs/screenshots.png)

## Features

- Add one task or many at once, each with its own date and time
- Period (Morning, Afternoon, Evening, Night) set from the time, and editable
- Task table sorted by date and time, with edit and delete
- PDF export of all tasks or only the ticked ones, with the task count and page numbers
- Open or share the PDF after saving it
- Arabic and English task names
- No account, no internet permission; tasks are stored on the device

## Periods

| Period    | Time          |
|-----------|---------------|
| Morning   | 05:00 – 11:59 |
| Afternoon | 12:00 – 16:59 |
| Evening   | 17:00 – 20:59 |
| Night     | 21:00 – 04:59 |

## Requirements

Android 6.0 (API 23) or later.

## Build

On Ubuntu 24.04:

```bash
sudo apt-get install openjdk-21-jdk-headless aapt apksigner dalvik-exchange zipalign zip android-sdk-platform-23
./build.sh
```

The APK is written to `build/TaskManager.apk`.

To sign with your own key, set `KEYSTORE`, `KEYSTORE_PASS` and `KEY_ALIAS`.
Android only installs an update over an existing app if both are signed with the same key.

## Test

```bash
pip install playwright && playwright install chromium
python3 tests/ui_test.py
```

The test covers the interface in a browser. Native features (date and time pickers, PDF export, sharing) need a device.

[![Download APK](https://img.shields.io/badge/Download-APK-2ea44f?style=for-the-badge&logo=android&logoColor=white)](../../releases/latest/download/TaskManager.apk)
## Project structure

```
app/
  AndroidManifest.xml
  assets/index.html                 Interface (HTML, CSS, JavaScript)
  src/com/mada/tasks/MainActivity.java   Pickers, storage, PDF export, sharing
  res/                              Icon and theme
docs/                               Screenshots
tests/                              Interface test
tools/make_icon.py                  Regenerates the icon (needs Pillow)
build.sh                            Builds and signs the APK
```
## Prepared by Saleh Khalid Al-Zahrani
I hope you enjoy using this program.
