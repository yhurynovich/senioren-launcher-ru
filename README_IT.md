# 📱 Senioren Launcher 🛡️

**🌐** [English](README.md) · [Русский](README_RU.md) · [Nederlands](README_NL.md) · [Deutsch](README_DE.md) · [Français](README_FR.md) · **Italiano** · [Español](README_ES.md) · [Türkçe](README_TR.md) · [العربية](README_AR.md)

[![Open Source Love](https://badges.frapsoft.com/os/v1/open-source.svg?v=103)](https://github.com/cma58/senioren-launcher)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL%20v3-blue.svg)](LICENSE)
[![Privacy](https://img.shields.io/badge/Privacy-100%25-brightgreen.svg)](PRIVACY_EN.md)
[![Android 8+](https://img.shields.io/badge/Android-8%2B-green.svg)](https://developer.android.com)

**Il launcher Android onesto e open source per i nostri anziani. Fatto per rendere la tecnologia di nuovo accessibile, sicura e umana.**

100% gratuito e open source: nessun tracciamento, nessuna pubblicità, nessun cloud nostro.

---

## 🔗 Due app che lavorano insieme
1. **Senioren Launcher** (questa app) si installa sul **telefono della persona anziana**. Sostituisce la schermata Home con una semplice e sicura ed esegue i comandi inviati dai familiari.
2. **[Senioren Launcher Nanny](https://github.com/yhurynovich/senioren-launcher-nanny)** si installa sul **telefono del familiare o di chi assiste**. Invia quei comandi e mostra le risposte: batteria, posizione, calendario e altro.

Nella configurazione guidata del launcher, entrambi i pulsanti (*SONO IL FAMILIARE* / *SONO L'UTENTE*) configurano lo stesso launcher su quel telefono; cambiano solo i passaggi.

---

## 📥 Installazione
- Scarica l'APK dall'[ultima versione](https://github.com/yhurynovich/senioren-launcher-ru/releases/latest) e aprilo sul telefono.
- Da quel momento il launcher si aggiorna da solo da GitHub. Sui telefoni Xiaomi, Android mostra una schermata «Aggiorna» da toccare una volta per ogni aggiornamento.
- La configurazione guidata chiede prima la lingua, poi il consenso sulla privacy, e infine accompagna attraverso le autorizzazioni, i contatti SOS e il PIN delle impostazioni.

---

## 🌟 Perché Senioren Launcher?
La maggior parte degli smartphone è pensata per chi ci è cresciuto. Questo launcher segue regole rigorose per le persone anziane:
- **Niente da imparare:** nessun gesto di scorrimento e nessun menu nascosto; tutto è visibile.
- **Facile da vedere:** pulsanti molto grandi, temi ad alto contrasto e testo fino alla dimensione 36.
- **Suono e tatto:** sveglie e meteo letti ad alta voce, vibrazione a ogni tocco.
- **Tranquillità:** nessuna pubblicità, nessuna notifica o finestra inutile.

---

## ✨ Funzioni principali

### 🏠 Schermata Home
- **Griglie da 1×1, 2×3 o 3×4 riquadri.** Il numero di righe segue l'altezza libera dello schermo e la dimensione del testo, quindi i riquadri non vengono mai tagliati; quelli in più vanno su altre pagine da scorrere.
- **Spostare i riquadri senza trascinarli:** tieni premuto un riquadro e usa i grandi pulsanti **«◀ Prima»** e **«Dopo ▶»**. Ogni passaggio si può annullare.
- **Contatori** per le chiamate perse e i messaggi non letti; **luce notturna** nella schermata della sveglia.
- **Impostazioni protette da un PIN** che il familiare sceglie nella configurazione guidata. Viene salvato solo come hash e, dopo 5 tentativi sbagliati, l'accesso resta bloccato per un po'.
- **Riordino:** dopo 10 minuti a schermo spento, il launcher torna alla Home e chiude le app che non si usano più.

### 💬 Telegram integrato
- Le chat di Telegram (private e di gruppo, con le foto se lo si desidera) compaiono accanto agli SMS; la persona anziana non ha bisogno dell'app Telegram.
- **Chiamate vocali e videochiamate** dentro il launcher, con una grande schermata di chiamata, anche sopra la schermata di blocco.
- **Risposta automatica** per i contatti preferiti, in vivavoce; le videochiamate a cui si risponde così iniziano con la fotocamera spenta.

### 🆘 Emergenza e sicurezza
- **Pulsante SOS:** dopo un conto alla rovescia, un SMS con la posizione GPS parte verso tutti i contatti SOS (tramite Telegram se non c'è una SIM o se l'SMS non parte). Poi i contatti vengono chiamati a turno finché qualcuno risponde. Per questo la modalità silenziosa e Non disturbare vengono disattivate.
- **L'aiuto deve arrivare:** se non è stato possibile inviare nulla, una schermata rossa lo dice chiaramente e propone un grande pulsante per il numero di emergenza (911 in Nord America e in gran parte dell'America Latina, 123 in Colombia, 133 in Cile, altrimenti 112).
- **Il rilevamento delle cadute** avvia la stessa catena SOS.
- **Allarme per chi assiste:** se anche il telefono di chi assiste usa questo launcher, un forte allarme a tutto schermo suona quando arriva un messaggio SOS da un numero conosciuto.

### 💊 Salute e attività
- **Promemoria dei farmaci con una foto** della pillola; i contatti SOS ricevono un SMS se una dose non viene confermata entro 5 minuti; le pillole rimaste vengono contate.
- **Contapassi** nella schermata Home, senza bisogno di uno smartwatch.

### 🌤️ Meteo con consigli
- Un semaforo (verde/arancione/rosso) dice se è sicuro uscire, con consigli su vestiti, giardino e raggi UV, per mattina, pomeriggio, sera e notte.

---

## 🎮 Aiuto a distanza dalla famiglia (SMS e Telegram)
I contatti SOS possono aiutare a distanza, anche senza internet, con brevi comandi che iniziano tutti con `#` (elenco completo in inglese: [COMMANDS.md](COMMANDS.md)):
- **Chiedere:** `#WAAR` (posizione), `#STATUS` (batteria, volume), `#AGENDA_VANDAAG`, `#ZOEK` (il telefono suona forte per farsi trovare) e altro. Funzionano senza PIN.
- **Modificare:** volume, Wi-Fi, dimensione del testo, sveglie, farmaci, un messaggio a tutto schermo, `#UPGRADE` (installa la versione più recente) e altro. Qui serve prima il PIN di chi assiste: `#1234 #VEILIG ON`.
- I comandi funzionano via **SMS** e come **messaggio Telegram** da un contatto SOS. Vengono accettati solo i contatti SOS, confrontando il numero di telefono completo.
- Funzionano anche i **nomi in inglese e in francese**: `#WHERE` / `#OÙ` per `#WAAR`, `#FIND` / `#TROUVER` per `#ZOEK`, `#1234 #SAFE ON` per `#1234 #VEILIG ON`, e così via (tabella in [COMMANDS.md](COMMANDS.md)); ci sono anche nomi in spagnolo: `#DÓNDE`, `#BUSCAR` (tabella in [COMMANDS_ES.md](COMMANDS_ES.md)).
- Le risposte arrivano nella **lingua del telefono della persona anziana**; i comandi sono gli stessi in tutte le lingue.
- La persona anziana riceve sempre una notifica quando qualcosa è stato modificato a distanza, e da chi.

---

## 🌍 Lingue
- **Russo (predefinito), olandese, inglese, francese, tedesco, turco, arabo, italiano e spagnolo**; la lingua si sceglie nella prima schermata della configurazione guidata (e si può cambiare in seguito nelle *Impostazioni*). L'arabo è mostrato da destra a sinistra.
- La traduzione italiana dell'app è di [studioimmaginario-ship-it](https://github.com/studioimmaginario-ship-it).
- Francese, tedesco, turco, arabo e spagnolo, come anche questo README in italiano, sono traduzioni assistite da una macchina; le correzioni di madrelingua sono benvenute, vedi [CONTRIBUTING_EN.md](CONTRIBUTING_EN.md).
- La ricerca delle località per il meteo e la voce di lettura seguono la lingua scelta.

---

## 🛡️ Privacy e autorizzazioni
Il launcher non ha un proprio server e non ci invia alcun dato. I messaggi passano direttamente via SMS o tramite Telegram; gli aggiornamenti arrivano da GitHub; il meteo da Open-Meteo. Dettagli (in inglese): [PRIVACY_EN.md](PRIVACY_EN.md).
- **SMS e telefono:** comandi a distanza, messaggi SOS e chiamate.
- **Posizione:** per l'SOS e `#WAAR`.
- **Fotocamera:** foto dei farmaci; videochiamate Telegram.
- **Microfono:** chiamate.
- **Attività fisica:** contapassi.
- **Modifica impostazioni di sistema** (facoltativo): chi aiuta regola la luminosità e la durata dello schermo.

---

## 🛠️ Dettagli tecnici
- Interfaccia in **Jetpack Compose**, database **Room**, **WorkManager** e servizi in primo piano per un funzionamento affidabile 24 ore su 24, MVVM.
- **Telegram:** TDLib (messaggi, segnalazione delle chiamate) e NTgCalls (audio e video WebRTC); vedi [TELEGRAM.md](TELEGRAM.md).
- **Testi:** `res/values*/` (l'olandese è la lingua predefinita delle risorse) in 9 lingue; il codice usa `i18n(R.string.key, args)`, che funziona anche nei servizi e nei receiver.
- **Requisiti:** `minSdk 26`, `compileSdk 37`, JDK 17; il wrapper Gradle è incluso.

### 🔧 Compilare dai sorgenti
```bash
# Serve JDK 17 (imposta JAVA_HOME)
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```
Per Telegram serve un tuo file `telegram.properties` (vedi [TELEGRAM.md](TELEGRAM.md)); senza, l'app si compila lo stesso e il pulsante Telegram è nascosto. Alcuni telefoni (per esempio Xiaomi senza SIM) bloccano `adb install`: copia l'APK sul telefono e aprilo con l'app File.

---

## 📸 Schermate
<p align="center">
  <img src="screenshots/screenshot_homescreenshot_home.jpeg" width="250" title="Schermata Home">
  <img src="screenshots/screenshot_sos.jpeg" width="250" title="SOS">
  <img src="screenshots/screenshot_medication.jpeg" width="250" title="Promemoria dei farmaci">
</p>
<p align="center">
  <img src="screenshots/screenshot_weather.jpeg" width="250" title="Meteo con consigli">
  <img src="screenshots/screenshot_phone.jpeg" width="250" title="Telefono">
  <img src="screenshots/screenshot_remote_support..jpeg" width="250" title="Aiuto a distanza">
</p>

---

## 📚 Altra documentazione
Le guide dettagliate sono disponibili in inglese, russo e olandese; la guida e i comandi anche in spagnolo: [DOCS_ADMIN_ES.md](DOCS_ADMIN_ES.md), [COMMANDS_ES.md](COMMANDS_ES.md).

| Documento | English | Русский | Nederlands |
|:---|:---|:---|:---|
| Guida per chi assiste | [DOCS_ADMIN.md](DOCS_ADMIN.md) | [DOCS_ADMIN_RU.md](DOCS_ADMIN_RU.md) | [DOCS_BEHEERDER_NL.md](DOCS_BEHEERDER_NL.md) |
| Comandi a distanza | [COMMANDS.md](COMMANDS.md) | [COMMANDS_RU.md](COMMANDS_RU.md) | [COMMANDS_NL.md](COMMANDS_NL.md) |
| Informativa sulla privacy | [PRIVACY_EN.md](PRIVACY_EN.md) | [PRIVACY_RU.md](PRIVACY_RU.md) | [PRIVACY.md](PRIVACY.md) |
| Contribuire | [CONTRIBUTING_EN.md](CONTRIBUTING_EN.md) | [CONTRIBUTING_RU.md](CONTRIBUTING_RU.md) | [CONTRIBUTING.md](CONTRIBUTING.md) |
| Codice di condotta | [CODE_OF_CONDUCT_EN.md](CODE_OF_CONDUCT_EN.md) | [CODE_OF_CONDUCT_RU.md](CODE_OF_CONDUCT_RU.md) | [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) |

## 🙏 Ringraziamenti
Senioren Launcher è stato creato da **Amine ([cma58](https://github.com/cma58))**; l'app originale è [cma58/senioren-launcher](https://github.com/cma58/senioren-launcher). La schermata Home, l'SOS e il rilevamento delle cadute, i promemoria dei farmaci, i consigli meteo e i primi comandi a distanza via SMS vengono da quel lavoro. Questo fork, curato da [Yury](https://github.com/yhurynovich), aggiunge le otto lingue, i messaggi e le chiamate Telegram, i comandi a distanza protetti da PIN e gli aggiornamenti automatici. Grazie, Amine!

## ❤️ Sostegno
Senioren Launcher è e resterà gratuito e open source. L'inclusione digitale delle persone anziane è un diritto, non un lusso.

[![Donate via PayPal](https://img.shields.io/badge/Donate-PayPal-blue.svg?style=for-the-badge&logo=paypal)](https://www.paypal.com/ncp/payment/U42MC9YY623QA)

---
*Fatto con amore per unire le generazioni e dare tranquillità.*
