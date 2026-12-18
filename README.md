# Lector TXT (Android)

Aplicación Android nativa, local y sin dependencias de terceros. Permite abrir archivos TXT mediante el selector de documentos de Android, buscar texto dentro del documento, conservar una lista de archivos recientes (con opción para borrar el historial) y alternar entre tema claro y oscuro.

## Requisitos para compilar
- Android Studio reciente.
- JDK 17.
- Android SDK Platform 35.

## Compilar el APK
1. Descomprime esta carpeta.
2. Abre la carpeta `TXTReader` desde Android Studio.
3. Espera a que Gradle sincronice el proyecto.
4. Ve a **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Android Studio generará el APK en `app/build/outputs/apk/debug/`.

## Instalar desde USB
Copia `app-debug.apk` a la memoria USB, conecta la memoria al teléfono mediante OTG, abre el APK desde el administrador de archivos y autoriza la instalación si Android lo solicita.

La aplicación no declara permisos de Internet ni acceso general al almacenamiento. Solo puede leer los documentos que el usuario selecciona mediante el explorador de Android.
