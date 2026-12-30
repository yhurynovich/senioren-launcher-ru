# 📱 Senioren Launcher 🛡️

**🌐** [English](README.md) · [Русский](README_RU.md) · [Nederlands](README_NL.md) · [Deutsch](README_DE.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · **Español** · [Türkçe](README_TR.md) · [العربية](README_AR.md)

[![Open Source Love](https://badges.frapsoft.com/os/v1/open-source.svg?v=103)](https://github.com/cma58/senioren-launcher)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL%20v3-blue.svg)](LICENSE)
[![Privacy](https://img.shields.io/badge/Privacy-100%25-brightgreen.svg)](PRIVACY_EN.md)
[![Android 8+](https://img.shields.io/badge/Android-8%2B-green.svg)](https://developer.android.com)

**El launcher de Android honesto y de código abierto para nuestros mayores. Hecho para que la tecnología vuelva a ser accesible, segura y humana.**

100 % gratuito y de código abierto: sin rastreadores, sin anuncios, sin una nube nuestra.

---

## 🔗 Dos apps que trabajan juntas
1. **Senioren Launcher** (esta app) se instala en el **teléfono de la persona mayor**. Sustituye la pantalla de inicio por una sencilla y segura, y ejecuta los comandos que envía la familia.
2. **[Senioren Launcher Nanny](https://github.com/yhurynovich/senioren-launcher-nanny)** se instala en el **teléfono de quien cuida**. Envía esos comandos y muestra las respuestas: batería, ubicación, calendario y más.

En el asistente de configuración del launcher, los dos botones (*SOY EL CUIDADOR* / *SOY EL USUARIO*) configuran el mismo launcher en ese teléfono; solo cambian los pasos.

---

## 📥 Instalación
- Descargue el APK de la [última versión](https://github.com/yhurynovich/senioren-launcher-ru/releases/latest) y ábralo en el teléfono.
- Después, el launcher se actualiza solo desde GitHub. En los teléfonos Xiaomi, Android muestra una pantalla «Actualizar» que hay que tocar una vez en cada actualización.
- El asistente de configuración pregunta primero el idioma, luego pide el consentimiento de privacidad y después guía por los permisos, los contactos SOS y el PIN de los ajustes.

---

## 🌟 ¿Por qué Senioren Launcher?
La mayoría de los teléfonos están pensados para quien ha crecido con ellos. Este launcher sigue reglas estrictas para las personas mayores:
- **Nada que aprender:** sin gestos de deslizar ni menús ocultos; todo está a la vista.
- **Fácil de ver:** botones muy grandes, temas de alto contraste y texto de hasta tamaño 36.
- **Sonido y tacto:** alarmas y pronóstico del tiempo en voz alta, vibración en cada toque.
- **Tranquilidad:** sin anuncios, sin notificaciones ni ventanas innecesarias.

---

## ✨ Funciones principales

### 🏠 Pantalla de inicio
- **Cuadrículas de 1×1, 2×3 o 3×4 botones.** El número de filas depende de la altura libre de la pantalla y del tamaño del texto, así los botones nunca se cortan; los que no caben pasan a otras páginas que se deslizan.
- **Mover los botones sin arrastrarlos:** mantenga pulsado un botón y use los botones grandes **«◀ Antes»** y **«Después ▶»**. Cada paso se puede deshacer.
- **Contadores** de llamadas perdidas y mensajes sin leer; **luz nocturna** en la pantalla de la alarma.
- **Ajustes protegidos con un PIN** que elige quien cuida en el asistente de configuración. Se guarda solo como hash y se bloquea un rato tras 5 intentos incorrectos.
- **Ordenar:** tras 10 minutos con la pantalla apagada, el launcher vuelve al inicio y cierra las apps que ya no se usan.

### 💬 Telegram integrado
- Los chats de Telegram (privados y de grupo, con fotos si se quiere) aparecen junto a los SMS; la persona mayor no necesita la app Telegram.
- **Llamadas y videollamadas** dentro del launcher, con una pantalla de llamada grande, también sobre la pantalla de bloqueo.
- **Respuesta automática** para los contactos con estrella, por el altavoz; las videollamadas contestadas así empiezan con la cámara apagada.

### 🆘 Emergencias y seguridad
- **Botón SOS:** tras una cuenta atrás, todos los contactos SOS reciben un SMS con la ubicación GPS (por Telegram si no hay SIM o el SMS falla). Después se llama a los contactos por turnos hasta que alguien contesta. Para ello se desactivan el modo silencioso y No molestar.
- **La ayuda tiene que llegar:** si no se pudo enviar nada, una pantalla roja lo dice claramente y ofrece un botón grande para el número de emergencia (112 en Europa, 911 en Norteamérica y casi toda Latinoamérica, 123 en Colombia, 133 en Chile).
- **La detección de caídas** inicia la misma cadena SOS.
- **Alarma para quien cuida:** si su teléfono también tiene este launcher, suena una alarma fuerte a pantalla completa cuando llega un mensaje SOS de un número conocido.

### 💊 Salud y actividad
- **Recordatorios de medicamentos con foto** de la pastilla; los contactos SOS reciben un SMS si una toma no se confirma en 5 minutos; se cuentan las pastillas que quedan.
- **Contador de pasos** en la pantalla de inicio, sin reloj inteligente.

### 🌤️ El tiempo, con consejos
- Un semáforo (verde/naranja/rojo) dice si es seguro salir, con consejos sobre la ropa, las plantas y el sol, para la mañana, la tarde, la noche y la madrugada.

---

## 🎮 Ayuda a distancia de la familia (SMS y Telegram)
Los contactos SOS pueden ayudar a distancia, incluso sin Internet, con comandos cortos que empiezan por `#` (lista completa: [COMMANDS_ES.md](COMMANDS_ES.md)):
- **Preguntar:** `#WAAR` (ubicación), `#STATUS` (batería, volumen), `#AGENDA_VANDAAG`, `#ZOEK` (el teléfono suena fuerte para encontrarlo) y más. Funcionan sin PIN.
- **Cambiar:** volumen, Wi-Fi, tamaño del texto, alarmas, medicamentos, un mensaje a pantalla completa, `#UPGRADE` (instalar la última versión) y más. Necesitan delante el PIN del ayudante: `#1234 #VEILIG ON`.
- Los comandos funcionan por **SMS** y como **mensaje de Telegram** de un contacto SOS. Solo se obedece a los contactos SOS, comparando el número de teléfono completo.
- **También hay nombres en español:** `#DÓNDE` por `#WAAR`, `#BUSCAR` por `#ZOEK`, `#1234 #SEGURO ON` por `#1234 #VEILIG ON`, etc. (tabla en [COMMANDS_ES.md](COMMANDS_ES.md)). Asimismo en inglés y francés.
- Las respuestas llegan en el **idioma del teléfono de la persona mayor**.
- La persona mayor siempre recibe un aviso cuando algo se cambia a distancia, y de quién lo ha cambiado.

---

## 🌍 Idiomas
- **Ruso (predeterminado), neerlandés, inglés, francés, alemán, turco, árabe, italiano y español**; el idioma se elige en la primera pantalla del asistente de configuración (se puede cambiar después en *Ajustes*). El árabe se muestra de derecha a izquierda.
- El español, el francés, el alemán, el turco y el árabe son traducciones asistidas por máquina; las correcciones de hablantes nativos son bienvenidas, consulte [CONTRIBUTING_EN.md](CONTRIBUTING_EN.md).
- La traducción al italiano es de [studioimmaginario-ship-it](https://github.com/studioimmaginario-ship-it).
- La búsqueda del tiempo y los textos hablados siguen el idioma elegido.

---

## 🛡️ Privacidad y permisos
El launcher no tiene servidor propio y no nos envía ningún dato. Los mensajes van directamente por SMS o a través de Telegram; las actualizaciones vienen de GitHub; el tiempo viene de Open-Meteo. Detalles: [PRIVACY_EN.md](PRIVACY_EN.md).
- **SMS y teléfono:** comandos a distancia, mensajes SOS y llamadas.
- **Ubicación:** para el SOS y `#WAAR`.
- **Cámara:** fotos de los medicamentos; videollamadas de Telegram.
- **Micrófono:** llamadas.
- **Actividad física:** contador de pasos.
- **Modificar ajustes del sistema** (opcional): quien ayuda cambia el brillo y el tiempo de pantalla.

---

## 🛠️ Detalles técnicos
- Interfaz con **Jetpack Compose**, base de datos **Room**, **WorkManager** y servicios en primer plano para funcionar las 24 horas, MVVM.
- **Telegram:** TDLib (mensajes, señalización de llamadas) y NTgCalls (audio y vídeo WebRTC); consulte [TELEGRAM.md](TELEGRAM.md).
- **Textos:** `res/values*/` (el neerlandés es el idioma predeterminado de los recursos) en 9 idiomas; el código usa `i18n(R.string.key, args)`, que también funciona en servicios y receptores.
- **Requisitos:** `minSdk 26`, `compileSdk 37`, JDK 17; el wrapper de Gradle está incluido.

### 🔧 Compilar desde el código fuente
```bash
# Se necesita JDK 17 (configure JAVA_HOME)
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```
Telegram necesita su propio archivo `telegram.properties` (consulte [TELEGRAM.md](TELEGRAM.md)); sin él, la app se compila igual y el botón de Telegram queda oculto. Algunos teléfonos (por ejemplo, Xiaomi sin tarjeta SIM) bloquean `adb install`: copie el APK al teléfono y ábralo con la app Archivos.

---

## 📸 Capturas de pantalla
<p align="center">
  <img src="screenshots/screenshot_homescreenshot_home.jpeg" width="250" title="Pantalla de inicio">
  <img src="screenshots/screenshot_sos.jpeg" width="250" title="SOS">
  <img src="screenshots/screenshot_medication.jpeg" width="250" title="Recordatorio de medicamentos">
</p>
<p align="center">
  <img src="screenshots/screenshot_weather.jpeg" width="250" title="El tiempo, con consejos">
  <img src="screenshots/screenshot_phone.jpeg" width="250" title="Teléfono">
  <img src="screenshots/screenshot_remote_support..jpeg" width="250" title="Ayuda a distancia">
</p>

---

## 📚 Más documentación
En español están la guía para cuidadores y la lista de comandos; las demás guías existen en inglés, ruso y neerlandés.

| Documento | Español | English |
|:---|:---|:---|
| Guía para cuidadores | [DOCS_ADMIN_ES.md](DOCS_ADMIN_ES.md) | [DOCS_ADMIN.md](DOCS_ADMIN.md) |
| Comandos a distancia | [COMMANDS_ES.md](COMMANDS_ES.md) | [COMMANDS.md](COMMANDS.md) |
| Política de privacidad | | [PRIVACY_EN.md](PRIVACY_EN.md) |
| Contribuir | | [CONTRIBUTING_EN.md](CONTRIBUTING_EN.md) |
| Código de conducta | | [CODE_OF_CONDUCT_EN.md](CODE_OF_CONDUCT_EN.md) |

## 🙏 Agradecimientos
Senioren Launcher fue creado por **Amine ([cma58](https://github.com/cma58))**; la app original es [cma58/senioren-launcher](https://github.com/cma58/senioren-launcher). La pantalla de inicio, el SOS y la detección de caídas, los recordatorios de medicamentos, los consejos del tiempo y los primeros comandos a distancia por SMS vienen de ese trabajo. Este fork, mantenido por [Yury](https://github.com/yhurynovich), añade los demás idiomas, los mensajes y llamadas de Telegram, los comandos a distancia protegidos con PIN y las actualizaciones automáticas. ¡Gracias, Amine!

## ❤️ Apoyo
Senioren Launcher es y seguirá siendo gratuito y de código abierto. La inclusión digital de las personas mayores es un derecho, no un lujo.

[![Donar con PayPal](https://img.shields.io/badge/Donar-PayPal-blue.svg?style=for-the-badge&logo=paypal)](https://www.paypal.com/ncp/payment/U42MC9YY623QA)

---
*Hecho con cariño para unir generaciones y dar tranquilidad.*
