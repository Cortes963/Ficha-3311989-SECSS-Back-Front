# Aplicación Android SECSS

## Conectar un teléfono físico al backend local

La app usa `10.0.2.2` por defecto en el emulador Android. En un teléfono físico,
`127.0.0.1` apunta al propio teléfono. Para conectarlo al backend del computador:

1. Conecta el teléfono y el computador a la misma red Wi-Fi.
2. Averigua la dirección IP local del computador y permite el puerto `4000` en el
   firewall si Windows lo solicita.
3. Desde esta carpeta, compila la app indicando esa IP:

   ```powershell
   .\gradlew.bat :app:assembleDebug -PsecssApiHost=192.168.1.10
   ```

   Reemplaza `192.168.1.10` por la IP local real del computador. El backend debe
   estar activo en el puerto `4000`. Para evitar que OneDrive trate los archivos
   compilados como archivos virtuales, los resultados se guardan fuera del
   proyecto, en `GRADLE_USER_HOME\secss-builds\SECSS`. Por defecto, el APK de
   depuración queda en `%USERPROFILE%\.gradle\secss-builds\SECSS\app\outputs\apk\debug\app-debug.apk`.

Como alternativa, al conectar el teléfono por USB con la depuración habilitada,
puedes usar `adb reverse tcp:4000 tcp:4000`; así la dirección local predeterminada
del teléfono se reenvía al puerto del computador.
