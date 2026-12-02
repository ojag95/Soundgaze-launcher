# Soundgaze Launcher

[Español](#español) · [English](#english)

---

## Español

**Soundgaze Launcher** es un *Launcher* (pantalla de inicio) minimalista para Android diseñado para convertir teléfonos o reproductores Android en un **reproductor de música dedicado** estilo Walkman / DAP.

> **Importante:** Soundgaze Launcher **no es un reproductor de audio**. Se conecta a las sesiones multimedia del sistema (`MediaSession`) para mostrar y controlar lo que suena en tus reproductores favoritos (Poweramp, Spotify, YouTube Music, UAPP, etc.) y lanzar tus apps o acciones con gestos rápidos.

---

## Características principales

- **Pantalla de reproducción principal**
  - Tres estilos visuales configurables: **Clásico** (portada en recuadro con fondo desenfocado), **Portada completa** y **Degradado de color** (extrae el color dominante de la carátula con intensidad ajustable).
  - Color de acento dinámico extraído de la portada (`Palette`).
  - Barra de progreso estándar o con **onda sinusoidal animada** (estilo Material You).
  - Controles de reproducción y hasta 5 **acciones personalizadas** del reproductor (aleatorio, repetir, me gusta, etc.) con *tooltips*.
  - Personalización de **alineación** (centrado / izquierda) y **tipografía** (Sistema, Serif, Monospace).
  - **Modo bloqueo** (candado en la barra superior) para evitar toques accidentales.
  - Soporte para orientación vertical y horizontal.

- **Gestos configurables**
  - Deslizar a la **derecha**, **izquierda**, **arriba** y **abajo** para abrir cualquier app instalada (ecualizadores, *scrobblers*, reproductores) o ejecutar acciones del sistema: abrir el cajón de apps, bajar la cortina de notificaciones, abrir ajustes del launcher o ajustes del sistema.
  - Gestos opcionales sobre la portada: tocar para pausar/abrir app, deslizar vertical para volumen y horizontal para cambiar de pista.
  - Guía de gestos opcional en la pantalla principal.

- **Cajón de aplicaciones**
  - Búsqueda rápida (pulsar *Ir* en el teclado abre el primer resultado).
  - **Mini reproductor** configurable (arriba, abajo o desactivado; normal o ancho completo).
  - Menú contextual al mantener pulsado un icono: **Fijar arriba**, **Información de la app**, **Ocultar** y **Desinstalar**.
  - Gestor de aplicaciones ocultas en Ajustes.

- **Modo dedicado / OLED**
  - **Pantalla completa** (modo inmersivo) con indicador de salida de audio (Bluetooth, USB, audífonos, HDMI, altavoz) y batería.
  - **Mantener pantalla encendida** mientras hay reproducción activa.
  - **Protector OLED (AOD ligero)** tras 20 s de inactividad, con elementos configurables (reloj, canción, portada, batería), ocultado automático de barras del sistema y desplazamiento anti-quemado cada minuto.
  - Asistente de bienvenida (Onboarding) en el primer inicio y soporte en **español** e **inglés**.

---

## Requisitos y permisos

- **Android 8.0 (API 26)** o superior (compilado con `targetSdk 36`).
- **Acceso a notificaciones (`NotificationListenerService`):** necesario para leer la sesión multimedia activa y enviar comandos de reproducción.
  - *Nota para Android 13+ en instalaciones manuales (APK):* si el sistema bloquea el interruptor como "ajuste restringido", habilítalo en **Ajustes → Apps → Soundgaze Launcher → menú ⋮ → Permitir ajustes restringidos**.

---

## Compilación

1. Clona el repositorio y ábrelo en **Android Studio**.
2. Ejecuta **Sync Project with Gradle Files**.
3. Compila con **Build → Make Project** o desde terminal con el JDK 17 configurado.

---

## Autor y Licencia

Desarrollado por **Oscar Josue Avila Gutiérrez** ([@ojag95](https://github.com/ojag95)).

Este proyecto se distribuye bajo la licencia **GNU General Public License v3.0 (GPL-3.0)**. Consulta el archivo [LICENSE](LICENSE) para más detalles.

---

## English

**Soundgaze Launcher** is a minimalist Android home screen (*Launcher*) designed to turn Android phones or DAPs into a **dedicated music player** (Walkman style).

> **Important:** Soundgaze Launcher **is not an audio player**. It connects to system media sessions (`MediaSession`) to display and control playback from your favorite players (Poweramp, Spotify, YouTube Music, UAPP, etc.) and launch your apps or actions with quick gestures.

---

### Main Features

- **Main Player Screen**
  - Three configurable visual styles: **Classic** (framed album art with blurred background), **Full-screen art**, and **Color gradient** (extracts the dominant cover color with adjustable intensity).
  - Dynamic accent color extracted from album art (`Palette`).
  - Standard progress bar or **animated wavy progress bar** (Material You style).
  - Playback controls and up to 5 **custom player actions** (shuffle, repeat, like, etc.) with tooltips.
  - Customizable **track alignment** (centered / left) and **typography** (System, Serif, Monospace).
  - **Lock mode** (lock button in the top bar) to prevent accidental touches.
  - Portrait and landscape orientation support.

- **Configurable Gestures**
  - Swipe **right**, **left**, **up**, and **down** to open any installed app (equalizers, scrobblers, players) or trigger system actions: open the app drawer, expand the notification shade, open launcher settings, or open system settings.
  - Optional artwork gestures: tap to play/pause or open the player app, vertical swipe for volume, and horizontal swipe to skip tracks.
  - Optional gesture hints row on the main screen.

- **App Drawer**
  - Fast search (pressing *Go* on the keyboard launches the first match).
  - Configurable **mini player** (top, bottom, or off; standard or full width).
  - Long-press context menu on app icons: **Pin to top**, **App info**, **Hide**, and **Uninstall**.
  - Hidden apps manager in Settings.

- **Dedicated / OLED Mode**
  - **Full screen** (immersive mode) with audio output indicator (Bluetooth, USB, wired headphones, HDMI, speaker) and battery status.
  - **Keep screen on** while music is playing.
  - **OLED screen saver (light AOD)** after 20 s of inactivity, with configurable elements (clock, song, album art, battery), automatic system bar hiding, and periodic burn-in shift.
  - Initial setup onboarding wizard and **English** / **Spanish** localization.

---

### Requirements & Permissions

- **Android 8.0 (API 26)** or higher (`targetSdk 36`).
- **Notification access (`NotificationListenerService`):** required to read active media sessions and send playback commands.
  - *Note for Android 13+ sideloaded APKs:* if the system blocks the toggle as a "restricted setting", enable it under **Settings → Apps → Soundgaze Launcher → ⋮ menu → Allow restricted settings**.

---

### Building

1. Clone the repository and open it in **Android Studio**.
2. Run **Sync Project with Gradle Files**.
3. Build with **Build → Make Project** or from the terminal using JDK 17.

---

### Author & License

Developed by **Oscar Josue Avila Gutiérrez** ([@ojag95](https://github.com/ojag95)).

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for details.
