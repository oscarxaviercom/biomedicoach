# Coach Biomédico (Biomedicoach)

Aplicación nativa Android (Kotlin + Jetpack Compose + Room + Health Connect) diseñada para el seguimiento personal de bienestar, analíticas con ponderación temporal, composición corporal, molestias activas, historial médico y coaching asistido por IA (BYOK — *Bring Your Own Key*).

## Características principales

- **Motor IA multi-proveedor (BYOK):** Soporte para **Gemini**, **Anthropic (Claude)**, **OpenAI** y **OpenRouter / Compatibles** con streaming SSE y visión para análisis de comidas.
- **Seguridad local:** API Keys y credenciales WebDAV cifradas con **Android Keystore (AES-256-GCM)** y almacenadas en **Preferences DataStore** (`allowBackup="false"`).
- **Health Connect:** Sincronización en primer plano (14 días) con agregación de pasos, sueño y fases (profundo/REM), FC media y en reposo, HRV (RMSSD), distancia, VO2 Max, SpO2, frecuencia respiratoria, peso y % graso, guardando histórico diario local para gráficas.
- **Analíticas flexibles con vigencia:** Cálculo automático de antigüedad (`vigente` / `moderada` / `caducada`) y variación frente al registro previo de la misma unidad, más lectura rápida desde **imágenes o PDFs** mediante OCR local (ML Kit) con revisión manual obligatoria.
- **Seguimiento continuo:** Registro de molestias activas (`SymptomLog`), antecedentes y episodios (`MedicalHistoryEntry`) con captura rápida desde el chat, hitos, comidas y comparativa frente a la línea base reciente.
- **Copias de seguridad modulares:** Exportación/restauración `.json` vía **Android SAF** o **servidor propio WebDAV** (sin incluir API Keys), más generación de informe para consulta médica.
- **Actualización directa desde GitHub Releases:** Comprobación e instalación de nuevas versiones desde `oscarxaviercom/biomedicoach`.

## Compilación

1. Abre el proyecto en Android Studio (JDK 17, `minSdk = 26`, `targetSdk = 36`).
2. `local.properties` se genera automáticamente con la ruta de tu Android SDK.
3. Ejecuta los tests unitarios y genera el APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Privacidad

- Todos tus datos de salud permanecen en el dispositivo (Room SQLite).
- Solo se envía contexto a la API de IA que tú configures y con tu propia API Key, pudiendo activar/desactivar cada bloque (Health Connect, analíticas, composición corporal) desde **Ajustes**.
