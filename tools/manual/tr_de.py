# -*- coding: utf-8 -*-
S = [
'Flugsimulator mit aktiver Regelung für Amateurraketen (TVC und bewegliche Ruder)',  # 0
'BENUTZERHANDBUCH',
'Softwareversion 1.0.0 – Ausgabe des Handbuchs: Dezember 2026',
'Windows · macOS · Linux',
'Inhalt',
'1. Einführung',  # 5
'2. Installation und Start',
'3. Die Benutzeroberfläche im Überblick',
'4. Schnellstart',
'5. Rakete importieren',
'6. Motor auswählen',  # 10
'7. Aktuatoren konfigurieren',
'8. Umgebung und Simulation',
'9. Auto-Tuner und Stabilitätskriterien',
'10. Verstärkungen berechnen (Reiter Verstärkungen)',
'11. Flug simulieren und anzeigen (Reiter 3D-Flug)',  # 15
'12. Telemetrie auswerten',
'13. Bericht',
'14. Export zum Flugcomputer',
'15. Kommandozeile',
'16. Kommentierte Beispiele',  # 20
'17. Fehlerbehebung',
'18. Grenzen und Sicherheit',
'19. Glossar',
'Die Oberfläche ist auf Deutsch, Englisch, Französisch, Spanisch und Italienisch verfügbar (siehe Abschnitt 2.5). Die Bildschirmfotos in diesem Handbuch zeigen die deutsche Oberfläche; Bildschirmtexte werden genau so zitiert, wie sie angezeigt werden, z. B. ⟦ui.btn.tune⟧.',
'Hinweis',  # 25
'Wichtig',
'Tipp',
'RocketSim 6-DOF hilft Ihnen, die aktive Stabilisierung einer aerodynamisch instabilen Amateurrakete auszulegen – typischerweise einer Rakete ohne oder mit verkleinerten Flossen, die mit einem Langbrenner fliegt. Die Software beantwortet drei praktische Fragen:',
'**Welche Reglerverstärkungen soll mein Flugcomputer verwenden?** Die Software berechnet PID-Verstärkungen (Kp, Ki, Kd), die sich während des Flugs ändern (Gain-Scheduling), für einen schwenkbaren Motor (TVC) und/oder bewegliche Ruder.',
'**Fliegt die Rakete gerade, und bis wann?** Eine vollständige Simulation mit sechs Freiheitsgraden zeigt den Flug in 3D und bestimmt genau Zeitpunkt und Höhe, bei denen die Kontrolle verloren geht (typischerweise kurz nach Brennschluss, wenn die Rakete keine Flossen hat).',  # 30
'**Welche Gipfelhöhe ist zu erwarten?** Gipfelhöhe, Höchstgeschwindigkeit, Machzahl, Staudruck und Aktuatornutzung werden ausgegeben.',
'1.1 Typischer Ablauf',
'Rakete aus OpenRocket (.ork) oder RockSim (.rkt) importieren.',
'Einen Langbrenner auswählen (eingebaute Liste, .eng/.rse-Datei oder thrustcurve.org).',
'Die Hardware beschreiben: Kardan oder Ruder, maximaler Ausschlag, Servogeschwindigkeit und Latenz.',  # 35
'Verstärkungen berechnen, dann den Flug simulieren.',
'3D-Wiedergabe, Telemetrie und Bericht prüfen; anpassen und wiederholen.',
'Die Verstärkungstabelle in die Firmware des Flugcomputers exportieren (.h für Arduino/Teensy/ESP32 oder .json).',
'1.2 Die wichtigsten Begriffe in einer Minute',
'Begriff',  # 40
'Was das für Sie bedeutet',
'SP / DP',
'Schwerpunkt / Druckpunkt (Angriffspunkt der aerodynamischen Kräfte). Liegt der DP vor dem SP, ist die Rakete instabil und überschlägt sich ohne aktive Regelung.',
'Statische Stabilitätsreserve',
'(DP − SP) geteilt durch den Rumpfdurchmesser, in Kalibern. Positiv = von Natur aus stabil, negativ = instabil.',  # 45
'Thrust Vector Control: Der Motor sitzt auf einem Kardan und wird von Servos geschwenkt. Wirkt nur, solange der Motor brennt.',
'Bewegliche Ruder / Canards',
'Von Servos verstellte Flossen. Nur wirksam, wenn die Rakete schnell genug ist (die Wirkung wächst mit der Geschwindigkeit²); sie regeln auch das Rollen.',
'Gain-Scheduling',
'Schub, Masse, Trägheit und Geschwindigkeit ändern sich während des Flugs stark, daher werden die Verstärkungen als Tabelle über der Zeit (oder der Geschwindigkeit) angegeben.',  # 50
'Latenz',
'Verzögerung zwischen Messung und Servobewegung (typisch 10–30 ms). Sie ist die wichtigste Grenze dafür, wie aggressiv der Regler sein kann.',
'2.1 Windows – fertige ausführbare Datei',
'Wenn Sie eine paketierte Version erhalten haben, muss nichts weiter installiert werden: Java und JavaFX sind enthalten.',
'**Portabler Ordner**: `RocketSim` entpacken und `RocketSim.exe` doppelklicken. Der Ordner kann auf einen USB-Stick kopiert werden.',  # 55
'**Installationsprogramm**: `RocketSim-1.0.0.exe` ausführen und den Ordner wählen; ein Startmenüeintrag und eine Desktopverknüpfung werden angelegt.',
'`RocketSim-CLI.exe` (gleicher Ordner) ist die Kommandozeilenversion (siehe Abschnitt 15).',
'2.2 Die ausführbare Datei selbst erstellen',
'Im Projektordner, unter Windows mit einem JDK 17 oder neuer:',
'Statt JAVAFX_JMODS kann auch Maven im PATH liegen. Unter macOS/Linux oder zum Start aus den Quellen: `mvn -pl rocket-desktop javafx:run` oder `JAVAFX_LIB=/pfad/javafx-sdk/lib ./build.sh` und danach `build/run-desktop.sh`.',  # 60
'Verwenden Sie JavaFX-jmods, deren Version zu Ihrem JDK passt. Das Projekt ist für JavaFX 21 LTS mit JDK 17/21 ausgelegt. Ein neueres JavaFX (z. B. 27) benötigt ein neueres JDK, und die Option `--release` muss entsprechend erhöht werden.',
'2.3 Systemanforderungen',
'Element',
'Minimum',
'Empfohlen',  # 65
'Betriebssystem',
'Arbeitsspeicher',
'Grafik',
'OpenGL 2 / Direct3D 9 für die 3D-Ansicht',
'Jede aktuelle GPU',  # 70
'Bildschirm',
'Internet',
'Nicht erforderlich',
'Nur für Downloads von thrustcurve.org',
'2.4 Erster Start',  # 75
'Beim Start wird automatisch eine Demorakete geladen: Ø 54 mm ohne Flossen, 0,6 m lang, etwa 600 g, mit einem Langbrenner AeroTech F10. Sie ist absichtlich instabil (statische Stabilitätsreserve −3,9 Kaliber), damit Sie alle Funktionen sofort ausprobieren können.',
'2.5 Sprache der Oberfläche',
'Abbildung',
'Sprachauswahl oben im Konfigurationsbereich',
'Beim ersten Start verwendet RocketSim die Sprache Ihres Computers (Deutsch, Englisch, Französisch, Spanisch oder Italienisch; Englisch für jede andere Sprache). Zum Ändern öffnen Sie die Liste ⟦ui.language⟧ oben im Konfigurationsbereich und wählen eine Sprache oder ⟦ui.lang.auto⟧, um wieder der Systemsprache zu folgen.',  # 80
'Die Änderung wirkt sofort: Alle Einstellungen bleiben erhalten, bereits berechnete Verstärkungen und Simulationsergebnisse werden in der neuen Sprache neu berechnet (Bericht, Warnungen, Ereignisnamen).',
'Die Auswahl wird für den nächsten Start gespeichert. Während einer Berechnung ist die Auswahl gesperrt.',
'Dezimaltrennzeichen folgen der Sprache (0.57 auf Englisch, 0,57 auf Deutsch, Französisch, Spanisch und Italienisch). Eingabefelder akzeptieren „.“ und „,“. Exportierte Dateien (.h, .json, .csv) verwenden immer „.“.',
'Kommandozeile: `--lang en|fr|es|de|it` hinzufügen.',
'Hauptfenster (Reiter 3D-Flug während der Antriebsphase)',  # 85
'Bereich',
'Funktion',
'Konfigurationsbereich',
'Fünf einklappbare Abschnitte: Rakete, Motor, Aktuatoren, Umgebung, Auto-Tuner. Scrollen, um alle Felder zu erreichen.',
'Reiter',  # 90
'⟦ui.tab.3d⟧, ⟦ui.tab.telemetry⟧, ⟦ui.tab.gains⟧, ⟦ui.tab.report⟧.',
'3D-Ansicht',
'Die Rakete in der simulierten Lage, mit animiertem Kardan und Rudern. Ziehen zum Drehen, Mausrad zum Zoomen.',
'Zeit, Flugphase, Höhe, Vertikalgeschwindigkeit, Mach, Neigung, Anstellwinkel, Rollwinkel, Kardanwinkel, Schub, statische Reserve, aktuelle Verstärkungen.',
'Detailbereich',  # 95
'Alle Momentanwerte zum angezeigten Zeitpunkt.',
'Vektorlegende',
'Rot = Schub, Blau = aerodynamischer Auftrieb am DP, Grün = Luftgeschwindigkeit.',
'Wiedergabeleiste',
'Wiedergabe/Pause, Geschwindigkeit, Zeitschieber, Sprung zu Brennschluss / Instabilität. Steuert 3D-Ansicht und alle Diagramme gemeinsam.',  # 100
'Aktionsschaltflächen',
'⟦ui.btn.tune⟧, ⟦ui.btn.simulate⟧, Stopp und Export.',
'Statusleiste',
'Fortschrittsbalken und Ergebnis der letzten Aktion (z. B. Zeitpunkt der Instabilität und Gipfelhöhe).',
'Sprachauswahl',  # 105
'Sprache der Oberfläche (siehe Abschnitt 2.5).',
'4. Schnellstart (5 Minuten)',
'RocketSim starten: Die Demorakete und der Motor F10 sind bereits geladen.',
'Den Modus ⟦mode.TVC⟧ in Abschnitt 3 beibehalten.',
'Auf ⟦ui.btn.tune⟧ klicken. Nach etwa einer Sekunde ist der Reiter ⟦ui.tab.gains⟧ gefüllt.',  # 110
'Auf ⟦ui.btn.simulate⟧ klicken. Der Flug wird berechnet (5–15 s) und die Statusleiste zeigt das Ergebnis, z. B. „Stabilitätsverlust bei t = 7,970 s (z = 287,3 m) — Gipfelhöhe 359,3 m“.',
'In der Wiedergabeleiste ▶ drücken, um den Flug in 3D abzuspielen, oder auf ⟦ui.btn.toBurnout⟧ / ⟦ui.btn.toInstab⟧ klicken, um zu den Schlüsselmomenten zu springen.',
'⟦ui.tab.telemetry⟧ öffnen, um die Kurven auszuwerten, und die Verstärkungen dann mit ⟦ui.btn.exportH⟧ exportieren.',
'Nach jeder Parameteränderung Eingabe drücken oder das Feld verlassen: Die Raketenübersicht wird sofort aktualisiert. Verstärkungen und Simulation werden beim nächsten Klick auf die Schaltflächen neu berechnet.',
'Abschnitte 1 (Rakete) und 2 (Motor)',  # 115
'Im Abschnitt ⟦ui.sec.rocket⟧:',
'⟦ui.cfg.importRocket⟧ öffnet eine OpenRocket- (.ork) oder RockSim-Datei (.rkt). Gelesen werden Spitze, Rumpfrohre, Übergänge, Flossen (trapezförmig, elliptisch, frei), Innenrohre und Motorhalterung, Ringe, Schotte, Massen, Fallschirme, Fangleinen und Startröhrchen, mit Materialdichten und vorgegebenen Massen/Schwerpunkten.',
'⟦ui.cfg.demo⟧ lädt die Demorakete erneut.',
'Gibt die .ork-Datei einen Motor an (z. B. AeroTech F10), wird er automatisch ausgewählt, sofern verfügbar.',
'5.1 Die Raketenübersicht lesen',  # 120
'Zeile',
'Bedeutung',
'Gesamtlänge und Referenzdurchmesser (maximal).',
'Masse a → b',
'Startmasse → Masse nach Brennschluss (Treibstoff verbraucht).',  # 125
'SP a → b, DP',
'Schwerpunkt beim Start und bei Brennschluss sowie Druckpunkt (mm ab Spitze).',
'Statische Reserve in Kalibern. „⚠ INSTABIL“ bedeutet, dass der DP vor dem SP liegt.',
'Trägheitsmomente für Nicken/Gieren und Rollen: Sie bestimmen, wie schnell die Rakete reagiert.',
'TVC-Hebelarm',  # 130
'Abstand vom Kardandrehpunkt zum SP: je länger, desto größer die Steuerwirkung.',
'Vergleichen Sie Masse, SP und DP mit den Werten von OpenRocket oder RockSim. Eine große Abweichung deutet meist auf ein fehlendes Bauteil oder ein Dichte-/Einheitenproblem hin (vor allem bei RockSim-Dateien). Importwarnungen stehen im Reiter Bericht.',
'Der Abschnitt ⟦ui.sec.motor⟧ bietet drei Wege zur Motorauswahl. Die Schubkurve des gewählten Motors wird unter der Liste dargestellt.',
'Methode',
'Vorgehen',  # 135
'Bemerkung',
'Eingebaute Liste',
'Auswahlliste',
'AeroTech F10, G8ST, H13ST, I49N, Cesaroni Pro29/Pro38 Langbrenner. Mit „(ca.)“ gekennzeichnet: synthetische Kurven nur für erste Studien.',
'Lokale Datei',  # 140
'RASP (.eng, mehrere Motoren pro Datei möglich) oder RockSim (.rse, mit Massenkurve).',
'Einen Namen eingeben (F10, G8ST, H13…) und auf „thrustcurve.org“ klicken',
'Durchsucht die öffentliche Datenbank und lädt dann die offizielle zertifizierte Kurve des gewählten Motors herunter. Internet erforderlich.',
'Verwenden Sie immer eine offizielle Kurve (Datei oder thrustcurve.org), bevor Sie sich bei einem echten Flug auf die Verstärkungen verlassen. Die eingebauten Kurven haben nur realistische Größenordnungen.',
'Abschnitt 3 im Hybridmodus (TVC + Canards)',  # 145
'7.1 Regelungsmodi',
'Modus (am Bildschirm)',
'Regelt',
'Wann verwenden',
'Nichts',  # 150
'Referenzflug: zeigt, wie schnell die ungeregelte Rakete divergiert.',
'Nicken und Gieren während des Brennens',
'Raketen ohne Flossen. Keine Wirkung nach Brennschluss; das Rollen ist mit einem einzigen Motor nicht regelbar.',
'Nicken, Gieren und Rollen',
'Nur bei Geschwindigkeit wirksam; schwach direkt nach der Startschiene.',  # 155
'Alles',
'TVC bei niedriger Geschwindigkeit, die Ruder übernehmen nach Brennschluss und regeln das Rollen. Die robusteste Variante.',
'7.2 Kardanparameter (TVC)',
'Feld',
'Typischer Wert',  # 160
'Beschreibung',
'leer',
'Position des Kardandrehpunkts ab Spitze. Leer = Oberkante des Motors.',
'Mechanische Grenze jeder Achse.',
'Begrenzung der Stellgeschwindigkeit, bezogen auf den Motorwinkel.',  # 165
'Verzögerung durch IMU + Berechnung + PWM. Begrenzt die erreichbaren Verstärkungen stark.',
'Kleinsignalverhalten des Servos.',
'Montagefehler, zum Testen der Robustheit.',
'7.3 Parameter der beweglichen Ruder',
'Vier identische Flächen im Kreuz. Die Geometriefelder sind in Millimetern; die Position der Vorderkante wird ab der Spitze gemessen. Vor dem SP wirken sie als Canards (destabilisierend, aber wirksam); hinter dem SP als Heckruder (die zusätzlich passive Stabilität liefern). Das Vorzeichen wird automatisch berücksichtigt.',  # 170
'Axiale Position der Vorderkante an der Wurzel.',
'Wurzeltiefe, Spitzentiefe, Spannweite, Pfeilung',
'Wurzeltiefe, Spitzentiefe, Spannweite und Pfeilung einer Fläche.',
'Max. Ausschlag, Servogeschwindigkeit, Latenz',
'Gleiche Bedeutung wie beim Kardan.',  # 175
'Wird an der Position der Ruder zum Massenmodell addiert.',
'Ebene Platte, symmetrisches Profil oder Doppelkeil: ändert Auftriebswirkung und Widerstand.',
'Abschnitte Umgebung und Auto-Tuner',
'Standard',
'Mittlerer Wind in 10 m Höhe; nimmt mit der Höhe zu (Potenzgesetz 1/7).',  # 180
'Meteorologische Richtung (270 = Wind aus Westen).',
'Intensität der zufälligen Turbulenz (0,5–2 an böigen Tagen).',
'1-cos-Böe / Böenbeginn',
'Amplitude und Zeitpunkt einer seitlichen Böe: ein klassischer Robustheitstest.',
'Schienenlänge / Schienenneigung',  # 185
'Länge der Startschiene und Neigung gegenüber der Senkrechten.',
'Nickratenstörung beim Verlassen der Schiene.',
'Frequenz der Regelschleife des Flugcomputers (die Physik läuft immer mit 1 kHz).',
'Sensorrauschen, das den gemessenen Drehraten hinzugefügt wird.',
'Höhe des Startplatzes (Luftdichte).',  # 190
'Kleine fertigungsbedingte Asymmetrie, die eine Rakete ohne Flossen in Rotation versetzt.',
'Der Auto-Tuner berechnet zunächst eine nominale senkrechte Flugbahn und dann alle 0,1 s ein vereinfachtes Modell der Raketendrehung: einen Instabilitätsterm a (wie schnell die Rakete kippen würde), eine Steuerwirkung b (wie viel Winkelbeschleunigung ein Radiant Ausschlag erzeugt) und eine Dämpfung c. Für jeden Punkt werden Verstärkungen berechnet und gegen Latenz und Servodynamik geprüft, damit Phasen- und Amplitudenreserve ausreichend bleiben.',
'Wirkung',
'LQR (optimal, empfohlen) oder Polvorgabe (direkte Wahl der Dämpfung).',
'Kleiner = steifere Lageregelung, größere Ausschläge.',  # 195
'Kleiner = mehr Dämpfung.',
'Anteil von δmax für nominale Korrekturen; der Rest ist Reserve für Böen.',
'Nur Polvorgabe.',
'Robustheitsziel unter Berücksichtigung der Latenz.',
'Abstand der Punkte der Verstärkungstabelle.',  # 200
'aus',
'Tabelle nach Luftgeschwindigkeit statt nach Zeit indizieren.',
'Kriterien Neigung / Anstellwinkel / Drehrate',
'Schwellen, die den Stabilitätsverlust definieren (geprüft vor dem Gipfelpunkt). Die zuerst überschrittene liefert t_instabil und z_instabil.',
'Auf ⟦ui.btn.tune⟧ klicken. Der Reiter ⟦ui.tab.gains⟧ zeigt die Scheduling-Tabelle (oben) und zwei Diagramme (unten).',  # 205
'Verstärkungstabelle und Diagramme',
'Spalte',
'Zeit, Geschwindigkeit, Machzahl, Staudruck und Schub des Arbeitspunkts.',
'Iyy, Reserve',
'Nickträgheit und statische Reserve zu diesem Zeitpunkt.',  # 210
'Instabilität (a > 0 = kippt) und Steuerwirkung. Die Regelung ist garantiert, solange b × δmax deutlich größer ist als a × einige Grad.',
'PID-Verstärkungen für Nicken und Gieren (dimensionslose Verhältnisse: gleich, ob Winkel in Grad oder Radiant).',
'Kp Rollen, Kd Rollen',
'Rollverstärkungen (nur Ruder).',
'ωn, PR, AR, Totzeitreserve',  # 215
'Eigenfrequenz des geschlossenen Kreises, Phasenreserve, Amplitudenreserve und zusätzlich tolerierte Verzögerung.',
'⟦note.ok⟧, ⟦note.lowPm⟧, ⟦note.limitedAuthority⟧, ⟦note.tvcNoThrust⟧, ⟦note.noAuthority⟧…',
'Zeilenfarben: **rot** = an diesem Punkt keine garantierte Regelung; **orange** = regelbar, aber Phasenreserve unter 30° oder instabil mit Latenz. Eine Spitze von Kp ganz am Ende des Brennens ist normal: Der Schub fällt auf null, daher müssen die Verstärkungen steigen, um dieselbe Wirkung zu behalten.',
'Auf ⟦ui.btn.simulate⟧ klicken. Sind die Verstärkungen noch nicht berechnet, geschieht das zuerst. Die Rakete bewegt sich während der Berechnung live in der 3D-Ansicht; ⟦ui.btn.stop⟧ bricht ab.',
'11.1 Die 3D-Ansicht',  # 220
'Antriebsphase: Der Kardan hält die Rakete senkrecht',
'**Maus**: Ziehen dreht um die Rakete, Mausrad zoomt.',
'**Bodengitter**: raumfest; rote Achse = Osten, grüne Achse = Norden, gelbe Linie = Senkrechte (Sollwert).',
'**Pfeile**: Rot = Schub (endet an der Düse, neigt sich mit dem Kardan), Blau = aerodynamische Normalkraft am DP, Grün = Luftgeschwindigkeit, von der Spitze aus gezeichnet.',
'**Animierte Teile**: Der Motor dreht sich um seinen Drehpunkt; die beweglichen Ruder (cyan) um ihre Achse.',  # 225
'HUD-Ausschnitt',
'11.2 Wiedergabeleiste',
'Wiedergabeleiste und Statusleiste',
'Bedienelement',
'Aktion',  # 230
'Wiedergabe / Pause.',
'Wiedergabegeschwindigkeit relativ zur Echtzeit.',
'Schieberegler',
'Zu einem beliebigen Zeitpunkt ziehen: 3D-Ansicht, Detailbereich und Diagrammcursor folgen.',
'⟦ui.btn.toBurnout⟧ / ⟦ui.btn.toInstab⟧',  # 235
'Springt zum Brennschluss / zum erkannten Stabilitätsverlust.',
'Kurz nach dem Stabilitätsverlust (nur TVC, 0,6 s nach Brennschluss)',
'Auf diesem Bild ist der Motor aus (kein roter Pfeil); die aerodynamische Kraft (blau) greift vor dem SP an und bringt die Rakete zum Kippen. Der Anstellwinkel erreicht 30°, die HUD-Phase lautet ⟦phase.coast⟧.',
'Telemetrie-Dashboard (TVC-Flug)',
'Diagramm',  # 240
'Worauf achten',
'Höhe z(t)',
'Gipfelhöhe und Form der Flugbahn.',
'Vertikalgeschwindigkeit',
'Vertikal- und Luftgeschwindigkeit; ein plötzlicher Abfall von v_z nach Brennschluss zeigt ein Überschlagen an.',  # 245
'Mach und Staudruck',
'Die Wirkung der Ruder steigt mit q.',
'Nicken / Gieren vs Sollwert',
'Sollten nahe 0° bleiben, solange geregelt wird.',
'Rollen',  # 250
'Rollwinkel (±180°) und Rollrate. Ein Sägezahn bedeutet eine Dauerrotation (nur TVC).',
'Aktuatorbefehle',
'Soll- und Ist-Kardanwinkel, Ruder 1 und Grenzen ±δmax. Kurven an den Grenzen = Sättigung.',
'Dynamische statische Reserve',
'Verlauf der statischen Reserve, während sich SP und Mach ändern.',  # 255
'Anstellwinkel α und Neigung',
'Der deutlichste Indikator für den Kontrollverlust.',
'Senkrechte Linien: **gelb** = aktueller Wiedergabezeitpunkt; **grau gestrichelt** = Brennschluss und Gipfelpunkt; **rot gestrichelt** = Stabilitätsverlust. Alle Diagramme teilen dieselbe Zeitachse.',
'Textbericht',
'Der Reiter Bericht fasst als kopierbaren Text zusammen: die Flugergebnisse (Gipfelhöhe, max. Geschwindigkeit, Mach, max. q und Beschleunigung, Geschwindigkeit am Schienenende, Brennschluss, max. Neigung, TVC-Sättigung, t_instabil / z_instabil und Ursache, Flugdauer und Landeentfernung), alle Warnungen, die chronologische Ereignisliste, die Zusammenfassung des Auto-Tuners und die detaillierte Bauteilliste der Rakete mit den aerodynamischen Beiträgen.',  # 260
'Lesenswerte Warnungen: geringe Geschwindigkeit am Schienenende (typisch für Langbrenner), geschätzte Rolldrift im reinen TVC-Modus, begrenzte Wirkung, TVC-Sättigung, transsonische Näherung oberhalb von Mach 0,8.',
'Aktions- und Exportschaltflächen',
'Schaltfläche',
'Datei',
'Inhalt',  # 265
'C/C++-Header für Arduino, Teensy, ESP32, STM32: Verstärkungstabellen, Aktuatorgrenzen, Brenndauer und eine Inline-Interpolationsfunktion `gains_lookup()`.',
'Dieselben Daten plus lineares Modell und Reserven an jedem Punkt, für Skripte oder eigene Werkzeuge.',
'telemetrie.csv',
'Vollständige simulierte Telemetrie (100 Hz, Trennzeichen „;“) zum Vergleich mit echten Flugaufzeichnungen in einer Tabellenkalkulation.',
'14.1 Den Header in der Firmware verwenden',  # 270
'Regelgesetz je Achse: δ = Kp·e + Ki·∫e·dt − Kd·gyro, wobei e der zu korrigierende Winkel ist (Sollwert = senkrecht) und gyro die gemessene Drehrate derselben Achse. Beispiel:',
'Zeit seit dem Abheben',
'interpolierte Verstärkungen',
'kein Schub: Kardan in Neutralstellung',
'Ein vollständiger Beispiel-Sketch liegt in `examples/firmware/tvc_controller/tvc_controller.ino` (Anti-Windup, feste Schleifenfrequenz, Servosperre bei CTRL_OK = 0). Betreiben Sie den Flugcomputer mit derselben Schleifenfrequenz wie in der Simulation.',  # 275
'`RocketSim-CLI.exe` (oder `java -jar rocket-core.jar`) führt die ganze Kette ohne Fenster aus: Übersicht von Rakete und Motor, Verstärkungstabelle, Ereignisse, Flugergebnisse und Exporte. Praktisch für Serienstudien. Geben Sie in einer Windows-Konsole zuerst `chcp 65001` ein, damit Umlaute korrekt angezeigt werden.',
'Option',
'.ork oder .rkt (Standard: Demorakete)',
'Motorname (F10…) oder .eng/.rse-Datei',
'Listet die eingebauten Motoren auf',  # 280
'Ausgabesprache (Standard: Systemsprache)',
'Regelungsmodus',
'Kardan: Grad, °/s, Sekunden, Meter ab Spitze',
'Bewegliche Ruder (Meter, Grad)',
'Umgebung und Schleifenfrequenz',  # 285
'Tuning-Verfahren und Tabellenindex',
'Zusatzmassen, z. B. 0.05@0.12,0.02@0.4',
'Ausgabedateien',
'Demorakete (Ø 54 mm, ohne Flossen, 600 g), AeroTech F10, Wind 2 m/s, Standardeinstellungen.',
'Szenario',  # 290
'Ergebnis',
'Lehre',
'Passiv (ohne Regelung)',
'Stabilitätsverlust bei t = 1,5 s, z = 17 m; Gipfelhöhe nur 41 m.',
'Aktive Regelung ist zwingend.',  # 295
'Nur TVC',
'Neigung < 1,2° während des gesamten Brennens; Stabilitätsverlust bei t = 7,97 s, z = 287 m (0,57 s nach Brennschluss); Gipfelhöhe 359 m. Die Rakete rollt.',
'TVC allein kann die Freiflugphase nicht schützen.',
'Nur Canards (Ruder bei 160 mm)',
'Verloren bei t = 1,7 s, z = 18 m: Beim Verlassen der Schiene mit 7 m/s haben die Ruder fast keine Wirkung.',  # 300
'Ruder allein brauchen Geschwindigkeit (lange Schiene oder starker Motor).',
'Hybrid TVC + Canards',
'Stabiler Flug bis zum Gipfelpunkt (≈ 329 m), Rollen gehalten.',
'Die beste Kombination für Raketen ohne Flossen mit Langbrenner.',
'Hybridmodus nach Brennschluss: Die Canards (cyan) halten die Rakete senkrecht',  # 305
'Telemetrie im Hybridmodus: Lage bis zum Gipfelpunkt gehalten',
'16.1 Was tun bei Stabilitätsverlust',
'**Während des Brennens**: Latenz verringern, Schleifenfrequenz erhöhen, δmax erhöhen, Drehpunkt weiter nach hinten (längerer Hebelarm) oder Massen nach vorn verlegen (SP weiter vorn).',
'**Nach Brennschluss**: bewegliche Ruder hinzufügen (Hybridmodus), kleine feste Flossen anbringen oder das Bergungssystem vor dem vorhergesagten t_instabil auslösen.',
'**Sättigung**: Berühren die Aktuatorkurven ±δmax, ist die Rakete für die Hardware zu instabil – verringern Sie die Instabilität (SP nach vorn) statt der Verstärkungen.',  # 310
'Symptom',
'Ursache / Lösung',
'Die 3D-Ansicht ist schwarz oder leer',
'Grafiktreiber ohne 3D-Unterstützung. Treiber aktualisieren; in einer virtuellen Maschine die 3D-Beschleunigung aktivieren.',
'„Importfehler“ beim Öffnen einer Datei',  # 315
'Die Datei ist kein OpenRocket-/RockSim-Dokument oder beschädigt. Speichern Sie sie in OpenRocket erneut.',
'Masse oder SP weichen von OpenRocket ab',
'Prüfen Sie die Warnungen im Bericht (ignorierte Bauteile, unbekannter Radius). Verwenden Sie in OpenRocket Massenvorgaben für komplexe Teile.',
'„thrustcurve.org nicht erreichbar“',
'Kein Internet oder Proxy. Laden Sie die .eng-Datei mit einem Browser herunter und verwenden Sie ⟦ui.cfg.importMotor⟧.',  # 320
'Feld rot umrandet',
'Ungültige Zahl. Ziffern mit „.“ oder „,“ als Dezimaltrennzeichen verwenden.',
'Viele orangefarbene Zeilen im Reiter Verstärkungen',
'Latenz für diese Rakete zu hoch: Latenz verringern oder Schleifenfrequenz erhöhen.',
'Umlaute in RocketSim-CLI unleserlich',  # 325
'Vor dem Start `chcp 65001` in der Konsole eingeben.',
'Die eingebauten Motorkurven sind Näherungen; für echte Flüge offizielle Kurven verwenden.',
'Die transsonische und Überschall-Aerodynamik ist eine Näherung (Warnung oberhalb von Mach 0,8).',
'Mehrstufige Raketen und Booster werden als ein Körper simuliert; es gibt keine Stufentrennung.',
'Die Lageschätzung des Flugcomputers ist ideal (nur optionales Gyrorauschen und -drift); echte Fehler der Sensorfusion werden nicht simuliert.',  # 330
'Bei RockSim-Dateien Masse und SP nach dem Import prüfen (die Einheitenkonventionen unterscheiden sich je nach Version).',
'RocketSim ist ein Auslegungs- und Lernwerkzeug. Die Verstärkungen müssen auf dem Prüfstand (statische Kardantests, Hardware-in-the-Loop) und anschließend durch schrittweise Flüge validiert werden, unter Beachtung des Sicherheitskodex Ihres nationalen Raketenverbands und der örtlichen Vorschriften.',
'Begriff',
'Definition',
'6-FG',  # 335
'Sechs Freiheitsgrade: 3 Translationen + 3 Rotationen.',
'Gipfelpunkt',
'Höchster Punkt der Flugbahn.',
'Brennschluss',
'Ende des Motorschubs.',  # 340
'Kaliber',
'Längeneinheit gleich dem Rumpfdurchmesser.',
'Staudruck q',
'½ρV²; die aerodynamischen Kräfte sind proportional dazu.',
'Linear-quadratischer Regler: optimales Regelungsverfahren, aus dem die PID-Verstärkungen abgeleitet werden.',  # 345
'Phasenreserve',
'Robustheitsindikator; 40° oder mehr ist komfortabel.',
'Stellgeschwindigkeit (Slew Rate)',
'Maximale Winkelgeschwindigkeit eines Servos.',
'Tip-off',  # 350
'Drehstörung beim Verlassen der Startschiene.',
'Anstellwinkel α',
'Winkel zwischen Raketenachse und Luftgeschwindigkeit.',
'RocketSim 6-DOF – Benutzerhandbuch',
'Seite ',  # 355
]
