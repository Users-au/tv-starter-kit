# Users.au 电视脚手架

![电视显示设备短码，手机输入同一个短码](https://docs.users.au/images/integrations/tv-device-code.svg)

这是 Android TV 设备码登录示例。电视显示短码和二维码，用户用手机或电脑确认后，在电视上看到已连接的用户资料。

1. 在 Users.au 创建「设备码」应用，复制 Issuer 和公开 Client ID。
2. 安装 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0，用 Android Studio 打开项目，或执行：

   ```sh
   ./gradlew :app:assembleDebug \
     -PusersauIssuer=https://identity.example.com \
     -PusersauClientId=your-public-client-id
   ```

3. 在 Android TV 真机或模拟器启动应用，用遥控器选择「Show sign-in code」。扫描二维码，或打开验证地址并填写短码，随后选择「允许」。

「Disconnect this TV」清除电视上的本次会话。用于确认的浏览器保留自己的登录会话。

[设备码接入指南](https://docs.users.au/zh/integrations/device-code) · [English](README.md)
