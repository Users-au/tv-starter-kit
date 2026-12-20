# Users.au TV Starter

![A TV shows the device code and a phone enters it](https://docs.users.au/images/integrations/tv-device-code.svg)

An Android TV demo for OAuth device-code sign-in. The TV shows a short code and a QR code. Confirm on a phone or computer, then return to the TV to see the connected profile.

1. Create a **Device code** application in your Users.au project.
2. Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Open the project in Android Studio or build it from a terminal:

   ```sh
   ./gradlew :app:assembleDebug \
     -PusersauIssuer=https://identity.example.com \
     -PusersauClientId=your-public-client-id
   ```

3. Run the app on an Android TV device or emulator. Select **Show sign-in code** using the remote. Scan the QR code or open the displayed verification URL and enter the code. Select **Allow** to connect the TV.

**Disconnect this TV** clears the local demo session. The browser used for confirmation retains its own session.

[Device-code guide](https://docs.users.au/integrations/device-code) · [简体中文](README.zh-CN.md)
