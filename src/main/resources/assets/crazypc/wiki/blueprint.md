# Blueprint-Editor
Programmieren, ohne eine Zeile zu tippen: Im Blueprint-Editor legst du Bausteine auf eine Fläche und verbindest sie mit Linien.

## So geht es
1. **Rechtsklick** oder **Leertaste** auf die Fläche öffnet die Bausteinliste – Ereignisse, Logik, Mathe, Redstone, Monitor und mehr.
2. Zieh mit der Maus von Pin zu Pin, um Bausteine zu verbinden. Weiße Pins legen die Reihenfolge fest, farbige Pins tragen Werte.
3. **Speichern** macht aus deinem Plan eine Datei `<name>.lua`. Die startest du im Terminal einfach mit ihrem Namen.

## Linien schön verlegen
- **Doppelklick auf eine Linie** setzt einen Knickpunkt. Du kannst ihn gleich ziehen, und so viele setzen, wie du willst.
- Nah an der Höhe oder Spalte des Nachbarpunkts rastet er ein, dann wird die Linie gerade.
- **Rechtsklick** auf den Punkt entfernt ihn wieder.

## Navigieren
- Das Mausrad zoomt.
- Mit gedrückter rechter oder mittlerer Maustaste schiebst du die Ansicht.
- Die Minikarte unten zeigt dir, wo du gerade bist.

## Oberfläche und Musik
In der Kategorie **Oberfläche** gibt es Knopf, Schalter, Drehregler, Schieber, Liste, Eingabefeld, Beschriftung und Balken – dieselben wie in [ui](ui).
1. Leg den Baustein auf die Fläche und gib ihm einen **Namen**, dazu Spalte und Zeile auf dem Bildschirm.
2. Sein Ausgang („Geklickt“, „Geändert“ …) läuft los, wenn ihn jemand bedient.
3. „Text ändern“, „Wert setzen“ und „Baustein lesen“ greifen über den Namen darauf zu.

**Fenster:** Der Baustein „Fenster“ macht ein verschiebbares Fenster. Trage bei einem Knopf oder Regler unter „Im Fenster“ den Namen des Fensters ein, dann liegt er darin. „Zeigen / Verstecken“ öffnet und schließt es, „Geschlossen“ läuft weiter, wenn es zugeht.

„Oberfläche: Bildschirm“ schickt alles auf einen erweiterten [Monitor](monitor). Beispiel: Drehregler → „Musik: Klang“ mit „Bass“, und fertig ist der Bassregler.

> Tipp: Der Reiter „Lua“ zeigt den Code, den dein Plan erzeugt. So lernst du ganz nebenbei [Lua](lua).
