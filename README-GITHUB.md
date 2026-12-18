# Compilar TXT Reader con GitHub Actions

1. Crea un repositorio nuevo en GitHub (por ejemplo, TXTReader). Puedes dejarlo Public o Private.
2. Sube el CONTENIDO de esta carpeta al nivel principal del repositorio: `app/`, `build.gradle`, `settings.gradle`, `gradle.properties` y `.github/`.
3. Abre la pestaña **Actions** del repositorio.
4. Selecciona **Build TXT Reader APK** y pulsa **Run workflow**. También se ejecuta automáticamente al subir cambios a `main`.
5. Cuando termine con una marca verde, abre la ejecución y baja hasta **Artifacts**.
6. Descarga `TXTReader-APK`. Dentro encontrarás `app-debug.apk`.

No necesitas instalar Android Studio ni programas en tu computadora. La primera compilación puede tardar unos minutos.
