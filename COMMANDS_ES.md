# 📟 Lista completa de comandos por SMS

**🌐 Idioma:** [English](COMMANDS.md) · [Русский](COMMANDS_RU.md) · [Nederlands](COMMANDS_NL.md) · **Español**

Esta página contiene todos los comandos para gestionar Senior Launcher a distancia. Envíe estos códigos por SMS normal desde su teléfono al teléfono de la persona mayor.

> **Nota:** los comandos solo funcionan si su número está registrado como **contacto SOS** (estrella dorada en los contactos) en el teléfono de la persona mayor.

---

## 🔒 Seguridad: el PIN

- Su número debe coincidir **por completo** con el de un contacto SOS. Si tiene un número extranjero, guárdelo en el teléfono de la persona mayor en formato internacional (`+34 612 …`).
- **Los comandos que cambian algo necesitan el PIN del ayudante como primera palabra**, por ejemplo `#1234 #VEILIG ON` o `#1234 #STIL ON #VOLUME 8`. Es el PIN elegido en el asistente de configuración (o después con `#1234 #PIN 5678`).
- **Los comandos que solo piden información o ayudan a encontrar el teléfono funcionan sin PIN:** `#WAAR`, `#STATUS`, `#STAPPEN`, `#INFO_PLUS`, `#NETWERK`, `#PRIVACY`, `#LAATSTE_OPROEP`, `#AGENDA_VANDAAG`, `#WEKKERS_LIJST`, `#APP_LIJST`, `#HULP`, `#PING`, `#BEL_TERUG`, `#LAMP ON/OFF`, `#KNIPPER`, `#ZOEK`, `#GELUID`. Sus respuestas solo van a su propio número.
- Si nunca se eligió un PIN, los comandos que cambian algo se rechazan hasta que se configure uno en el teléfono.
- Tras 3 PIN incorrectos, los comandos que necesitan el PIN se rechazan durante una hora. De un mismo número se aceptan como máximo 20 mensajes de comandos por hora. SMS y Telegram se cuentan por separado, así que los SMS falsificados no pueden bloquearle en Telegram.
- La persona mayor ve un aviso «Cambiado a distancia» con su nombre y los comandos. En la app Mensajes de la persona mayor, el PIN, y también el PIN nuevo de `#PIN`, se sustituye por `****`.
- **También por Telegram:** envíe los mismos comandos como mensaje de Telegram a la persona mayor (un chat privado, no un grupo). El número de su cuenta de Telegram debe ser el de un contacto SOS; Telegram lo garantiza, así que no se puede falsificar como el remitente de un SMS. Las reglas del PIN son las mismas; la respuesta llega al chat y su mensaje con el comando se borra del lado de la persona mayor (puede contener el PIN). Los comandos que llegan con más de 10 minutos de retraso no se ejecutan. `#BEL_TERUG` por Telegram le devuelve la llamada por Telegram.
- `ON`/`OFF` y `AAN`/`UIT` funcionan igual.
- Las respuestas llegan en el idioma configurado en el teléfono de la persona mayor.
- **Senioren Launcher Nanny** (la app para cuidadores) hace todo esto por usted: escriba el PIN una vez en sus *Ajustes* y la app lo añade a los comandos que lo necesitan.

### Órdenes cifradas (app Nanny)

Un SMS se puede leer por el camino y su remitente se puede falsificar. Por eso la app Nanny puede cifrar las órdenes y las respuestas:

1. En la app Nanny: *Ajustes* → **Cifrar las órdenes** → *Cifrar*. El número de la persona mayor y el PIN deben estar rellenados. Los teléfonos intercambian cuatro mensajes cortos, dos en cada sentido; mantenga la app abierta mientras tanto.
2. Para estar seguro de que no hay nadie en medio, compare el **código**: aparece allí y en el teléfono de la persona mayor, en *Ajustes* → Sistema y gestión → *Conexiones cifradas con la Nanny*.

- Funciona por SMS y Telegram. El PIN sigue siendo necesario y se comprueba; va dentro del mensaje cifrado.
- **Los comandos escritos a mano siguen funcionando** como se explica en esta página. No van cifrados.
- Las órdenes cifradas tienen su propio límite (60 por hora), así que los SMS falsificados no pueden bloquearlas.
- ¿Un cuidador ha perdido su teléfono? Elimine su conexión en el teléfono de la persona mayor (en el mismo sitio) y cambie el PIN.

---

## 🌐 Nombres en español

Cada comando funciona también con un nombre en español (a partir de la versión 1.7.0), y los nombres originales de abajo siguen funcionando. Los acentos y las mayúsculas no importan (`#donde` funciona igual que `#DÓNDE`). Solo cambia la palabra del comando: `ON`/`OFF`, los números y los textos que siguen son los mismos. Ejemplo: `#1234 #SEGURO ON` es lo mismo que `#1234 #VEILIG ON`. Los nombres en inglés y francés están en [COMMANDS.md](COMMANDS.md).

| Original | Español |
|:---|:---|
| `#WAAR` | `#DÓNDE`, `#UBICACIÓN` |
| `#STATUS` | `#ESTADO` |
| `#STAPPEN` | `#PASOS` |
| `#NETWERK` | `#RED` |
| `#PRIVACY` | `#PRIVACIDAD` |
| `#LAATSTE_OPROEP` | `#ÚLTIMA_LLAMADA` |
| `#AGENDA_VANDAAG` | `#HOY` |
| `#WEKKERS_LIJST` | `#ALARMAS` |
| `#APP_LIJST` | `#APLICACIONES` |
| `#HULP` | `#AYUDA` |
| `#PING` | `#TODO_BIEN` |
| `#BEL_TERUG` | `#LLÁMAME`, `#DEVOLVER_LLAMADA` |
| `#LAMP` | `#LINTERNA` |
| `#KNIPPER` | `#PARPADEAR` |
| `#ZOEK` | `#BUSCAR`, `#SONAR` |
| `#GELUID` | `#FUERTE` |
| `#LAMP_AUTO` | `#LINTERNA_AUTO` |
| `#SPEAKER` | `#ALTAVOZ` |
| `#STIL` | `#SILENCIO` |
| `#UPGRADE` | `#ACTUALIZAR` |
| `#LETTER` | `#TAMAÑO` |
| `#THEMA` | `#TEMA` |
| `#VERWIJDER_CONTACT` | `#BORRAR_CONTACTO` |
| `#CONTACTEN` | `#CONTACTOS` |
| `#CONTACT_WIJZIG` | `#CAMBIAR_CONTACTO` |
| `#CONTACT_WEG` | `#QUITAR_CONTACTO` |
| `#CONTACT_PLAATS` | `#MOVER_CONTACTO` |
| `#CONTACT_SOS` | `#CONTACTO_SOS` |
| `#CONTACT_FOTO` | `#CONTACTO_FOTO` |
| `#WEKKER_WEG` | `#QUITAR_ALARMA` |
| `#GEBLOKKEERD` | `#BLOQUEADOS` |
| `#DEBLOKKEER` | `#DESBLOQUEAR` |
| `#NOTIFICATIES_WEG` | `#BORRAR_NOTIFICACIONES` |
| `#VEILIG` | `#SEGURO`, `#ANTIESTAFAS` |
| `#BLOKKEER` | `#BLOQUEAR` |
| `#SCHERM_TIJD` | `#TIEMPO_PANTALLA` |
| `#SOS_NU` | `#SOS_AHORA` |
| `#SOS_STOP` | `#PARAR_SOS` |
| `#SOS_BALK` | `#BARRA_SOS` |
| `#RESTART` | `#REINICIAR` |
| `#RADIO_STOP` | `#PARAR_RADIO` |
| `#OPEN` | `#ABRIR` |
| `#WEKKER` | `#ALARMA` |
| `#MEDICIJN` | `#MEDICAMENTO`, `#MEDICINA` |
| `#VOORRAAD` | `#EXISTENCIAS` |
| `#AGENDA` | `#CITA` |
| `#BERICHT` | `#MENSAJE` |
| `#HELDER` | `#BRILLO` |
| `#VOLUME_VAST` | `#MANTENER_VOLUMEN` |
| `#SLOT` | `#BLOQUEO` |
| `#VAL` | `#CAÍDA` |
| `#ACCU` | `#SMS_BATERÍA` |
| `#HOME_SLOT` | `#BLOQUEO_INICIO` |
| `#CONTACT` | `#CONTACTO` |
| `#VOLUME` | `#VOLUMEN` |
| `#VOLUME_MEDIA` | `#VOLUMEN_MULTIMEDIA` |

---

## 🛡️ 1. Seguridad y ubicación
Lo más importante para la seguridad de la persona mayor y la ayuda inmediata.

| Comando | Acción | Cuándo |
|:---|:---|:---|
| **`#WAAR`** | Devuelve un enlace de Google Maps con la ubicación GPS actual. | Si la persona se ha perdido o no aparece el teléfono. |
| **`#SOS_NU`** | Inicia directamente todo el procedimiento de emergencia (SMS + llamadas a todos los contactos SOS). | Emergencia grave en la que la persona no puede pulsar el botón. |
| **`#SOS_STOP`** | Detiene un SOS en curso: no hay más mensajes ni llamadas. Una llamada que todavía suena se corta; una conversación continúa. Todos los que recibieron la alarma saben quién la detuvo, y la persona mayor lo ve en la pantalla. | La ayuda ya ha llegado, o fue un error y la persona no puede tocar «Estoy bien». |
| **`#SOS_BALK [ON/OFF]`** | Muestra u oculta la barra SOS roja de la parte inferior de la pantalla de inicio. Mientras está oculta, el botón 🆘 sigue en la pantalla de inicio. | Si siempre hay alguien cerca y la barra se pulsa por error. |
| **`#VAL [ON/OFF] [10-120]`** | Activa o desactiva la detección de caídas y fija cuántos segundos tiene la persona para responder tras una caída antes de que salte la alarma. *Ejemplos: `#VAL ON`, `#VAL 45`, `#VAL ON 45`* La respuesta también avisa si está activada pero no puede funcionar, por ejemplo porque falta el permiso. | La persona se cae más a menudo o necesita más tiempo para responder. |
| **`#ACCU ON/OFF`** | El SMS a los contactos SOS cuando la batería baja del 15 %. | Quiere saber (o ya no) que hay que cargar el teléfono. |
| **`#PING`** | Muestra un botón grande «¿TODO BIEN?» en la pantalla. | Para comprobar rápidamente cómo está, sin molestar con una llamada. |
| **`#BEL_TERUG`** | Hace que el teléfono de la persona mayor llame enseguida a su número. | Si la persona no sabe llamar o está muy nerviosa. |
| **`#SPEAKER`** | Activa el altavoz para la próxima llamada entrante. | Si le cuesta oír o sostener el teléfono. |
| **`#VEILIG ON`** | Bloquea todas las llamadas de números que no están en los contactos (antiestafas). | Contra vendedores telefónicos y estafadores. |
| **`#BLOKKEER [número]`** | Bloquea un número concreto. *Ejemplo: `#BLOKKEER 612345678`* | Para bloquear a mano a alguien que molesta. |

---

## ⚙️ 2. Sistema y conexión
Para restablecer ajustes que la persona mayor haya cambiado por error.

| Comando | Acción | Cuándo |
|:---|:---|:---|
| **`#WIFI ON/OFF`** | Activa o desactiva la Wi-Fi. Android 10 o posterior no lo permite a las apps: la respuesta lo indica. | Si la Wi-Fi se apagó por error. |
| **`#BT ON/OFF`** | Activa o desactiva el Bluetooth. Android 13 o posterior no lo permite a las apps: la respuesta lo indica. | Útil para conectar audífonos. |
| **`#STIL ON/OFF`** | Activa o desactiva No molestar (modo silencioso). | Si la persona no oye las llamadas. |
| **`#VOLUME [0-10]`** | Ajusta el volumen del timbre (de 0 a 10). *Ejemplo: `#VOLUME 10`* | Si se pierden llamadas a menudo. |
| **`#VOLUME_VAST ON/OFF`** | Mantiene el volumen del timbre: si se baja en el teléfono, o si se pone en silencio o en vibración, se restablece al cabo de un segundo. Mantiene el nivel que tiene ahora el teléfono (el máximo si el timbre está apagado); `#VOLUME n` lo cambia. `#STIL ON` y `#VOLUME 0` siguen silenciando el teléfono a propósito. Es lo mismo que *Ajustes* → Llamadas → «Mantener el volumen del timbre». | Si la persona baja el volumen por error. |
| **`#VOLUME_MEDIA [0-10]`** | Ajusta el volumen de la música y la radio. *Ejemplo: `#VOLUME_MEDIA 5`* | Para cambiar el volumen a distancia. |
| **`#HELDER [1-10]`** | Ajusta el brillo de la pantalla (de 1 a 10). Hay que permitirlo una vez en el teléfono: *Ajustes* → **Ajustes avanzados** → **Brillo y tiempo de pantalla**. El brillo automático no se toca. *Ejemplo: `#HELDER 10`* | Si la pantalla está demasiado oscura. |
| **`#SCHERM_TIJD [min]`** | Ajusta cuándo se apaga la pantalla (1, 2, 5 o MAX). Necesita el mismo permiso que `#HELDER`. *Ejemplo: `#SCHERM_TIJD 5`* | Para tener más tiempo para leer. |
| **`#RESTART`** | Reinicia la app Senior Launcher. | Para resolver pequeños fallos a distancia. |
| **`#UPGRADE`** | Instala la última versión del launcher desde GitHub (necesita PIN). Responde enseguida, y otra vez cuando está instalada, cuando la persona tiene que tocar «Actualizar» o si ha fallado. Espera si hay una llamada o un SOS en curso. `#UPDATE_CHECK` hace lo mismo. | Para mantener el teléfono al día sin ir de visita. |

---

## 📱 3. Aspecto y apps
Para adaptar la pantalla a la persona mayor.

| Comando | Acción | Cuándo |
|:---|:---|:---|
| **`#LETTER [1-5]`** | Ajusta el tamaño del texto (1 es normal, 5 es enorme). *Ejemplo: `#LETTER 4`* | Para leer mejor si falla la vista. |
| **`#THEMA [1-3]`** | 1: clásico, 2: alto contraste, 3: claro. *Ejemplo: `#THEMA 2`* | Para ver mejor. |
| **`#SLOT ON/OFF`** | Bloquea o desbloquea el botón de ajustes. | Evita cambios por error. |
| **`#HOME_SLOT ON/OFF`** | Bloquea o desbloquea la pantalla de inicio: mientras está bloqueada, no se pueden añadir, mover ni quitar botones. | Los botones desaparecen o se mueven por error. |
| **`#PIN [código]`** | Cambia el PIN de 4 cifras. *Ejemplo: `#1234 #PIN 5678` (primero el PIN antiguo)* | Para cambiar el acceso de los cuidadores. |
| **`#OPEN [nombre]`** | Abre una app en la pantalla. *Ejemplo: `#OPEN Fotos`* | Para ayudar a encontrar una función. |
| **`#NOTIFICATIES_WEG`** | Borra todas las notificaciones. | Para quitar iconos y avisos que confunden. |

---

## 🗓️ 4. Citas y medicamentos
Para gestionar el calendario y la salud a distancia.

| Comando | Acción | Cuándo |
|:---|:---|:---|
| **`#MEDICIJN [hora] [nombre]`** | Añade un recordatorio diario de un medicamento. *Ejemplo: `#MEDICIJN 08:30 Aspirina`* | Para gestionar los medicamentos a distancia. |
| **`#VOORRAAD [nombre] [cantidad]`** | Actualiza cuántas pastillas quedan. *Ejemplo: `#VOORRAAD Aspirina 20`* | Después de reponerlas. |
| **`#AGENDA [fecha] [hora] [texto]`** | Añade una cita al calendario. *Ejemplo: `#AGENDA 24-12 14:00 Dentista`* | Para apuntar citas a distancia. |
| **`#WEKKER [hora] [nombre]`** | Pone una alarma única o diaria. *Ejemplo: `#WEKKER 07:30 Despertar`* | Para despertar o recordar algo. |
| **`#RADIO_STOP`** | Para enseguida la radio. | Si la persona no encuentra el botón de parar. |

---

## 🔍 5. Diagnóstico y estado
Para saber cómo está el teléfono.

| Comando | Qué responde |
|:---|:---|
| **`#STATUS`** | Batería en %, volumen del timbre y modo silencioso, volumen multimedia, brillo (y si se puede cambiar a distancia), tamaño del texto, y si están activados la detección de caídas (y si funciona de verdad), el SMS de batería y el bloqueo de Inicio. |
| **`#INFO_PLUS`** | Batería, espacio libre, versión de Android (p. ej. Android 16) y versión instalada del launcher (p. ej. Senioren Launcher 1.6.0). |
| **`#PRIVACY`** | Qué funciona en el teléfono: ubicación, SMS, Telegram y llamadas. Avisa si falta un permiso o no hay tarjeta SIM. |
| **`#LAATSTE_OPROEP`** | Detalles de la última llamada entrante o perdida. |
| **`#AGENDA_VANDAAG`** | Lista de todas las citas de hoy. |
| **`#WEKKERS_LIJST`** | Todas las alarmas activas y las horas de los medicamentos. |
| **`#APP_LIJST`** | Las apps más usadas del teléfono. |
| **`#NETWERK`** | Nombre del operador y tipo de conexión (4G/5G). |

---

## ✉️ 6. Mensajes y contactos
Para gestionar los contactos a distancia.

| Comando | Acción | Ejemplo |
|:---|:---|:---|
| **`#BERICHT [texto]`** | Muestra un mensaje grande en la pantalla de la persona mayor. | *`#BERICHT ¡Llego en 10 minutos!`* |
| **`#CONTACT [nombre] [número]`** | Añade un contacto a la lista de marcación rápida. | *`#CONTACT Juan 612345678`* |
| **`#VERWIJDER_CONTACT [nombre]`** | Quita un contacto de la lista. | *`#VERWIJDER_CONTACT Juan`* |
| **`#CONTACTEN`** | Todos los contactos, cada uno con su propio número (ID), 🆘 si recibe el SOS y 📷 si tiene foto. Las listas largas llegan en varios mensajes. | Dos contactos pueden llamarse igual: los comandos siguientes usan el ID. |
| **`#CONTACT_WIJZIG [ID] [nombre] [número]`** | Cambia el nombre y el número. | *`#CONTACT_WIJZIG 12 Juan 612345678`* |
| **`#CONTACT_WEG [ID]`** | Quita el contacto. | *`#CONTACT_WEG 12`* |
| **`#CONTACT_PLAATS [ID] [1, 2, 3…]`** | Mueve el contacto a ese puesto de la lista. En la pantalla Teléfono, las personas a las que más se llama siguen yendo primero. | *`#CONTACT_PLAATS 12 1`* |
| **`#CONTACT_SOS [ID] [ON/OFF]`** | Elige quién recibe el SOS. Solo cifrado (app Nanny) o por Telegram. | *`#CONTACT_SOS 12 ON`* |
| **`#CONTACT_FOTO [ID]`** | Como texto de una foto enviada por Telegram: la foto del contacto. Con `OFF` detrás, también por SMS: quita la foto. | *`#1234 #CONTACT_FOTO 12`* |
| **`#WEKKER_WEG [ID]`** | Quita una alarma; `#WEKKERS_LIJST` muestra el ID detrás de cada una. | *`#WEKKER_WEG 7`* |
| **`#GEBLOKKEERD`** | Los números bloqueados. | Para ver quién no puede llamar. |
| **`#DEBLOKKEER [número]`** | Permite que un número bloqueado vuelva a llamar. | *`#DEBLOKKEER 612345678`* |

Todos necesitan el PIN, y son más fáciles en la app Nanny: pestaña **Contactos**. **Los contactos SOS están protegidos:** quien recibe el SOS también puede enviar comandos, así que hacer a alguien contacto SOS, o cambiar el número de uno, se rechaza por SMS normal (un SMS se puede leer y su remitente falsificar). El último contacto SOS no se puede quitar.

---

## 🔦 7. Búsqueda y herramientas

| Comando | Acción | Cuándo |
|:---|:---|:---|
| **`#ZOEK`** | El teléfono dice en voz alta «¡Estoy aquí!» y vibra al máximo. | Para encontrar un teléfono perdido cerca. |
| **`#LAMP ON/OFF`** | Enciende o apaga la linterna. | Para ayudar a la persona a oscuras. |
| **`#LAMP_AUTO [min]`** | Enciende la linterna durante X minutos. | *Ejemplo: `#LAMP_AUTO 5`* |
| **`#KNIPPER`** | Hace parpadear la linterna 10 veces. | Una señal visual para encontrar el teléfono. |

---

## 📬 ¿Necesita ayuda?
Envíe **`#AYUDA`** (o `#HULP`) al teléfono de la persona mayor para recibir los códigos más importantes en su propio teléfono.
