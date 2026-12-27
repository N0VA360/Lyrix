# LYRIX (Etapa 1)

## Compilar
- Android Studio: abrir la carpeta (JDK 17, SDK 35, Gradle 8.9) y ejecutar `app`.
- Sin PC potente: abrir Actions > APK y descargar el artefacto `lyrix-debug` cuando termine la compilación.

## Arquitectura
Compose -> ViewModel -> Room. Media3 reproduce el audio desde su URI (sin copiarlo).
Etapa 2: Android -> FastAPI (cola de tareas) -> Whisper, con WorkManager y consentimiento previo.

## Riesgos técnicos
- Whisper falla más con canto, coros y autotune; separar la voz (p. ej. Demucs) puede ayudar.
- WhisperX alinea por idioma; hay que medir su precisión en canciones.
- Whisper en servidor pide GPU para tiempos razonables (costo).
- whisper.cpp corre en Android (NDK); velocidad y memoria dependen del teléfono.

## Pruebas manuales
1. Importar un MP3 y crear el proyecto.
2. Reproducir, pausar y mover la barra.
3. Agregar líneas, marcar, oír y quitar.
4. Cerrar la app y comprobar que todo se conserva.
5. Eliminar el proyecto.

## Pendiente
Portada, configuración y biblioteca aparte; reordenar, desfase y exportación (Etapa 4).
