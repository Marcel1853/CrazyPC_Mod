# CrazyPC – Was Marcel testen soll

Zum Abhaken beim Spielen. Fällt etwas auf, einfach darunterschreiben oder Claude sagen; daraus wird ein Punkt in [TODO.md](TODO.md).

Stand: 2.1.2027, Version 0.2.0.

## Hologramme (nächstes Update)

- [ ] **Hologramm-Tisch und Hologramm-Beamer** neben einen Computer mit Grafikkarte stellen: Dreht sich der Würfel? Gefallen dir Aussehen und Lichtkegel?
- [ ] **Beamer** an Wand und Decke setzen: Passt die Richtung, passt der Abstand?
- [ ] **Beispiele** aus `examples/hologram` starten: Sonnensystem, Uhr, Messwerte
- [ ] **Blueprint:** Bausteine „Hologramm: Text“ und „Hologramm: Würfel“ ausprobieren
- [ ] **Ausstellung:** Stände „Hologramme“ und „Schmelzofen“ ganz hinten
- [ ] **Grafikkarte:** ohne Karte bleibt das Hologramm dunkel, das Fenster zeigt, wie viel belegt ist. Passen 100, 250 und 500 Teile, oder ist das zu knapp?

## Internet für Programme (nächstes Update)

- [ ] **Am PC:** `web` eintippen, danach `web example.com`. Kommt Text?
- [ ] **Beispiel „CrazyPC live“:** nach der Anleitung in `examples/web-live` starten. Klingt das Klavier im Spiel gut? Ist die Anleitung verständlich?
- [ ] **Einstellungen**, Seite „Eigene Anfragen“: Ist alles verständlich?
- [ ] **Zweiter Spieler:** darf er erst nach `/crazypc web add <Name>`? Läuft dein Internet-Programm weiter, wenn er an deinen PC geht, und kann er es wirklich nicht ändern?

## Züge (Beta, neu in 0.1.0)

- [ ] **Züge abschalten:** Einstellungen, Seite „Züge (Beta)“. Verschwindet alles, was verschwinden soll?
- [ ] **Aussehen wählen:** Lok oder Waggon in die Hand, Rechtsklick in die Luft öffnet das Fenster, Schleichen + Mausrad wechselt sofort. Passt die Bedienung?
- [ ] **Waggons:** hinter die Lok stellen, ankuppeln, Laderaum mit Rechtsklick. In den Personenwagen zu zweit einsteigen
- [ ] **Automatik-Lok:** auf ein Gleis mit zwei Bahnhofsschienen stellen. Fährt sie von allein, hält sie, dreht sie am Ende um? Gefallen Aussehen und Fenster?
- [ ] **Automatik-Lok programmieren:** am PC `edit disk/train.lua` schreiben, das Medium über „Programm öffnen“ in die Lok stecken, Start drücken, Logs ansehen
- [ ] **Lok mit Sitz:** Loren mit der Kupplung anhängen, mit W und S fahren. Passen Tempo, Bremsen und der mitgedrehte Blick in Kurven?
- [ ] **Bahnhof:** Belader und Entlader neben das Gleis stellen, Kistenlore davor halten lassen
- [ ] **Zugleitstelle und Fahrplan:** Zug im Fenster losschicken, danach mit `zug plan` am Computer
- [ ] **Strom:** Reicht der Akku? Lädt die Stromschiene unterwegs?
- [ ] **Tempo (neu in 0.2.0):** Stromschiene 22 km/h, Schnellfahrschiene 43 km/h. Passt beides, und passt der Übergang dazwischen?
- [ ] **Bahnübergang (neu in 0.2.0):** Sensorschienen oder Hebel anschließen, zwei Schranken gegenüber aufstellen. Gefallen Tempo, Glocke und Balkenlänge?
- [ ] **Fahrscheine (neu in 0.2.0):** Automat und Schranke mit Datenkabel an einen PC, Programm aus dem Handbuch übernehmen, mit einem zweiten Spieler kaufen und durchgehen. Gefallen Aussehen, Fenster und Tempo? Kommt der andere wirklich nicht an deine Einnahmen?
- [ ] **Nickel:** Findest du genug Nickelerz? Passen die Rezepte?
- [ ] **Ausstellung:** Stand „Elektrische Züge“ ganz hinten rechts

## Upgrades für Maschinen (nächstes Update)

- [ ] **Fenster:** Lasche rechts oben aufklappen, Upgrades einsetzen. Gefällt es, stört JEI nicht?
- [ ] **Reihen:** Fabrik-Upgrades ins Mahlwerk, verschiedene Erze gleichzeitig, Verteilen an und aus
- [ ] **Werte:** Passen Tempo, Strom und die Preise der Upgrades?
- [ ] **Durchgebrannte Teile:** ins Mahlwerk legen. Kommt genug heraus, aber nicht zu viel?

## Schmelzofen (nächstes Update)

- [ ] **Aufbauen:** Ofenkern unten vorn, dazu Wände und einen Anschluss. Springt er schön zusammen, auch zwei Öfen nebeneinander?
- [ ] **Stufe 1:** Kohle hinein, Brennstoff-Upgrades einsetzen. Passt der Verbrauch?
- [ ] **Stufe 2 und 3:** Passen Aufheizzeit, Strom und Tempo? Sind die Blöcke zu billig oder zu teuer?
- [ ] **Anschluss:** ganzes Leitungsbündel schleichend ansetzen, Ofen mit Hebel oder Computer schalten, Mini-PC in der Itemleitung
- [ ] **Fenster:** Verteilen, Ein und aus, Redstone-Knopf. Verständlich?
- [ ] **Abwärme:** Wärmegenerator neben den Ofen stellen. Bei Stufe 1 kommt etwas Strom heraus und es geht mehr Kohle weg. Passt die Menge?

## Redstoneleitung mit Mini-PC (neu in 0.2.0)

- [ ] **Einzeln schalten:** Mini-PC in den Anschluss der Redstoneleitung, Netzwerkkabel mit in den Block. Am PC `peripheral.find("redstone_conduit").pulse("crafter_1")`. Löst nur dieser eine aus? Ist das Fenster verständlich?

## Baupläne (neu in 0.2.0)

- [ ] **Drucken:** App-Stick herstellen, `.litematic` oder `.schem` in den Bauplan-Ordner legen, am Computer auswählen und drucken
- [ ] **Hologramm:** Bauplan in die Hand, verschieben, drehen, mit Rechtsklick festsetzen. Passt die Bedienung?
- [ ] **Abspeichern:** eigenes Bauwerk mit Blaupausenpapier über zwei Ecken aufnehmen
- [ ] **Roboter:** Bauplan einstecken, `roboter neu bau`, Kiste mit Material davor. Ist er langsam genug, dass sich ein eigenes Programm lohnt?
- [ ] **Troll-Baupläne:** liegen im Datenbunker. Sind sie lustig, und findet man sie oft genug?
- [ ] **Ausstellung:** Stand „Roboter und GPS“, rechts neben dem Eingang

## Technik-Rüstung (neu in 0.2.0)

- [ ] **Titan suchen:** ganz tief unten, mit Diamantspitzhacke. Ist es selten genug, aber nicht zum Verzweifeln?
- [ ] **Preis:** Netherit-Rüstung, Panzerplatten und Technik. Zu billig, zu teuer?
- [ ] **Tragen und laden:** Aussehen, Balken, Ladestation. Reicht der Akku lange genug?
- [ ] **Module:** alle einmal einstecken (Rechtsklick im Inventar) und Tasten belegen. Ist Tempo zu schnell, Sprung zu hoch, Schild zu stark?
- [ ] **Fliegen:** Elytra in die Brustplatte, gleiten, Raketen. Gefallen die ausgeklappten Flügel?
- [ ] **Erz-Sensor:** mit echter GPS-Bodenstation. Passen Reichweite und Farben?
- [ ] **Lager-Verbindung:** Lager von weit weg öffnen
- [ ] **Programme:** die vier Beispiel-NVMes aus dem Kreativ-Inventar, danach ein eigenes `suit.lua`
- [x] **Zu zweit, Gesichter:** 1.1.2027 mit dem Test-Account angesehen, geht und gefällt
- [ ] **Zu zweit:** Sieht der andere Visier und Flügel richtig?

## Maschinen der Mod Create (neu in 0.2.0, nur Minecraft 1.21.1)

- [ ] Computer neben Rotationsgeschwindigkeitsregler: `peripheral.find("create_motor").setSpeed(64)` stellt ihn um
- [ ] Filter einer Schleuse per Lua oder Blueprint setzen und leeren
- [ ] Nixie-Röhren und Anzeigetafel zeigen Text vom Computer
- [ ] Zug mit Lokführer: `peripheral.find("create_station").sendTrain("Ziel")` schickt ihn los
- [ ] Wikiseite „Maschinen (Mod Create)“ verständlich?

## Fehlerkorrekturen (neu in 0.2.0)

- [ ] **Windows:** im Editor `{` mit AltGr+7 tippen. Die Zeile darf dabei nicht auskommentiert werden
- [ ] **Blueprint mit zwei Zeitgebern:** einer mit „Warten“ darin. Laufen beide dauerhaft weiter?
- [ ] **Fehler deines Bekannten:** Tritt er noch auf? Wenn ja, bitte Programm oder Fehlermeldung schicken

## Neu in 0.0.4, allein testbar

- [ ] **Roboter:** am PC `edit disk/robot.lua` schreiben, das Medium in den Roboter stecken, laden und Start drücken. Laufen die Logs mit, auch mit einem zweiten Tab (`robot.tab`)? Gefallen Bewegung, Fenster und Gesichter? Eigenes Gesicht aus dem Handbuch ausprobieren, Spitzhacke links oder rechts einstecken
- [ ] **Roboter bei der Arbeit:** Spitzhacke einstecken und mit `robot.dig()` graben, mit `robot.place()` setzen, mit `robot.put()` und `robot.take()` eine Kiste füllen und leeren. Schlägt das Werkzeug sichtbar aus, siehst du die Risse, nutzt es sich ab? Mit einem Schwert auch `robot.attack()` an einem Tier oder Monster ausprobieren
- [x] **Roboter fernsteuern:** Medium ins Laufwerk, `roboter neu funk`, Medium und Funkmodul in den Roboter, Start. Am PC mit Funkgerät `roboter steuern` und `roboter status`, auch vom Tablet. Ist die Steuerung angenehm? Mit GPS-Station auch den Standort ansehen
- [x] **Roboter, fertige Programme:** `roboter neu tunnel` und `roboter neu baum` mit einer Kiste hinter dem Roboter. Dazu Sensor-Modul (`robot.scan`), Chunk-Loader-Modul auf einer langen Fahrt und die Rezepte der Module
- [ ] **Roboter mit Blueprint:** Bausteine „Roboter: …“ und „Funk: …“, Plan als `robot` auf dem Medium speichern. Fehlt ein Baustein?
- [ ] **Einstellungen:** kleiner viereckiger CrazyPC-Knopf im Hauptmenü und im Pausemenü. Sitzt er mit deinen anderen Mods gut? Fehlt eine Einstellung?
- [ ] **GPS-Station:** im Handbuch auf „GPS-Bodenstation“ gehen, Hologramm hinstellen und nachbauen. Ist alles verständlich? Passen Größe, Strom und Rezepte?
- [ ] **Stromschiene:** Lässt sie sich jetzt gut setzen? Einfach die Säule oder den Mast anklicken
- [ ] **GPS ohne Reichweitengrenze:** weit weg und im Nether ausprobieren, dort braucht es eine eigene Station
- [x] **GPS senden:** Station mit Datenkabel an einen PC, Funkmast daneben, `gps senden`. Kommt die Position am Tablet, an anderen PCs und am Roboter an? Ist das Programm verständlich?
- [ ] **Geklonte Türme:** Mit `/clone` kopieren und ans Datenkabel hängen. Zählt der Computer jede Station?
- [ ] **Anschlussblock:** Gefällt das neue Aussehen? Leitungen an verschiedenen Seiten ausprobieren
- [ ] **Netz-ID:** Verbinden sich deine vorhandenen Funkgeräte noch? Fenster am Gerät über „Netz-ID“
- [ ] **Tastatur am Kabel:** Netzwerkkabel vom Computer zur Tastatur, weit weg vom PC tippen
- [ ] **Funktastatur:** Schleichen + Rechtsklick auf den Computer, dann vom Sofa aus spielen. Reichen 32 Blöcke, gefällt das Aussehen?
- [ ] **Maus im Tippmodus:** auf dem großen Bildschirm klicken, ziehen und scrollen, zum Beispiel in der Malwand
- [ ] **Alt im Tippmodus:** kurz frei bewegen, nochmal Alt tippt weiter. Ist Alt die richtige Taste?
- [ ] **Tippmodus** der Tastatur in 26.3: Kommen Buchstaben und Umlaute an?

## Neu in 0.0.3, allein testbar

- [ ] **Modpack:** mit dem ganzen Pack auf den Server gehen, Quests zu CrazyPC ansehen
- [ ] **Mikrofon und Mikrofonständer:** Aussehen und Klang über die Boxen. Allein geht es mit „Sprecher hört sich selbst“
- [ ] **Ton** (Einstellungen, Seite „Ton“): Ist die Musik jetzt laut genug? Passen Bass und Höhen?
- [ ] **Boxen:** Bewegen sich die Membranen je nach Box passend? Reicht die Sichtweite von 64 Blöcken? Gefallen die zehn neuen Boxen?
- [ ] **Erweiterungsblock:** Karten einstecken, Computer neu starten, Aussehen beurteilen
- [ ] **Lieder vom eigenen PC:** am Radio über den Knopf „PC“ und am Computer
- [ ] **Item-Pipe:** jede Kiste mit eigenem Mini-PC und Netzwerkkabel. Ist das verständlich?

## Zu zweit

- [ ] Einstellungen: Ein Mitspieler ohne Betreiberrechte sieht die Serverseiten, kann dort aber nichts ändern
- [ ] Netz-ID: Eure Funkgeräte bleiben getrennt, mit derselben ID verbinden sie sich
- [ ] Sicherheitsblock, Stufen: „Alle anderen“ auf Hören stellen. Der andere hört deine Sendung an seinem Radio, kommt aber nicht an den Computer. Danach Ansehen und Bedienen probieren
- [ ] Sicherheitskarte: Der andere bindet sie mit Schleichen + Rechtsklick an sich, du legst sie in den Sicherheitsblock. Kommt er hinein, und nach dem Herausnehmen nicht mehr?
- [ ] Fremder Computer: Der andere stellt seinen PC an dein geschütztes Netz. Bleibt das Kabel getrennt?
- [ ] Mikrofon: Einer spricht hinein, der andere steht weit weg an einer Box
- [ ] Telefon: zwei Spieler reden über Simple Voice Chat miteinander (27.12.2026: Anruf geht, am Handy fehlt der Ton, weil Simple Voice Chat dort nicht vollständig lädt; noch einmal mit zwei PCs testen)
- [ ] Telefon, Pegelanzeige: Schlagen die beiden Balken aus, wenn du oder der andere spricht?
- [ ] Beide am selben Computer; Sicherheitsblock und private Funkbrücke
- [ ] Monitore, Touch, Musik, Funk und Blueprint-Programme kommen bei beiden gleich an, auch wenn einer später dazukommt, mit und ohne Simple Voice Chat

## Ohne Kreativmodus

- [ ] Schwierigkeit: Mahlwerk, Presse, Montageautomat und die Rezepte einmal normal durchspielen
- [ ] Gibt es genug Zinn, Silber und Gummibäume?

## Aussehen und Bedienung

- [ ] Leitungen, Leitungs-Items, Item-Pipe, Schraubenschlüssel und Anschlussfenster
- [ ] Farbadapter, Switch und Router mit Strom, neue Namen
- [ ] Eisenbahn: Weiche, Gleismelder, Halteschiene und Signal, auch mit dem neuen Lorenverhalten (Experiment)
- [ ] Erfolge: Reiter, Reihenfolge und Symbole (Taste L)
- [ ] Radio: mitten im Lied dazukommen
