# 📖 Guía para cuidadores y familiares

**🌐 Idioma:** [English](DOCS_ADMIN.md) · [Русский](DOCS_ADMIN_RU.md) · [Nederlands](DOCS_BEHEERDER_NL.md) · **Español**

Le damos la bienvenida a Senioren Launcher. Esta guía es para familiares, cuidadores y administradores. El launcher está totalmente preparado para **Android 16 (Baklava)** y cumple la estricta legislación europea de privacidad (**RGPD**).

---

## 🛠️ 0. Primera instalación (asistente de configuración)
1.  **Elija el idioma:** la primera pantalla pregunta el idioma (Español, English, ...). Se puede cambiar después en *Ajustes*.
2.  **Acepte la declaración de privacidad.**
3.  **Elija quién es:** *Soy el cuidador* (configuración técnica) o *Soy el usuario* (las preferencias de la persona mayor). Los dos botones configuran este mismo launcher; para su propio teléfono hace falta la app aparte [Senioren Launcher Nanny](https://github.com/yhurynovich/senioren-launcher-nanny).
4.  **Pasos del cuidador:** permisos (incluido el micrófono, para las llamadas de Telegram), permisos del sistema, **Ordenar**, apps predeterminadas (Inicio, Teléfono, SMS), **extras** (opcional, véase abajo), contactos principales (hasta 4, que pasan a ser favoritos y contactos SOS), detección de caídas, PIN y ayuda a distancia.
5.  **Entregue el teléfono a la persona mayor,** que elige el tamaño del texto y los colores.

**Permisos del sistema (paso 2)** — ponga todas las filas en verde; al tocar una fila se abre la página correspondiente de Android:
- acceso a las notificaciones, **Permitir notificaciones**, aparecer encima, notificaciones a pantalla completa, alarmas, **instalar apps desconocidas** (para las actualizaciones);
- **Funcionar en segundo plano:** en Ahorro de batería, elija **«Sin restricciones»**, para que las llamadas, el SOS y las alarmas funcionen con la pantalla apagada;
- **Solo Xiaomi / Redmi / POCO:** **Inicio automático** y, en *Otros permisos*, **«Mostrar ventanas emergentes mientras se ejecuta en segundo plano»** y **«Mostrar en la pantalla de bloqueo»**. Sin Inicio automático, Xiaomi detiene el launcher y las llamadas de Telegram solo suenan en la app oficial de Telegram.

**Extras (opcional)** — el teléfono funciona también sin esto; *Siguiente* los omite:
- **Brillo y tiempo de pantalla:** hace falta para `#HELDER` y `#SCHERM_TIJD` y para los mismos controles de la app Nanny. Toque **Permitir** y active **«Modificar ajustes del sistema»** (el nombre varía según el teléfono) para el launcher. El brillo automático no se toca: si está activado, el teléfono puede volver a cambiar el brillo por sí solo. Más tarde: *Ajustes* → Sistema → **Ajustes avanzados**.
- **Telegram:** abre la app Telegram en la tienda. El launcher lleva Telegram incorporado, pero el número necesita antes una cuenta, que se crea en la app Telegram. Después, conecte el launcher (véase *Telegram* más abajo).

> **Consejo:** todas las pantallas de configuración se desplazan y se adaptan a la pantalla, y el botón *Siguiente* se queda siempre abajo, encima de los botones de navegación, también con el texto más grande.
>
> **Comprobar más tarde:** *Ajustes* → Sistema → **Ajustes avanzados** muestra las mismas filas con su estado actual (verde = bien), además de accesos directos a la información de la app y a los ajustes de Android. Debajo, una fila abre la app propietaria del dispositivo (como OwnDroid, que puede bloquear los cambios de Wi-Fi o la instalación de apps); aparece en gris si el teléfono no tiene ninguna. Si falta un permiso de Xiaomi, también se indica en la parte superior de *Ajustes* → Llamadas.

---

## 🔐 1. Autorización: registrarse como administrador
Para gestionar el teléfono a distancia, su número debe estar reconocido como contacto SOS autorizado.

### Paso a paso:
1.  **Abra los contactos:** en la pantalla de la persona mayor, toque el botón **«Contactos»**.
2.  **Añada un contacto:** añádase a usted (o edite su contacto si ya existe).
3.  **Marque la estrella:** compruebe que está marcado como **favorito / contacto SOS** (normalmente, tocando la estrella junto al nombre). La estrella de un contacto SOS no se puede quitar por accidente con un toque: cámbielo en Ajustes o a distancia.
4.  **Reconocimiento del número:** escriba su número. Se reconocen las formas local e internacional del mismo número, pero debe coincidir el número **completo** (no solo las últimas cifras):
    *   Local: `612345678` (un número del país de la tarjeta SIM de la persona mayor)
    *   Internacional: `+34612345678` o `0034612345678` (use siempre esta forma para un número de otro país)
5.  **Pruebe:** envíe un SMS con el texto `#PING` desde su teléfono al de la persona mayor. Si aparece una pregunta en su pantalla, la conexión funciona.

---

## 🏠 2. Organizar la pantalla de inicio
- **Disposición y tamaño del texto:** *Ajustes* (protegidos con PIN) → elija 1x1, 2x3 o 3x4 y el tamaño del texto. El número de filas se adapta a la pantalla, así que no se corta nada. Los botones que no caben pasan a otras páginas que se deslizan (los puntos bajo la cuadrícula).
- **Cambiar el orden de los botones:** mantenga pulsado un botón, use **«◀ Antes»** o **«Después ▶»** tantas veces como quiera y toque **LISTO**. El cuadro muestra la posición, por ejemplo «Llamadas: posición 2 de 8».
- **Cambiar o quitar una app:** en el mismo cuadro, toque **«Cambiar o quitar»** (no disponible para Ajustes). Para recuperar un botón de Wi-Fi o Bluetooth que se quitó, actívelo en *Ajustes* → Apps visibles.
- **Una persona como botón:** toque **«+»** → **«Persona a quien llamar»** y elija un contacto. Después, un solo toque en el botón llama a esa persona. El botón guarda el número con el que se creó: si el número cambia, quite el botón y añada a la persona de nuevo.
- **Bloquear Inicio:** *Ajustes* → **«Bloquear Inicio»**: ya no se pueden añadir, mover ni quitar botones por error, y «+» se oculta. Para cambiar algo usted mismo, use **«Organizar Inicio»** en el mismo lugar: toque un botón para moverlo o quitarlo y **LISTO** al terminar (también termina al apagarse la pantalla o a los 2 minutos). A distancia: `#1234 #HOME_SLOT ON` / `OFF`.
- **Idioma:** *Ajustes* → Idioma. La app se reinicia y muestra el nuevo idioma.
- **Reloj grande:** toque la hora en la parte superior de la pantalla de inicio para ver la hora y la fecha muy grandes. Toque en cualquier parte para cerrarlo.
- **Reloj que habla:** al tocar el reloj, el teléfono también dice la hora, las llamadas perdidas del día y el tiempo (activado de forma predeterminada; *Ajustes* → **«Reloj que habla»**).
- **Formato de 12 o 24 horas:** el launcher muestra las horas igual que el teléfono («2:05 p. m.» o «14:05»): en la pantalla de inicio, las alarmas, los recordatorios, los mensajes y las llamadas. Se cambia en los *Ajustes* del propio teléfono → Fecha y hora → **Formato de 24 horas**.
- **Las fechas** siguen la región del teléfono: «martes, 29 de diciembre»; en inglés, «Tuesday, December 29» en Canadá y EE. UU.
- **Teléfonos pequeños:** cuando hay poco espacio (pantalla pequeña o texto muy grande), los títulos y los márgenes son menores. En un teléfono pequeño las letras dejan de crecer antes de que las palabras no quepan en la pantalla, así que allí el control del tamaño del texto termina antes.

### 🔑 PIN de los ajustes
- **El asistente de configuración pide un PIN de 4 cifras** (pasos del cuidador); no se puede omitir. En los teléfonos configurados con una versión anterior, `1234` funciona hasta que se elija un PIN, y hasta entonces se rechazan los comandos por SMS que cambian algo.
- El PIN se guarda solo como hash con sal. **Tras 5 PIN incorrectos**, el teclado espera 30 segundos, y más tiempo después de cada nuevo intento incorrecto (hasta 15 minutos).
- **Bloquear:** el menú solo pide el PIN después de tocar **«Bloquear el menú»** en la parte inferior de *Ajustes*.
- **Cambiarlo en el teléfono:** *Ajustes* → Sistema y gestión → **🔑 Cambiar el PIN**: el PIN actual (el PIN de fábrica `1234` si aún no se eligió ninguno) y luego dos veces el PIN nuevo. Se rechazan los PIN fáciles (`0000`, `1234`, `4321`…) y el PIN actual. **Si usa la app Nanny, escriba allí también el PIN nuevo** (Ajustes → PIN del ayudante); si no, se rechazan sus comandos. Todos los contactos SOS reciben un mensaje 🔐 de que el PIN ha cambiado (sin el PIN); la app Nanny muestra entonces un aviso y marca su PIN como anticuado.
- **Cambiarlo a distancia:** envíe un SMS `#1234 #PIN 5678` desde un contacto SOS: primero el PIN actual y luego el nuevo (consulte [COMMANDS_ES.md](COMMANDS_ES.md)).
- **PIN olvidado:** ya no se puede restablecer por SMS (eso permitiría tomar el control a cualquiera que falsificara su número). Borre los datos de la app o reinstálela (se pierden todos los ajustes) y repita el asistente de configuración.

### 💬 Telegram (mensajes y llamadas)
El launcher lleva Telegram integrado, así que la persona mayor no tiene que aprender a usar la app Telegram. Los chats de Telegram aparecen en **Mensajes** junto a las conversaciones por SMS, y las llamadas de Telegram usan la pantalla de llamada grande del launcher.

**Conectar (una vez):**
1. Abra **Mensajes** → **«Conectar Telegram»**.
2. Compruebe el número de teléfono y toque **«Enviar código»**. El código llega por SMS y **se rellena solo**. Si Telegram lo envía a otro dispositivo donde la persona ya tiene la sesión iniciada, escríbalo.
3. Si la cuenta tiene una contraseña de Telegram (verificación en dos pasos), escríbala.
- **Más fácil con un ayudante:** toque **«Que un ayudante escanee un código»**. En su propio teléfono, abra Telegram → *Ajustes* → *Dispositivos* → **Vincular dispositivo de escritorio** y escanee el código del teléfono de la persona mayor.
- El número de teléfono ya debe tener una cuenta de Telegram. Si no, créela primero en la app Telegram; el asistente de configuración tiene un botón para instalarla (paso *Extras*).
- Si no aparece el botón, esta versión de la app se compiló sin Telegram (consulte [TELEGRAM.md](TELEGRAM.md)).

**Llamar:**
- Abra un chat de Telegram y toque el botón verde grande **«Llamar»** debajo del nombre, o el botón azul de la **cámara** que está al lado para hacer una **videollamada**. Las llamadas desde la pantalla **Contactos** también usan Telegram si así se elige en los ajustes (ver abajo). La primera vez, Android pide permiso para el micrófono (y la cámara): permítalo; si no, la otra persona no podrá oír ni ver a la persona mayor.
- Durante la llamada: **Altavoz**, **Micrófono** (silenciar), **Activar cámara** y **Colgar**. La pantalla se apaga al acercar el teléfono a la oreja.
- **Videollamadas:** la otra persona llena la pantalla; la imagen propia aparece pequeña en una esquina y se puede arrastrar a cualquier sitio. Botones: **Cámara activada/apagada**, **Cambiar cámara** (delantera/trasera), **Altavoz**, **Micrófono**, **Colgar**. El panel de botones se pliega con el tirador que tiene encima (o tocando el vídeo); **Colgar** siempre queda a la vista. Las videollamadas empiezan con el altavoz.
- **Las llamadas entrantes de Telegram** suenan con el timbre normal y abren una pantalla completa **Contestar / Rechazar**, también con el teléfono bloqueado. El launcher mantiene Telegram conectado en segundo plano (una pequeña notificación silenciosa «Telegram está conectado»), así que las llamadas llegan con la pantalla apagada.
- **Mantener el volumen del timbre:** *Ajustes* → Llamadas → **«Mantener el volumen del timbre»** (desactivado de forma predeterminada). Si el volumen se baja en el teléfono (en el bolsillo o con el botón equivocado), o si el teléfono se pone en silencio o en vibración, el launcher lo restablece al cabo de un segundo y muestra un mensaje breve, para que se oigan las llamadas. Mantiene el nivel que tiene el teléfono al activarlo: ajuste primero el volumen. Subirlo no es problema. Mientras suena o está en curso una llamada, espera, así que un botón de volumen todavía puede silenciar esa llamada; cuando entra una llamada, primero se corrige el volumen. No molestar no cambia. A distancia: `#1234 #VOLUME_VAST ON` / `OFF`; `#VOLUME n` cambia el nivel que se mantiene, y `#STIL ON` o `#VOLUME 0` siguen silenciando el teléfono a propósito.
- **Respuesta automática para contactos con estrella:** *Ajustes* → Llamadas → **«Contestar automáticamente las llamadas de Telegram de contactos con estrella»** (desactivado de forma predeterminada). Cuando llama por Telegram un contacto con estrella (la estrella de la app Contactos del teléfono), se contesta a los 5 segundos por el altavoz; la pantalla muestra la cuenta atrás. Es útil cuando la persona no puede alcanzar el teléfono. A quien llama se le reconoce solo por el número de teléfono que indica Telegram (o buscando en Telegram los números con estrella), nunca por el nombre. Las videollamadas se contestan con la **cámara apagada** de la persona mayor, que puede encenderla.
- **Historial de llamadas:** las llamadas de Telegram aparecen en el historial de la pantalla Teléfono junto a las normales; una llamada perdida muestra el aviso **«Llamada perdida de Telegram»** con **DEVOLVER LA LLAMADA**.
- **Recientes:** una fila por persona con el número de llamadas. **NUEVO** marca a quien llamó y aún no se ha mirado ni se le ha devuelto la llamada. Un toque abre a la persona con un botón grande para llamar, así que un toque equivocado no llama a nadie.
- **Más alto:** un botón de la pantalla de llamada sube el volumen un paso con cada toque y avisa cuando ya está al máximo. Está en las llamadas normales y en las de Telegram.
- Para Android, las llamadas de Telegram son llamadas de verdad: unos auriculares Bluetooth o el manos libres del coche pueden contestar y colgar, y la música se detiene.
- Telegram cifra las llamadas de extremo a extremo.

**Telegram automático para las llamadas normales:** *Ajustes* → **Llamadas**: **«Preferir Telegram para las llamadas internacionales»** (activado de forma predeterminada) y **«Preferir Telegram para todas las llamadas»**. Cuando la persona mayor llama a un número desde la pantalla Teléfono, la llamada va por Telegram (en el launcher) si ese contacto tiene Telegram; si no, se prueba con la app oficial de Telegram, y en último caso se hace una llamada normal. Los números de emergencia y otros números cortos siempre van por la red telefónica.

**Sin tarjeta SIM:** las llamadas desde la pantalla Teléfono van automáticamente por Telegram. Si el contacto no está en Telegram, un mensaje indica que no se puede llamar. En muchos países, los números de emergencia (112/911) funcionan también sin SIM, pero no en todos: compruebe cómo es en el suyo y no cuente con ello sin saberlo.

**Grupos y fotos:** los chats de grupo también aparecen en Mensajes. Las fotos y los vídeos de la familia se ven en el chat (al tocarlos se abren a pantalla completa y el vídeo se reproduce), y la persona mayor puede enviar una foto de la cámara o de la galería; se desactiva en *Ajustes* → **«Fotos en los chats de Telegram»**. Los mensajes de voz y los archivos todavía aparecen como «[Foto o archivo]».

**Desconectar:** Mensajes → Telegram → **«Desconectar Telegram»**. Esto cierra la sesión y borra los datos de Telegram guardados en el teléfono.

### 🆘 SOS: asegurarse de que llega la ayuda
Cuando la persona mayor pulsa SOS (o se detecta una caída):
0. **Cuenta atrás:** la barra SOS roja de la parte inferior de la pantalla de inicio y el botón 🆘 hacen lo mismo: una cuenta atrás de 5 segundos con pitidos que se puede cancelar y luego la pantalla SOS con el progreso y **«Estoy bien»**.
   - **Ocultar la barra SOS:** *Ajustes* → Seguridad y emergencias → **🆘 Barra SOS en la pantalla de inicio**. Es útil si siempre hay alguien cerca y la barra se pulsa por error. Mientras está oculta, el botón 🆘 se pone en la pantalla de inicio y no se puede quitar. La detección de caídas y `#SOS_NU` siguen funcionando. A distancia: `#1234 #SOS_BALK OFF` / `ON`.
   - **Detección de caídas:** *Ajustes* → Seguridad y emergencias. Tras una caída fuerte, el teléfono pregunta si todo va bien; si no hay respuesta, activa la alarma SOS. Usted elige cuánto espera (de 10 a 120 segundos, 30 al principio). A distancia: `#1234 #VAL ON` / `OFF`, `#1234 #VAL 45`; `#STATUS` dice si funciona de verdad.
1. **Mensajes:** cada contacto SOS recibe un SMS con la ubicación. El teléfono busca su ubicación durante 10 segundos como máximo; si no la encuentra, envía la última conocida si tiene 15 minutos como máximo; si no, el mensaje sale sin enlace al mapa. Los contactos a los que no llega el SMS (sin tarjeta SIM o con un SMS fallido) reciben el mismo mensaje por **Telegram**. La pantalla muestra «Alarma enviada: X por SMS, Y por Telegram».
2. **Llamadas:** el teléfono llama a los contactos SOS uno tras otro, por el altavoz, hasta que alguien habla con la persona mayor unos 25 segundos (3 rondas como máximo). Sin tarjeta SIM son llamadas de Telegram. Se detienen al tocar **«Estoy bien»**. A distancia: `#1234 #SOS_STOP`, o **Detener el SOS** en la pestaña Seguridad de la app Nanny; todos los que recibieron la alarma, y la persona mayor, saben quién la detuvo.
3. **Se ignora el modo silencioso:** durante una emergencia, el teléfono desactiva el modo silencioso y No molestar y pone al máximo el volumen del timbre, de las llamadas y de las alarmas, para que se oiga la llamada de vuelta. Los ajustes anteriores vuelven tras **«Estoy bien»** o a los 30 minutos. Lo mismo ocurre cuando la persona mayor marca un número de emergencia.
4. **Si no se pudo avisar a nadie** (sin SIM, sin Internet, sin contactos SOS…), una pantalla roja dice **«LA AYUDA NO ESTÁ EN CAMINO»** con el motivo y un botón grande para llamar al número de emergencia: **112** en España, **911** en México, Argentina, Costa Rica, Ecuador, El Salvador, Honduras, Panamá, Paraguay, Puerto Rico, República Dominicana, Uruguay, Venezuela, Estados Unidos y Canadá, **123** en Colombia y **133** en Chile. En los demás países el botón llama al **112**: compruebe si es correcto en el suyo (por ejemplo, en Bolivia, Cuba, Guatemala, Nicaragua y Perú) y, por si acaso, guarde también los números locales en los contactos.
5. **La falta de permisos nunca retrasa la alarma.** El SOS y la detección de caídas siempre se activan y usan lo que está permitido: sin permiso para SMS o llamadas, el mensaje y las llamadas van por Telegram; sin permiso de ubicación no hay enlace al mapa. Mientras falte algo, la pantalla de inicio muestra una tarjeta ámbar **«SOS no funciona del todo»**; tóquela para permitirlo.

**Para los contactos SOS (cuidadores): asegúrese de que la llamada le llega cuando su teléfono está en silencio.**
- **iPhone:** Contactos → la persona mayor → Editar → Tono de llamada → active **Omisión de emergencia** (haga lo mismo en Tono de mensaje).
- **Android:** marque el contacto de la persona mayor con una estrella y, en No molestar, permita las llamadas y los mensajes de los **contactos destacados** y active las **llamadas repetidas**. El SOS le vuelve a llamar en pocos minutos, así que la llamada suena.
- **Alarma para quien cuida:** instale Senioren Launcher también en su propio teléfono (no hace falta usarlo como pantalla de inicio; basta con abrirlo una vez y permitir los SMS). Todos los mensajes SOS empiezan por 🆘; cuando llega uno, su teléfono hace sonar una **alarma fuerte**, incluso en silencio, con **Devolver la llamada**, **Abrir el mapa** y **Parar la alarma**. **Guarde el número de la persona mayor en sus contactos** (en formato internacional si es extranjero): se ignoran los mensajes 🆘 de números no guardados, y suenan como máximo 5 alarmas por hora.

**Permisos para todo esto** (el asistente de configuración pide la mayoría): acceso a No molestar (*Ajustes → Apps → Acceso especial → Acceso a No molestar → Senioren Launcher*), acceso a las notificaciones y, en los teléfonos **Xiaomi/Redmi/POCO**, **Inicio automático** para el launcher (*Ajustes → Apps → Administrar apps → Senioren Launcher → Inicio automático*). Sin Inicio automático, MIUI bloquea el servicio de notificaciones: entonces no funcionan «Borrar todo» ni ocultar el aviso de llamada de la app Telegram.

### 👆 Toques dobles
Una pantalla recién abierta ignora los toques durante 0,7 segundos, para que un segundo toque no cuelgue una llamada, apague una alarma ni abra un icono por accidente. Si un botón no reacciona, tóquelo otra vez. SOS en la pantalla de inicio, Contestar y Rechazar funcionan siempre al instante.

### 💊 Medicamentos y alarmas
- **Recordatorio de medicamento:** a pantalla completa y con sonido. La persona mayor toca «tomado» o «recordar en 15 minutos».
- **No tomado:** los contactos SOS reciben un mensaje a los 5 minutos si nadie responde al recordatorio en pantalla, o al cabo de una hora si solo fue una notificación. Por SMS, o por Telegram sin tarjeta SIM. También queda en el historial del medicamento.
- **Alarma:** suena cada día elegido. Sin ningún día suena una sola vez y luego se desactiva («Una vez»).

### 🔋 Batería
Las dos opciones están en *Ajustes* → Seguridad y emergencias, y están activadas de forma predeterminada:
- **SMS de batería (<15%):** cuando la batería baja del 15 %, cada contacto SOS recibe un SMS («🔋 14% La batería está casi agotada…»), o un mensaje de Telegram si el SMS no llega. El siguiente solo se envía después de cargar el teléfono. No hace sonar la alarma para quien cuida. A distancia: `#1234 #ACCU ON` / `OFF`.
- **Recordatorio de carga (22:00):** un aviso para la persona mayor a las 22:00 si el teléfono no se está cargando y la batería está por debajo del 80 %.

### 🔔 Notificaciones y botón Atrás
- **«Borrar todo»** en la pantalla de notificaciones también marca como leídos los chats de Telegram, WhatsApp y apps similares, para que no vuelvan enseguida.
- La **casa** de la esquina superior izquierda de cada pantalla lleva directamente a la pantalla de inicio. La **flecha atrás** que está al lado retrocede un paso, por ejemplo de un chat a la lista de conversaciones; solo aparece cuando hay un paso al que volver.
- **Botón o gesto Atrás:** retrocede una pantalla. En el teléfono de la persona mayor (Senioren Launcher es la app de inicio), Atrás en la pantalla de inicio lleva a la página 1 y después no hace nada, así que no se puede salir del launcher por error. En el teléfono de un ayudante cierra la app como siempre.
- **Durante una llamada** (normal o de Telegram), Atrás no hace nada, para que el botón de colgar siga en la pantalla. Si entra una segunda llamada normal, la primera espera y vuelve sola.
- **Botón Inicio:** vuelve siempre a la página 1 de la pantalla de inicio, también desde dentro del launcher (excepto durante un SOS o cuando suena una llamada).
- **Asistente de configuración:** Atrás lleva al paso anterior.

### 🧹 Ordenar
*Ajustes* → **Ordenar** (también es un paso de la configuración): cuando la pantalla lleva 10 minutos apagada, el launcher vuelve a la pantalla de inicio y cierra las apps que ya no se usan. Las apps que reproducen sonido, navegan o están en una llamada siguen abiertas, igual que las más usadas y las que elija en **«Apps que siguen abiertas»**.
- Necesita **«Permitir cerrar otras apps»**: en los ajustes de Accesibilidad de Android, elija **«Senior Launcher: ordenar»** (en Xiaomi, en *Apps descargadas*) y actívelo. Si el interruptor está en gris: Información de la app del launcher → ⋮ → **«Permitir ajustes restringidos»**, e inténtelo de nuevo.
- En los teléfonos con **Gemini Nano** decide Nano en el propio teléfono (no se envía nada a Internet); en los demás deciden unas reglas sencillas.

### 🔎 Ajustes: buscar, guardar y cargar
- **Buscar:** escriba en el campo de arriba en *Ajustes*, por ejemplo «letra», «timbre» o «spam». Encuentra un ajuste por su nombre y por las palabras que usa la gente, en el idioma del teléfono.
- **Guardar en un archivo:** *Ajustes* → Sistema y gestión → **💾 Guardar los ajustes en un archivo**. Práctico para un teléfono nuevo o para otra persona mayor que deba tener el mismo launcher. Usted elige si van también los contactos, medicamentos, alarmas, números bloqueados y datos médicos. El PIN, Telegram y las fotos no van nunca. **El archivo no está cifrado:** si lleva contactos y medicamentos, guárdelo en un lugar seguro y bórrelo cuando termine.
- **Cargar desde un archivo:** en el mismo lugar, **📂 Cargar los ajustes de un archivo**. Los ajustes se sustituyen; los contactos, medicamentos y alarmas solo se añaden, no se quita nada de la persona mayor. Al final el launcher indica lo que aún debe hacer usted, como apps que no están en este teléfono y permisos.

### 🕒 Avisos anteriores
- Si se borró una notificación por error: *Notificaciones* → **🕒 Avisos anteriores**. Muestra de quién o de qué era y cuándo, de los últimos 3 días, con un botón que abre la app. El texto de los mensajes no se guarda nunca y la lista no sale del teléfono. Se puede desactivar: *Ajustes* → **Recordar los avisos anteriores**.

### 🔢 Teclado de marcar
- Cuando se escribe un número que es de un solo contacto, su nombre aparece a partir de 4 cifras. Al tocarlo se completa el número; la llamada solo empieza con el botón verde.

### 🔄 Entregar el teléfono a otra persona
- *Ajustes* → Sistema → **«Repetir la configuración tras reiniciar»**. Justo después del próximo reinicio (en cuanto arranca el launcher) empieza de nuevo el asistente de configuración, y la opción se desactiva sola, así que ocurre una sola vez. Se borra el número de teléfono propio guardado; los contactos, los medicamentos y las alarmas se conservan. Si hace falta, desconecte Telegram en Mensajes.

---

## 📱 3. Privacidad y seguridad (preparado para Android 16)
La app sigue el principio de **privacidad desde el diseño**. Esto significa:
*   **Avisos de privacidad:** en las pantallas que usan datos sensibles (como la ubicación o los contactos), la persona mayor ve un icono azul de privacidad con una explicación clara de por qué hacen falta los datos.
*   **Actualizaciones seguras:** el launcher busca una nueva versión en GitHub al arrancar y una vez al día, la descarga por HTTPS, comprueba que es la misma app firmada con la misma clave y la instala (nunca durante una llamada o un SOS). La primera actualización pide tocar una vez **«Actualizar»**; después, en Android 12 y posteriores, se instalan solas. Los teléfonos **Xiaomi/Redmi/POCO** siempre muestran su pantalla de instalación: toque **«Actualizar»** cada vez (la pantalla se abre sola, o toque la notificación). *Instalar apps desconocidas* debe estar permitido (paso 2 de la configuración). Para comprobarlo a mano: *Ajustes* → **Información y privacidad** muestra la versión y un botón **BUSCAR ACTUALIZACIONES**.
*   **Protección contra estafas:** *Ajustes* → Seguridad y emergencias → **Filtro antiestafas** (desactivado de forma predeterminada; a distancia, `#VEILIG ON`) rechaza las llamadas de números que no están en los contactos y de números ocultos. No importa cómo se guardó un número (`612 345 678` o `+34612345678`). Durante 30 minutos después de un SOS o de una llamada a un número de emergencia pasan todas las llamadas, para que el servicio de emergencia pueda llamar de vuelta. Los números bloqueados con `#BLOKKEER` se rechazan siempre.

---

## 🎮 4. Control a distancia por SMS
Envíe un SMS a la persona mayor con uno de estos códigos. La app reacciona enseguida. Los comandos que cambian algo necesitan delante el PIN del ayudante, por ejemplo `#1234 #VOLUME 8`. Los códigos tienen también nombres en español, como `#DÓNDE` por `#WAAR`: la lista completa, con explicaciones, está en [COMMANDS_ES.md](COMMANDS_ES.md).

| Categoría | Código | Acción |
|:----------|:-----|:------|
| **Bienestar** | `#WAAR` | Recibir la ubicación GPS por Google Maps. |
| | `#STATUS` | Ver la batería, el volumen y el modo silencioso. |
| | `#PING` | Mostrar «¿TODO BIEN?» en letras grandes en la pantalla. |
| | `#BEL_TERUG` | El teléfono le devuelve la llamada enseguida. |
| **Ayuda** | `#LAMP ON` / `#LAMP OFF` | Encender o apagar la linterna a distancia. |
| | `#KNIPPER` | Hacer parpadear la linterna 10 veces (para encontrar el teléfono). |
| | `#BERICHT [texto]` | Mostrar un mensaje grande en la pantalla. |
| **Ajustes** | `#VOLUME [0-10]` | Ajustar el volumen del timbre (p. ej. `#VOLUME 8`). |
| | `#VOLUME_VAST ON` / `OFF` | Mantener el volumen del timbre (ver Llamadas, más arriba). |
| | `#HELDER [1-10]` | Ajustar el brillo de la pantalla. Hay que permitirlo una vez en el teléfono (*Extras* en el asistente, o *Ajustes* → **Ajustes avanzados**). |
| | `#VAL ON` / `OFF` / `#VAL [10-120]` | Detección de caídas, y los segundos para responder. |
| | `#ACCU ON` / `OFF` | El SMS cuando la batería está baja. |
| | `#HOME_SLOT ON` / `OFF` | Bloquear la pantalla de inicio (ver Inicio, más arriba). |
| | `#WIFI ON` / `OFF` | Activar o desactivar la Wi-Fi. Android 10 y posteriores no lo permiten a las apps: la respuesta lo indica. |
| | `#STIL ON` / `OFF` | Activar o desactivar el modo silencioso (No molestar). El launcher necesita acceso a No molestar; si falta, la respuesta lo indica. |
| **Gestión** | `#PRIVACY` | Recibir un resumen de los permisos. |
| | `#UPGRADE` | Instalar ahora la última versión (necesita PIN); recibe una respuesta cuando termina. `#UPDATE_CHECK` hace lo mismo. |
| | `#RESTART` | Reiniciar el launcher. |
| | `#THEMA [1, 2 o 3]` | Cambiar el tema (1 = clásico, 2 = alto contraste, 3 = claro). |
| **Listas** | `#CONTACTEN`, `#CONTACT_WIJZIG`, `#CONTACT_WEG`, `#CONTACT_SOS`, `#WEKKER_WEG`, `#DEBLOKKEER`… | Ver y cambiar los contactos, alarmas y números bloqueados, y elegir quién recibe el SOS: lo más fácil es la pestaña **Contactos** de la app Nanny. Todos están en [COMMANDS_ES.md](COMMANDS_ES.md). |

---

## ❓ Preguntas frecuentes

**P: ¿Por qué el teléfono no responde a mi SMS?**
*   Compruebe que su número está en la lista de contactos con una estrella (SOS).
*   Compruebe que la persona mayor tiene saldo para enviar la respuesta por SMS.

**P: ¿Puede haber varios administradores?**
*Sí, todos los contactos marcados como SOS/favoritos pueden usar los comandos.*

**P: ¿Es exacta la ubicación?**
*La app usa el GPS. En interiores, la precisión puede variar.*

**P: El texto es demasiado grande y no encuentro un botón.**
*Las pantallas se desplazan, y la pantalla de inicio muestra menos filas cuando el texto es más grande; deslice hacia un lado para ver más botones. Si el texto sigue siendo demasiado grande, reduzca el tamaño en Ajustes o envíe `#LETTER 3`.*

---

## 📬 Contacto
Para problemas e ideas sobre esta versión, abra un tema en las [Discussions de GitHub](https://github.com/yhurynovich/senioren-launcher-ru/discussions).
