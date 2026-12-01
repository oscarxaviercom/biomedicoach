# Biomedical Coach (Biomedicoach)

[English](#english) | [Español](#español)

---

## English

Native Android application (**Kotlin + Jetpack Compose + Room + Health Connect**) designed for personal wellness tracking, lab marker analysis with time-based validity weighting, body composition, active symptom tracking, medical history, and BYOK (*Bring Your Own Key*) AI coaching.

### Key Features

- **Multi-provider AI Engine (BYOK):** Supports **Gemini**, **Anthropic (Claude)**, **OpenAI**, and **OpenRouter / Compatible** with SSE streaming, live model fetching, vision support for meal analysis, and local **Android Keystore (AES-256-GCM)** encryption for API keys.
- **Health Connect Integration:** Foreground 14-day sync (steps, sleep & stages, resting & average heart rate, HRV RMSSD, distance, VO2 Max, SpO2, respiratory rate, weight, and body fat) while accumulating local daily history for trend charts.
- **Lab Markers with Time Weighting:** Automatic validity status (`valid` / `moderate` / `expired`), delta vs. previous records of the same unit, and quick import from **images or PDFs** using on-device ML Kit OCR with mandatory manual review.
- **Continuous Tracking & Chat Capture:** Track active/improving/worsening/resolved symptoms (`SymptomLog`), medical history episodes (`MedicalHistoryEntry`), milestones, daily effort tags, and meal photos (kcal & macros estimation), with one-tap *"Save to history"* cards directly from chat.
- **Backups & Self-Update:** Modular `.json` backup/restore via **Android SAF** or **WebDAV** (excluding API keys), medical consultation report export, selectable color themes, ES/EN localization, and in-app update checker from GitHub Releases (`oscarxaviercom/biomedicoach`).

### Build

1. Open the project in Android Studio (JDK 17, `minSdk = 26`, `targetSdk = 36`).
2. `local.properties` is generated automatically with your Android SDK path.
3. Run unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

### Privacy & Disclaimer

- **Personal Support Tool (Not a Medical Device):** Biomedical Coach is a personal organization and wellness support tool. It is **not** a medical device, does **not** provide medical diagnoses, prescriptions, or clinical treatment, and does not replace professional healthcare advice.
- **Local Data & BYOK:** All health data stays locally on your device (Room SQLite, `allowBackup="false"`). Each user manages their own API keys and data; context is only sent to the AI provider you configure, with granular privacy toggles in **Settings**.

---

## Español

Aplicación nativa Android (**Kotlin + Jetpack Compose + Room + Health Connect**) diseñada para el seguimiento personal de bienestar, analíticas con ponderación temporal, composición corporal, molestias activas, historial médico y coaching asistido por IA (BYOK — *Bring Your Own Key*).

### Características principales

- **Motor IA multi-proveedor (BYOK):** Soporte para **Gemini**, **Anthropic (Claude)**, **OpenAI** y **OpenRouter / Compatibles** con streaming SSE, listado dinámico de modelos, visión para análisis de comidas y API Keys cifradas localmente con **Android Keystore (AES-256-GCM)**.
- **Health Connect:** Sincronización en primer plano (14 días) de pasos, sueño y fases (profundo/REM), FC media y en reposo, HRV (RMSSD), distancia, VO2 Max, SpO2, frecuencia respiratoria, peso y % graso, guardando histórico diario local para gráficas con ejes.
- **Analíticas con vigencia:** Cálculo automático de antigüedad (`vigente` / `moderada` / `caducada`) y variación frente al registro previo de la misma unidad, más lectura rápida desde **imágenes o PDFs** mediante OCR local (ML Kit) con revisión manual obligatoria.
- **Seguimiento continuo y captura en chat:** Registro de molestias (`Activa` / `Mejorando` / `Empeorando` / `Resuelta`), antecedentes/episodios, hitos, esfuerzo diario y fotos de comidas (estimación de kcal y macros), con tarjetas rápidas *"Guardar en historial"* desde el chat.
- **Copias de seguridad y actualizaciones:** Exportación/restauración `.json` vía **Android SAF** o **servidor propio WebDAV** (sin incluir API Keys), informe para consulta médica, selector de tema por círculos de color, localización ES/EN y actualizador desde GitHub Releases (`oscarxaviercom/biomedicoach`).

### Compilación

1. Abre el proyecto en Android Studio (JDK 17, `minSdk = 26`, `targetSdk = 36`).
2. `local.properties` se genera automáticamente con la ruta de tu Android SDK.
3. Ejecuta los tests unitarios y genera el APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

### Privacidad y Aviso legal

- **Herramienta de apoyo personal (no es un producto sanitario):** Coach Biomédico es una herramienta de apoyo y organización personal para el bienestar. **No** es un producto sanitario, **no** realiza diagnósticos médicos ni sustituye la valoración de un profesional de la salud.
- **Datos locales y BYOK:** Todos tus datos de salud permanecen en el dispositivo (Room SQLite, `allowBackup="false"`). Cada usuario gestiona sus propias claves (API Keys) y sus datos; solo se envía contexto al proveedor de IA que tú configures, con controles de privacidad por bloque en **Ajustes**.
