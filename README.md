# Soundgaze Launcher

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
