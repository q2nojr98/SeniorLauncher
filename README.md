# SeniorLauncher: Simple Phone & Launcher

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.0-blue.svg)](https://kotlinlang.org/)
[![Android](https://img.shields.io/badge/Android-API%2026%2B-green.svg)](https://developer.android.com/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

SeniorLauncher is a simplified, high-visibility Android launcher and dialer designed specifically for seniors or individuals who prefer a straightforward mobile experience. It prioritizes ease of use, large targets, and accidental-action prevention.

## 📱 Key Features

- **Large Favorite Contacts Grid**: A 2x3 grid of favorite contacts for one-tap calling.
- **High-Visibility Dialer**: A large dial pad with bold digits. Optimized for regional 8-digit dialing (automatically adds +65 prefix).
- **Simple Call UI**: A simplified call interface with clear "ACCEPT", "HANG UP", and "SPEAKER" controls.
- **Hidden Caretaker Settings**: Access to settings is protected by a **10-second hold timer** on any contact slot, preventing accidental changes by the user.
- **Integrated Call History**: Easy-to-read call logs with color-coded status (Incoming, Missed, etc.) tucked away in the settings to avoid clutter. This ensures out of the way yet easy access to call history when the app is set as the default dialer.
- **Seamless Contact Integration**: Uses pictures, names, and ringtones directly from the system contacts app.

## 📸 Screenshots

|                  Home Screen                  |                      Dialer                      |                     Outgoing Call                      |
|:---------------------------------------------:|:------------------------------------------------:|:------------------------------------------------------:|
| <img src="screenshots/home.png" height="400"> | <img src="screenshots/dialpad.png" height="400"> | <img src="screenshots/outgoing_call.png" height="400"> |

|                     Incoming Call                      |                     Call                      |                     Settings                      |
|:------------------------------------------------------:|:---------------------------------------------:|:-------------------------------------------------:|
| <img src="screenshots/incoming_call.png" height="400"> | <img src="screenshots/call.png" height="400"> | <img src="screenshots/settings.png" height="400"> |

|                     Call Log                      |
|:-------------------------------------------------:|
| <img src="screenshots/call_log.png" height="400"> |

## 📥 Download

You can download the latest installable APK from the [Releases](https://github.com/q2nojr98/SeniorLauncher/releases) page.

## 🛠 Setup and Requirements

To function as an in-call UI replacement, SeniorLauncher must be configured as follows:

1. **Default Dialer**: Must be set as the **Default Dialer** app in Android settings.
2. **Permissions**: Requires the following permissions:
   - `READ_CONTACTS`: To display favorite contacts.
   - `CALL_PHONE`: To initiate calls.
   - `READ_CALL_LOG` / `WRITE_CALL_LOG`: To manage call history.
   - `ANSWER_PHONE_CALLS` / `READ_PHONE_STATE`: To manage active calls.

## 🚀 How to Use

- **Calling**: Tap any contact in the main grid or use the dial pad.
- **Settings**: Press and hold any contact slot for **10 full seconds**. A progress bar will indicate the hold.
- **Configuration**: In Settings, you can pick contacts for the 6 available slots or view the call history.

## 🏗 Build Instructions

1. Clone the repository.
2. Open the project in **Android Studio**.
3. Sync Gradle and build the `:app` module.
4. Deploy to a device running Android 8.0 (API 26) or higher.

**Verified Devices**:
- Huawei Mate 10
- Samsung Galaxy A30s

## 💡 Recommended Companion Apps

For a complete "Kiosk" experience for seniors, we recommend using:
- **Call Filtering**: [Silence](https://github.com/x13a/Silence) for setting up advanced call rules.
- **Kiosk Mode**: [FreeKiosk](https://github.com/rushb-fr/freekiosk) to lock the device to this launcher.

---
*Created with simplicity and accessibility in mind.*
