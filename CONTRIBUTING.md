# Bijdragen aan Senioren Launcher

**🌐 Taal:** [English](CONTRIBUTING_EN.md) · [Русский](CONTRIBUTING_RU.md) · **Nederlands**

Bedankt dat je wilt bijdragen!

## Hoe bij te dragen

### Bugs melden
Open een issue met het Bug Report template.

### Code bijdragen
1. Fork het project
2. Maak een feature branch vanaf `dev`: `git checkout -b feature/mijn-functie dev`
3. Commit: `git commit -m 'Voeg X toe'`
4. Push: `git push origin feature/mijn-functie`
5. Open een Pull Request **naar `dev`** (`main` krijgt alleen releases)

Elke Pull Request wordt automatisch gecontroleerd (GitHub Actions): de release-build moet bouwen en de unit-tests moeten slagen. Draai hetzelfde vóór je pusht: `./gradlew :app:assembleRelease :app:testDebugUnitTest`. De unit-tests bevatten ook schermtests (`app/src/test/.../ui`): die openen de echte schermen op een gesimuleerde kleine telefoon, zonder toestel, en bewaren schermafbeeldingen in `app/build/ui-shots`. Verander je een scherm, voeg dan een test toe of pas er een aan.

### De database wijzigen
De contacten, SOS-contacten, medicijnen en wekkers van de senior staan in een Room-database, en telefoons werken zichzelf bij. Een update mag die nooit kwijtraken, dus de app begint nooit opnieuw met een lege database. Wijzig je een entiteit in `data/model/` (een veld, een tabel, een index), doe dan alle drie in dezelfde wijziging:
1. verhoog `DB_VERSION` in `data/db/Migrations.kt`;
2. voeg aan `DB_MIGRATIONS` een `Migration` van de oude naar de nieuwe versie toe die de rijen behoudt (bijvoorbeeld `ALTER TABLE contacts ADD COLUMN x INTEGER NOT NULL DEFAULT 0`);
3. commit het nieuwe schemabestand dat de build in `app/schemas/` schrijft.

`DatabaseSchemaTest` en de controle van de Pull Request falen als er één ontbreekt. Test de update over een geïnstalleerde oudere versie (de gegevens moeten blijven), niet alleen op een schone installatie.

### Bouwen
- JDK 17 of nieuwer om Gradle te starten (stel `JAVA_HOME` in). Gradle zelf draait op JetBrains JDK 21 (`gradle/gradle-daemon-jvm.properties`) en downloadt die als hij ontbreekt.
- `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`).

### Vertalen
Zichtbare tekst staat in resourcebestanden, niet in de code.
1. Standaardtaal is Nederlands: alle `strings*.xml`-bestanden in `app/src/main/res/values/` (één bestand per functie, zoals `strings_sos.xml` of `strings_remote.xml`).
2. Russisch staat in `app/src/main/res/values-ru/` (zelfde bestandsnamen) en dient als voorbeeld.
3. Maak voor een nieuwe taal een map `values-XX` (XX = taalcode), kopieer alle `strings*.xml`-bestanden en vertaal alle strings. Behoud plaatshouders (`%1$s`, `%2$d`).
4. Voeg de taalcode toe aan `LocaleHelper.SUPPORTED` en aan de taallijst in `SettingsScreen.kt`.
5. Gebruik in code `i18n(R.string.sleutel, args)` in plaats van tekstliteralen.
6. Vertaal de SMS-commando's (`#WAAR`, `#PING`, ...) **niet**; dat is een protocol tussen de twee apps.
7. Test met de grootste tekstgrootte.

## Ontwerp Principes
1. **Simpel** — als oma het niet snapt, is het te complex
2. **Groot** — alles moet leesbaar zijn zonder leesbril
3. **Veilig** — geen actie mag "iets kapotmaken"
4. **Privé** — geen data verlaat het apparaat
