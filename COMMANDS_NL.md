# 📟 Volledig Overzicht SMS-Commando's (v0.8.5)

**🌐 Taal:** [English](COMMANDS.md) · [Русский](COMMANDS_RU.md) · **Nederlands** · [Español](COMMANDS_ES.md)

Deze pagina bevat **alle** beschikbare commando's waarmee u de Senioren Launcher op afstand kunt beheren. 

---

## 🚀 Snelstart Stappenplan (Beheerder)

Om de telefoon van de senior op afstand te kunnen beheren, moeten de volgende stappen worden doorlopen:

1. **Stel uzelf in als SOS-contact:**
   - Open de app op de telefoon van de senior.
   - Tik op **"Contacten"**.
   - Tik op **"Nieuw"** (of selecteer een bestaand contact).
   - Voer uw naam en telefoonnummer in.
   - Tik op het **Sterretje (Favoriet)** naast de naam. De achtergrond van het contact wordt goudgeel. 
   - **Gefeliciteerd!** U bent nu een SOS-contact en mag commando's sturen.

2. **Geef de benodigde rechten:**
   - Ga op de telefoon van de senior naar **"Instellingen"** (tandwiel).
   - Tik op **"Systeem Rechten"**.
   - Zorg dat alle vinkjes op groen staan (✅), vooral **SMS** en **Locatie**.

3. **Stuur uw eerste commando:**
   - Pak uw eigen telefoon.
   - Stuur een SMS naar de senior met de tekst: `#STATUS`
   - Als alles goed is ingesteld, krijgt u binnen enkele seconden een SMS terug met de batterijstatus.

---

## 🔒 Beveiliging: de PIN

- Uw nummer moet **volledig** gelijk zijn aan het nummer van een SOS-contact. Heeft u een buitenlands nummer, sla het dan op de telefoon van de senior op in internationaal formaat (`+32 470 …`).
- **Commando's die iets wijzigen beginnen met de PIN van de beheerder**, bijvoorbeeld `#1234 #VEILIG AAN` of `#1234 #STIL AAN #VOLUME 8`. Dat is de PIN uit de installatiewizard (of later gewijzigd met `#1234 #PIN 5678`).
- **Commando's die alleen informatie opvragen of helpen de telefoon te vinden werken zonder PIN:** `#WAAR`, `#STATUS`, `#STAPPEN`, `#INFO_PLUS`, `#NETWERK`, `#PRIVACY`, `#LAATSTE_OPROEP`, `#AGENDA_VANDAAG`, `#WEKKERS_LIJST`, `#APP_LIJST`, `#HULP`, `#PING`, `#BEL_TERUG`, `#LAMP AAN/UIT`, `#KNIPPER`, `#ZOEK`, `#GELUID`. Het antwoord gaat altijd alleen naar uw eigen nummer.
- Is er nog nooit een PIN gekozen, dan worden commando's die iets wijzigen geweigerd tot er op de telefoon een PIN is ingesteld.
- Na 3 verkeerde PIN's worden commando's met PIN een uur lang geweigerd. Van één nummer worden maximaal 20 commandoberichten per uur aangenomen. Sms en Telegram worden apart geteld, dus vervalste sms'jes kunnen u niet buitensluiten op Telegram.
- De senior ziet een melding "Op afstand gewijzigd" met uw naam en de commando's. In de Berichten-app van de senior wordt de PIN, en ook een nieuwe PIN uit `#PIN`, vervangen door `****`.
- **Ook via Telegram:** stuur dezelfde commando's als Telegram-bericht naar de senior (een privéchat, geen groep). Het nummer van uw Telegram-account moet het nummer van een SOS-contact zijn; Telegram staat daarvoor in, dus het kan niet vervalst worden zoals een sms-afzender. Dezelfde PIN-regels; het antwoord komt in de chat, en uw commandobericht wordt aan de kant van de senior verwijderd (het kan de PIN bevatten). Commando's die meer dan 10 minuten te laat binnenkomen worden niet uitgevoerd. `#BEL_TERUG` via Telegram belt u terug via Telegram.
- `AAN`/`UIT` en `ON`/`OFF` werken allebei.
- Antwoorden komen in de taal die op de telefoon van de senior is ingesteld; de commando's zelf zijn in elke taal hetzelfde.
- **Senioren Launcher Nanny** (de app voor de mantelzorger) doet dit allemaal voor u: vul de PIN één keer in bij *Instellingen*, dan zet de app hem voor elk commando.

### Versleutelde opdrachten (Nanny-app)

Een sms kan onderweg gelezen worden en de afzender kan vervalst zijn. De Nanny-app kan opdrachten en antwoorden daarom versleutelen:

1. In de Nanny-app: *Instellingen* → **Opdrachten versleutelen** → *Versleutelen*. Het nummer van de senior en de PIN moeten ingevuld zijn. De telefoons wisselen vier korte berichten uit, twee per kant; houd de app zolang open.
2. Vergelijk voor de zekerheid de **code**: die staat daar en op de telefoon van de senior bij *Instellingen* → Systeem & beheer → *Versleutelde verbindingen met de Nanny*.

- Het werkt via sms en Telegram. De PIN blijft nodig en wordt gecontroleerd; hij zit in het versleutelde bericht.
- **Zelf getypte commando's blijven werken** zoals op deze pagina staat. Die zijn niet versleuteld.
- Versleutelde opdrachten hebben een eigen limiet (60 per uur), dus vervalste sms'jes kunnen ze niet blokkeren.
- Is een mantelzorger zijn telefoon kwijt? Verwijder dan de verbinding op de telefoon van de senior (zelfde plek) en verander de PIN.

---

## 🌐 Engelse en Franse namen

Vanaf versie 1.5 werkt elk commando ook onder een Engelse of Franse naam; de oorspronkelijke namen blijven werken, dus oudere handleidingen en de Nanny-app blijven goed. Accenten en hoofdletters maken niet uit (`#ou` werkt net zo goed als `#OÙ`). Alleen het commandowoord verandert: `ON`/`OFF`, getallen en tekst erna blijven hetzelfde. Voorbeeld: `#1234 #SAFE ON` is hetzelfde als `#1234 #VEILIG ON`. Na versie 1.6.0 zijn er ook Spaanse namen: zie [COMMANDS_ES.md](COMMANDS_ES.md).

| Origineel | English | Français |
|:---|:---|:---|
| `#WAAR` | `#WHERE`, `#LOCATION` | `#OÙ`, `#POSITION` |
| `#STATUS` | `#STATUS` | `#ÉTAT` |
| `#STAPPEN` | `#STEPS` | `#PAS` |
| `#INFO_PLUS` | `#INFO` | `#INFO` |
| `#NETWERK` | `#NETWORK` | `#RÉSEAU` |
| `#PRIVACY` | `#PRIVACY` | `#CONFIDENTIALITÉ` |
| `#LAATSTE_OPROEP` | `#LAST_CALL` | `#DERNIER_APPEL` |
| `#AGENDA_VANDAAG` | `#TODAY` | `#AUJOURD'HUI` |
| `#WEKKERS_LIJST` | `#ALARMS` | `#RÉVEILS` |
| `#APP_LIJST` | `#APPS` | `#APPLIS` |
| `#HULP` | `#HELP` | `#AIDE` |
| `#PING` | `#OK` | `#ÇAVA` |
| `#BEL_TERUG` | `#CALLBACK`, `#CALL_ME` | `#RAPPELER`, `#RAPPELLE_MOI` |
| `#LAMP` | `#LIGHT` | `#LAMPE` |
| `#LAMP_AUTO` | `#LIGHT_AUTO` | `#LAMPE_AUTO` |
| `#KNIPPER` | `#BLINK` | `#CLIGNOTER` |
| `#ZOEK` | `#FIND`, `#RING` | `#TROUVER`, `#SONNER` |
| `#GELUID` | `#LOUD` | `#FORT` |
| `#SPEAKER` | `#SPEAKER` | `#HAUT-PARLEUR` |
| `#STIL` | `#SILENT` | `#SILENCE` |
| `#UPGRADE` | `#UPGRADE`, `#UPDATE` | `#MISE_À_JOUR` |
| `#LETTER` | `#TEXT_SIZE` | `#TAILLE` |
| `#THEMA` | `#THEME` | `#THÈME` |
| `#VERWIJDER_CONTACT` | `#DELETE_CONTACT` | `#SUPPRIMER_CONTACT` |
| `#CONTACTEN` | `#CONTACTS` | `#LISTE_CONTACTS` |
| `#CONTACT_WIJZIG` | `#CHANGE_CONTACT` | `#MODIFIER_CONTACT` |
| `#CONTACT_WEG` | `#REMOVE_CONTACT` | `#RETIRER_CONTACT` |
| `#CONTACT_PLAATS` | `#MOVE_CONTACT` | `#DÉPLACER_CONTACT` |
| `#CONTACT_SOS` | `#SOS_CONTACT` | `#CONTACT_SOS` |
| `#CONTACT_FOTO` | `#CONTACT_PHOTO` | `#CONTACT_PHOTO` |
| `#WEKKER_WEG` | `#REMOVE_ALARM` | `#SUPPRIMER_RÉVEIL` |
| `#GEBLOKKEERD` | `#BLOCKED` | `#BLOQUÉS` |
| `#DEBLOKKEER` | `#UNBLOCK` | `#DÉBLOQUER` |
| `#NOTIFICATIES_WEG` | `#CLEAR_NOTIFICATIONS` | `#EFFACER_NOTIFICATIONS` |
| `#VEILIG` | `#SAFE`, `#ANTISCAM` | `#ANTIFRAUDE` |
| `#BLOKKEER` | `#BLOCK` | `#BLOQUER` |
| `#SCHERM_TIJD` | `#SCREEN_TIMEOUT` | `#DÉLAI_ÉCRAN` |
| `#SOS_NU` | `#SOS_NOW` | `#SOS_MAINTENANT` |
| `#SOS_STOP` | `#STOP_SOS` | `#ARRETER_SOS` |
| `#SOS_BALK` | `#SOS_BAR` | `#BARRE_SOS` |
| `#RESTART` | `#RESTART` | `#REDÉMARRER` |
| `#RADIO_STOP` | `#RADIO_STOP` | `#ARRÊT_RADIO` |
| `#OPEN` | `#OPEN` | `#OUVRIR` |
| `#WEKKER` | `#ALARM` | `#RÉVEIL` |
| `#MEDICIJN` | `#MEDICATION`, `#MEDS` | `#MÉDICAMENT` |
| `#VOORRAAD` | `#STOCK` | `#STOCK` |
| `#AGENDA` | `#EVENT` | `#RDV`, `#RENDEZ-VOUS` |
| `#BERICHT` | `#MESSAGE` | `#MESSAGE` |
| `#HELDER` | `#BRIGHTNESS` | `#LUMINOSITÉ` |
| `#VOLUME_VAST` | `#KEEP_VOLUME` | `#GARDER_VOLUME` |
| `#SLOT` | `#LOCK` | `#VERROU` |
| `#VAL` | `#FALL` | `#CHUTE` |
| `#ACCU` | `#BATTERY_SMS` | `#SMS_BATTERIE` |
| `#HOME_SLOT` | `#LOCK_HOME` | `#VERROU_ACCUEIL` |
| `#PIN` | `#PIN` | `#NIP` |

---

## 🛡️ 1. Veiligheid & Locatie
Cruciaal voor de directe veiligheid en hulpverlening.

| Commando | Uitleg & Voorbeeld |
|:---|:---|
| **`#WAAR`** | Vraagt de GPS-locatie op. U krijgt een Google Maps link terug. |
| **`#SOS_NU`** | Start direct de volledige noodprocedure (alle SOS-contacten worden gebeld). |
| **`#SOS_STOP`** | Stopt een SOS die bezig is: geen berichten en oproepen meer. Een oproep die nog overgaat, stopt; een gesprek gaat door. Iedereen die het alarm kreeg, leest wie het stopte, en de senior ziet het op het scherm. |
| **`#SOS_BALK [ON/OFF]`** | Toont of verbergt de rode SOS-balk onderaan het startscherm. Zolang hij verborgen is, blijft de 🆘-tegel op het startscherm. |
| **`#VAL [AAN/UIT] [10-120]`** | Zet valdetectie aan of uit, en bepaalt hoeveel seconden de senior heeft om na een val te antwoorden voordat het alarm afgaat. *Voorbeelden: `#VAL AAN`, `#VAL 45`, `#VAL AAN 45`* Het antwoord zegt ook wanneer het aan staat maar niet kan werken, bijvoorbeeld omdat de toestemming ontbreekt. |
| **`#ACCU AAN/UIT`** | De sms aan de SOS-contacten als de batterij onder 15% zakt. |
| **`#PING`** | Toont een grote melding: "ALLES GOED?" op het scherm. De senior kan op "Begrepen" tikken. |
| **`#BEL_TERUG`** | Laat de telefoon van de senior direct naar uw nummer bellen. |
| **`#SPEAKER`** | Forceert de luidspreker aan voor het eerstvolgende telefoongesprek. |
| **`#VEILIG AAN`** | Blokkeert alle oproepen van onbekende nummers (anti-scam). |
| **`#BLOKKEER [nr]`** | Blokkeert een specifiek nummer. *Voorbeeld: `#BLOKKEER 0612345678`* |

---

## ⚙️ 2. Systeem & Instellingen
Herstel instellingen of pas het toestel aan op afstand.

| Commando | Uitleg & Voorbeeld |
|:---|:---|
| **`#WIFI AAN/UIT`** | Schakelt WiFi in of uit. Android 10+ laat apps dat niet doen: het antwoord zegt dat dan. |
| **`#BT AAN/UIT`** | Schakelt Bluetooth in of uit (voor gehoorapparaten). Android 13+ laat apps dat niet doen: het antwoord zegt dat dan. |
| **`#STIL AAN/UIT`** | Schakelt de stille modus (Niet Storen) in of uit. |
| **`#VOLUME [0-10]`** | Zet het belvolume op een schaal van 0 tot 10. *Voorbeeld: `#VOLUME 8`* |
| **`#VOLUME_VAST AAN/UIT`** | Houdt het belvolume vast: lager zetten op de telefoon, of de telefoon op stil of trillen zetten, wordt na een seconde teruggedraaid. Houdt het niveau dat de telefoon nu heeft (vol volume als de beltoon uit staat); `#VOLUME n` verandert het. `#STIL AAN` en `#VOLUME 0` zetten de telefoon nog steeds bewust stil. Hetzelfde als *Instellingen* → Bellen → "Belvolume vasthouden". |
| **`#VOLUME_MEDIA [0-10]`** | Zet het volume voor muziek/radio. *Voorbeeld: `#VOLUME_MEDIA 5`* |
| **`#HELDER [1-10]`** | Past de schermhelderheid aan. Moet één keer op de telefoon worden toegestaan: *Instellingen* → **Geavanceerde Instellingen** → **Helderheid en schermtijd**. Automatische helderheid blijft zoals die is. *Voorbeeld: `#HELDER 10`* |
| **`#SCHERM_TIJD [min]`** | Hoe lang het scherm aan blijft (1, 2, 5 of MAX). Heeft dezelfde toestemming nodig als `#HELDER`. *Voorbeeld: `#SCHERM_TIJD 5`* |
| **`#RESTART`** | Herstart de Senioren Launcher app bij problemen. |
| **`#UPGRADE`** | Installeert de nieuwste launcherversie van GitHub (PIN nodig). Antwoordt meteen, en nog eens zodra hij geïnstalleerd is, als de senior op "Bijwerken" moet tikken, of als het mislukt. Wacht als er een gesprek of SOS bezig is. `#UPDATE_CHECK` doet hetzelfde. |

---

## 📱 3. Uiterlijk & Apps
Pas de interface aan de behoeften van de senior aan.

| Commando | Uitleg & Voorbeeld |
|:---|:---|
| **`#LETTER [1-5]`** | Verander de tekstgrootte. 1 is normaal, 5 is gigantisch. *Voorbeeld: `#LETTER 4`* |
| **`#THEMA [1-3]`** | 1: Klassiek, 2: Hoog Contrast (geel/zwart), 3: Licht thema. *Voorbeeld: `#THEMA 2`* |
| **`#SLOT AAN/UIT`** | Vergrendel de instellingenknop zodat de senior niets per ongeluk wijzigt. |
| **`#HOME_SLOT AAN/UIT`** | Vergrendelt of ontgrendelt het startscherm: zolang het vergrendeld is, kunnen er geen tegels bij, weg of van plaats. |
| **`#PIN [code]`** | Wijzig de toegangscode voor de instellingen. *Voorbeeld: `#1234 #PIN 5678` (eerst de oude PIN)* |
| **`#OPEN [naam]`** | Opent een app op de voorgrond. *Voorbeeld: `#OPEN Foto's`* |
| **`#NOTIFICATIES_WEG`** | Veegt alle verwarrende meldingen bovenin het scherm weg. |

---

## 💊 4. Gezondheid & Agenda
Beheer medicatie en afspraken op afstand.

| Commando | Uitleg & Voorbeeld |
|:---|:---|
| **`#MEDICIJN [tijd] [naam]`** | Voegt een medicijn-herinnering toe. *Voorbeeld: `#MEDICIJN 08:30 Aspirine`* |
| **`#VOORRAAD [naam] [aantal]`**| Werkt het aantal pillen bij. *Voorbeeld: `#VOORRAAD Aspirine 20`* |
| **`#AGENDA [datum] [tijd] [tekst]`** | Voegt een afspraak toe. *Voorbeeld: `#AGENDA 24-12 14:00 Tandarts`* |
| **`#WEKKER [tijd] [naam]`** | Stelt een wekker in. *Voorbeeld: `#WEKKER 07:30 Opstaan`* |
| **`#RADIO_STOP`** | Stopt direct de spelende radio. |

---

## 🔍 5. Diagnose & Overzichten
Krijg informatie over de status van de telefoon.

| Commando | Wat krijgt u terug? |
|:---|:---|
| **`#STATUS`** | Batterijpercentage, belvolume en of de telefoon op stil staat, mediavolume, helderheid (en of die op afstand te wijzigen is), tekstgrootte, en of valdetectie (en of die echt werkt), de batterij-sms en de vergrendeling van het startscherm aan staan. |
| **`#INFO_PLUS`** | Batterij, vrije opslagruimte, de Android-versie en de geïnstalleerde versie van de launcher (bijv. Senioren Launcher 1.6.0). |
| **`#PRIVACY`** | Wat er op de telefoon werkt: locatie, sms, Telegram en bellen. Meldt het als een toestemming ontbreekt of er geen simkaart is. |
| **`#LAATSTE_OPROEP`**| Wie heeft als laatste gebeld en was dit inkomend of gemist? |
| **`#AGENDA_VANDAAG`** | Een lijst met alle afspraken van vandaag. |
| **`#WEKKERS_LIJST`** | Overzicht van alle actieve wekkers en medicijn-tijden. |
| **`#APP_LIJST`** | Een lijst van de meest gebruikte apps op het toestel. |
| **`#NETWERK`** | Provider naam (bijv. KPN) en verbindingstype (4G/5G). |

---

## ✉️ 6. Berichten & Contacten
Beheer de contactenlijst op afstand.

| Commando | Uitleg & Voorbeeld |
|:---|:---|
| **`#BERICHT [tekst]`** | Toont een grote popup-melding op het scherm van de senior. *Voorbeeld: `#BERICHT Ik kom over 10 minuten!`* |
| **`#CONTACT [naam] [nr]`** | Voegt een nieuw contact toe aan de lijst. *Voorbeeld: `#CONTACT Jan 0611223344`* |
| **`#VERWIJDER_CONTACT [naam]`**| Verwijdert een contactpersoon. *Voorbeeld: `#VERWIJDER_CONTACT Jan`* |
| **`#CONTACTEN`** | Alle contacten, elk met een eigen nummer (ID), 🆘 bij wie de SOS krijgt en 📷 bij wie een foto heeft. Een lange lijst komt in meerdere berichten. |
| **`#CONTACT_WIJZIG [ID] [naam] [nr]`** | Wijzigt de naam en het nummer. *Voorbeeld: `#CONTACT_WIJZIG 12 Jan 0611223344`* |
| **`#CONTACT_WEG [ID]`** | Verwijdert het contact. *Voorbeeld: `#CONTACT_WEG 12`* |
| **`#CONTACT_PLAATS [ID] [1, 2, 3…]`** | Zet het contact op deze plaats in de lijst. In het scherm Telefoon staan mensen die vaak gebeld worden nog steeds bovenaan. *Voorbeeld: `#CONTACT_PLAATS 12 1`* |
| **`#CONTACT_SOS [ID] [AAN/UIT]`** | Kiest wie de SOS krijgt. Alleen versleuteld (Nanny-app) of via Telegram. *Voorbeeld: `#CONTACT_SOS 12 AAN`* |
| **`#CONTACT_FOTO [ID]`** | Als bijschrift bij een foto via Telegram: de foto van het contact. Met `UIT` erachter, ook per sms: haalt de foto weg. *Voorbeeld: `#1234 #CONTACT_FOTO 12`* |
| **`#WEKKER_WEG [ID]`** | Verwijdert een wekker; `#WEKKERS_LIJST` toont het ID achter elke wekker. |
| **`#GEBLOKKEERD`** | De geblokkeerde nummers. |
| **`#DEBLOKKEER [nr]`** | Laat een geblokkeerd nummer weer bellen. *Voorbeeld: `#DEBLOKKEER 0612345678`* |

Al deze commando's vragen de PIN, en zijn makkelijker in de Nanny-app: tabblad **Contacten**. **SOS-contacten zijn beschermd:** wie de SOS krijgt, mag ook commando's sturen. Iemand SOS-contact maken, of het nummer van een SOS-contact wijzigen, wordt daarom met een gewone sms geweigerd (een sms kan worden gelezen en de afzender nagemaakt). Het laatste SOS-contact kan niet worden verwijderd.

---

## 🔦 7. Zoeken & Licht

| Commando | Wat het doet |
|:---|:---|
| **`#ZOEK`** | De telefoon roept "Ik ben hier!" en trilt maximaal om hem terug te vinden. |
| **`#LAMP AAN/UIT`** | Zet de zaklamp aan of uit. |
| **`#KNIPPER`** | Laat de zaklamp 10 keer knipperen (visueel signaal). |

---

## 📬 Hulp nodig?
Stuur **`#HELP`** of **`#HULP`** naar de telefoon van de senior om de belangrijkste codes direct op uw eigen telefoon te ontvangen.
