# Habit Tracker 2027

A daily habit tracker for the whole of 2027, for Android, Windows and the web.

- **Try it in your browser:** https://ashikiqbal112.github.io/habit-tracker-2027/
- **Download the Android and Windows apps:** [latest release](../../releases/latest)

![Computer view](screenshots/computer.png)

<p>
  <img src="screenshots/phone-day.png" alt="Phone: day view" width="260">
  <img src="screenshots/phone-month.png" alt="Phone: month view" width="260">
</p>

## Features

- Choose your own habit names (up to 10)
- Every day of all 12 months
- Daily and monthly scores
- Print a month, or save it as a PDF
- Back up and restore. One backup file works on phone and computer
- No account needed. Ticks are saved on your own device

## How it is made

| Version | Built with |
|---|---|
| Web | HTML, CSS and JavaScript in one file, no framework |
| Android | Java app that shows the phone screens in a WebView |
| Windows | Go program that uses Microsoft Edge WebView2 |

## Install

**Android (7.0 or newer):** download the `.apk` from the release, open it on the phone, and allow installing from that source when asked.

**Windows (10 or 11, 64-bit):** download the `.zip`, extract it and run `Habit Tracker 2027.exe`. The program is not code-signed, so Windows may show a warning: choose **More info**, then **Run anyway**.

## Build from source (on Linux)

- Android: `cd android` then `KEYSTORE_PASS=your-own-password bash build.sh`
- Windows: `cd windows` then `sh build.sh`

## Author

**Md. Ashik Iqbal**, Founder, Anubidya Lab Bangladesh

Built with the help of an AI assistant (Claude).

## Licence

[MIT](LICENSE). Other software used by the Windows program is listed in [THIRD-PARTY-NOTICES.txt](THIRD-PARTY-NOTICES.txt).
