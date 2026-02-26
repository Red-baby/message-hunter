# SMS Keyword Alarm (Android)

Kotlin Android app sample that:

- listens for incoming SMS
- checks message body against user-defined keywords
- triggers alarm-style alert (sound + vibration + full-screen alert page) on match

## Run

1. Open `d:\alarm` in Android Studio.
2. Let Gradle sync.
3. Run on a real Android device.
4. Save keywords in app home screen.
5. Grant SMS and notification permissions.
6. Send an SMS containing a saved keyword to verify alert.

## Core Components

- `SmsReceiver`: receives `SMS_RECEIVED` broadcast and parses SMS body.
- `KeywordPrefs`: stores keywords with `SharedPreferences`.
- `AlertService`: foreground service that plays alarm ringtone and vibration.
- `AlertActivity`: lock-screen capable alert UI with stop button.
- `MainActivity`: keyword settings, permission request, local test trigger.

## Notes

- Android 13+ requires notification permission for best alert experience.
- `RECEIVE_SMS` is a sensitive permission and may be restricted by app stores.
- This project is a baseline; extend matching rules or alert policies as needed.
