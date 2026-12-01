# -*- coding: utf-8 -*-
# Textes du moteur de calcul (rocket-core). Ordre : en, fr, es, de, it.
# Les motifs suivent la syntaxe String.format de Java (%s, %.2f, %d, %%).
T = {
# ---------------------------------------------------------------- modes / méthodes / profils
'mode.NONE': ('Passive (no control)', 'Passif (sans contrôle)', 'Pasivo (sin control)', 'Passiv (ohne Regelung)', 'Passivo (senza controllo)'),
'mode.TVC': ('TVC (gimballed motor)', 'TVC (cardan moteur)', 'TVC (motor con cardán)', 'TVC (schwenkbarer Motor)', 'TVC (motore cardanico)'),
'mode.FINS': ('Active fins (control fins / canards)', 'Ailerons actifs (gouvernes / canards)', 'Aletas activas (timones / canards)', 'Aktive Flossen (Ruder / Canards)', 'Alette attive (timoni / canard)'),
'mode.HYBRID': ('Hybrid TVC + fins', 'Hybride TVC + ailerons', 'Híbrido TVC + aletas', 'Hybrid TVC + Flossen', 'Ibrido TVC + alette'),
'method.LQR': ('LQR → equivalent PID', 'LQR → PID équivalent', 'LQR → PID equivalente', 'LQR → äquivalenter PID', 'LQR → PID equivalente'),
'method.POLE_PLACEMENT': ('Pole placement', 'Placement de pôles', 'Asignación de polos', 'Polvorgabe', 'Assegnazione dei poli'),
'profile.FLAT_PLATE': ('Flat plate', 'Plaque plane', 'Placa plana', 'Ebene Platte', 'Lastra piana'),
'profile.SYMMETRIC_AIRFOIL': ('Symmetric airfoil (NACA 00xx)', 'Profil symétrique (NACA 00xx)', 'Perfil simétrico (NACA 00xx)', 'Symmetrisches Profil (NACA 00xx)', 'Profilo simmetrico (NACA 00xx)'),
'profile.DOUBLE_WEDGE': ('Double wedge (supersonic)', 'Double dièdre (supersonique)', 'Doble cuña (supersónico)', 'Doppelkeil (Überschall)', 'Doppio cuneo (supersonico)'),
# ---------------------------------------------------------------- événements / phases
'event.IGNITION': ('Ignition', 'Allumage', 'Encendido', 'Zündung', 'Accensione'),
'event.LIFTOFF': ('Lift-off', 'Décollage', 'Despegue', 'Abheben', 'Decollo'),
'event.RAIL_EXIT': ('Rail exit', 'Sortie de rampe', 'Salida de la rampa', 'Schienenende', 'Uscita dalla rampa'),
'event.MAX_Q': ('Max dynamic pressure', 'Pression dynamique max', 'Presión dinámica máx.', 'Max. Staudruck', 'Pressione dinamica max'),
'event.BURNOUT': ('Motor burnout', 'Extinction moteur', 'Fin de combustión', 'Brennschluss', 'Spegnimento motore'),
'event.INSTABILITY': ('Loss of stability', 'Perte de stabilité', 'Pérdida de estabilidad', 'Stabilitätsverlust', 'Perdita di stabilità'),
'event.APOGEE': ('Apogee', 'Apogée', 'Apogeo', 'Gipfelpunkt', 'Apogeo'),
'event.GROUND_HIT': ('Ground impact', 'Impact sol', 'Impacto en el suelo', 'Bodenaufschlag', 'Impatto al suolo'),
'event.TIMEOUT': ('End of simulation', 'Fin de simulation', 'Fin de la simulación', 'Simulationsende', 'Fine della simulazione'),
'phase.ignition': ('Ignition', 'Allumage', 'Encendido', 'Zündung', 'Accensione'),
'phase.rail': ('Rail', 'Rampe', 'Rampa', 'Startschiene', 'Rampa'),
'phase.powered': ('Powered', 'Propulsé', 'Propulsado', 'Antrieb', 'Propulso'),
'phase.coast': ('Coast', 'Balistique', 'Balístico', 'Freiflug', 'Balistico'),
'phase.descent': ('Descent', 'Descente', 'Descenso', 'Abstieg', 'Discesa'),
# ---------------------------------------------------------------- composants
'type.nose': ('Nose cone', 'Ogive', 'Ojiva', 'Spitze', 'Ogiva'),
'type.tube': ('Body tube', 'Tube', 'Tubo', 'Rumpfrohr', 'Tubo'),
'type.transition': ('Transition', 'Transition', 'Transición', 'Übergang', 'Transizione'),
'type.fins': ('Fins', 'Ailerons', 'Aletas', 'Flossen', 'Alette'),
'type.centeringRing': ('Centering ring', 'Bague', 'Anillo centrador', 'Zentrierring', 'Anello di centraggio'),
'type.bulkhead': ('Bulkhead', 'Cloison', 'Mamparo', 'Schott', 'Paratia'),
'type.coupler': ('Coupler', 'Coupleur', 'Acoplador', 'Kupplung', 'Giunto'),
'type.engineBlock': ('Engine block', 'Butée moteur', 'Tope del motor', 'Motoranschlag', 'Fermo motore'),
'type.launchLug': ('Launch lug', 'Tube guidage', 'Guía de lanzamiento', 'Startröhrchen', 'Guida di lancio'),
'type.motorMount': ('Motor mount', 'Porte-moteur', 'Soporte del motor', 'Motorhalterung', 'Portamotore'),
'type.innerTube': ('Inner tube', 'Tube interne', 'Tubo interior', 'Innenrohr', 'Tubo interno'),
'kind.mass': ('Mass', 'Masse', 'Masa', 'Masse', 'Massa'),
'kind.parachute': ('Parachute', 'Parachute', 'Paracaídas', 'Fallschirm', 'Paracadute'),
'kind.streamer': ('Streamer', 'Banderole', 'Serpentina', 'Bremsband', 'Nastro'),
'kind.shockcord': ('Shock cord', 'Sangle', 'Cordón elástico', 'Fangleine', 'Cavo elastico'),
'kind.railbutton': ('Rail button', 'Patin rail', 'Botón de rail', 'Schienenknopf', 'Pattino rampa'),
'kind.avionics': ('Avionics', 'Avionique', 'Aviónica', 'Avionik', 'Avionica'),
'kind.battery': ('Battery', 'Batterie', 'Batería', 'Akku', 'Batteria'),
'kind.ballast': ('Ballast', 'Lest', 'Lastre', 'Ballast', 'Zavorra'),
'kind.tvc': ('TVC', 'TVC', 'TVC', 'TVC', 'TVC'),
'kind.actuators': ('Actuators', 'Actionneurs', 'Actuadores', 'Aktuatoren', 'Attuatori'),
'kind.addedmass': ('Added mass', 'Masse ajoutée', 'Masa añadida', 'Zusatzmasse', 'Massa aggiunta'),
'rocket.defaultName': ('Rocket', 'Fusée', 'Cohete', 'Rakete', 'Razzo'),
'rocket.describe': ('Rocket: %s  (L = %.3f m, ref Ø = %.1f mm, dry mass = %.1f g)', 'Fusée : %s  (L = %.3f m, Ø réf = %.1f mm, masse sèche = %.1f g)', 'Cohete: %s  (L = %.3f m, Ø ref = %.1f mm, masa en vacío = %.1f g)', 'Rakete: %s  (L = %.3f m, Ref.-Ø = %.1f mm, Leermasse = %.1f g)', 'Razzo: %s  (L = %.3f m, Ø rif = %.1f mm, massa a vuoto = %.1f g)'),
'vehicle.finMass': ('Control fins + servos', 'Gouvernes + servos', 'Timones + servos', 'Ruder + Servos', 'Timoni + servo'),
'aero.activeFins': ('Active fins', 'Gouvernes actives', 'Timones activos', 'Aktive Ruder', 'Timoni attivi'),
'aero.excluded': (' (excluded from passive lift)', ' (exclue de la portance passive)', ' (excluida de la sustentación pasiva)', ' (vom passiven Auftrieb ausgeschlossen)', ' (esclusa dalla portanza passiva)'),
'motor.approxSuffix': (' (approx.)', ' (approx.)', ' (aprox.)', ' (ca.)', ' (approx.)'),
'motor.approxCurve': (' [approximate curve]', ' [courbe approximative]', ' [curva aproximada]', ' [Näherungskurve]', ' [curva approssimata]'),
# ---------------------------------------------------------------- démo
'demo.rocket': ('TVC demo without fins (Ø54)', 'Démo TVC sans ailerons (Ø54)', 'Demo TVC sin aletas (Ø54)', 'TVC-Demo ohne Flossen (Ø54)', 'Demo TVC senza alette (Ø54)'),
'demo.nose': ('Tangent ogive', 'Ogive tangente', 'Ojiva tangente', 'Tangentenogive', 'Ogiva tangente'),
'demo.body': ('Main body tube', 'Tube principal', 'Tubo principal', 'Hauptrohr', 'Tubo principale'),
'demo.avionics': ('Flight computer + IMU', 'Ordinateur de vol + IMU', 'Ordenador de vuelo + IMU', 'Flugcomputer + IMU', 'Computer di volo + IMU'),
'demo.battery': ('2S LiPo battery', 'Batterie LiPo 2S', 'Batería LiPo 2S', '2S-LiPo-Akku', 'Batteria LiPo 2S'),
'demo.ballast': ('Nose ballast', "Lest d'ogive", 'Lastre de ojiva', 'Spitzenballast', "Zavorra nell'ogiva"),
'demo.chute': ('60 cm parachute + shock cord', 'Parachute 60 cm + sangle', 'Paracaídas 60 cm + cordón', '60-cm-Fallschirm + Leine', 'Paracadute 60 cm + cavo'),
'demo.tvcMount': ('TVC gimbal + 2 servos', 'Cardan TVC + 2 servos', 'Cardán TVC + 2 servos', 'TVC-Kardan + 2 Servos', 'Cardano TVC + 2 servo'),
'demo.mmt': ('29 mm motor mount', 'Porte-moteur 29 mm', 'Soporte de motor 29 mm', '29-mm-Motorhalterung', 'Portamotore 29 mm'),
# ---------------------------------------------------------------- erreurs
'err.noRocket': ('No rocket loaded', 'Aucune fusée chargée', 'Ningún cohete cargado', 'Keine Rakete geladen', 'Nessun razzo caricato'),
'err.noMotor': ('No motor selected', 'Aucun moteur sélectionné', 'Ningún motor seleccionado', 'Kein Motor ausgewählt', 'Nessun motore selezionato'),
'err.riccati': ('Riccati: insufficient convergence (residual %s)', 'Riccati : convergence insuffisante (résidu %s)', 'Riccati: convergencia insuficiente (residuo %s)', 'Riccati: unzureichende Konvergenz (Residuum %s)', 'Riccati: convergenza insufficiente (residuo %s)'),
'err.format': ('Unknown format (expected .ork or .rkt): %s', 'Format non reconnu (attendu .ork ou .rkt) : %s', 'Formato no reconocido (se esperaba .ork o .rkt): %s', 'Unbekanntes Format (.ork oder .rkt erwartet): %s', 'Formato non riconosciuto (atteso .ork o .rkt): %s'),
'err.thrustCurve': ('Invalid thrust curve for %s', 'Courbe de poussée invalide pour %s', 'Curva de empuje no válida para %s', 'Ungültige Schubkurve für %s', 'Curva di spinta non valida per %s'),
'err.noDownload': ('No downloadable data for %s', 'Aucune donnée téléchargeable pour %s', 'No hay datos descargables para %s', 'Keine herunterladbaren Daten für %s', 'Nessun dato scaricabile per %s'),
'err.emptyRasp': ('Empty RASP file for %s', 'Fichier RASP vide pour %s', 'Archivo RASP vacío para %s', 'Leere RASP-Datei für %s', 'File RASP vuoto per %s'),
'err.raspHeader': ('Invalid RASP header: %s', 'En-tête RASP invalide : %s', 'Encabezado RASP no válido: %s', 'Ungültiger RASP-Kopf: %s', 'Intestazione RASP non valida: %s'),
'err.noMotorIn': ('No usable motor in %s', 'Aucun moteur exploitable dans %s', 'Ningún motor utilizable en %s', 'Kein verwendbarer Motor in %s', 'Nessun motore utilizzabile in %s'),
'err.notOpenRocket': ('This file is not an OpenRocket document (root <%s>)', "Ce fichier n'est pas un document OpenRocket (racine <%s>)", 'Este archivo no es un documento OpenRocket (raíz <%s>)', 'Diese Datei ist kein OpenRocket-Dokument (Wurzel <%s>)', 'Questo file non è un documento OpenRocket (radice <%s>)'),
'err.noRocketElement': ('<rocket> element not found', 'Élément <rocket> introuvable', 'Elemento <rocket> no encontrado', 'Element <rocket> nicht gefunden', 'Elemento <rocket> non trovato'),
'err.noStructure': ('No structural component found', 'Aucun composant de structure trouvé', 'No se encontró ningún componente estructural', 'Kein Strukturbauteil gefunden', 'Nessun componente strutturale trovato'),
'err.emptyArchive': ('Empty .ork archive', 'Archive .ork vide', 'Archivo .ork vacío', 'Leeres .ork-Archiv', 'Archivio .ork vuoto'),
'err.notRockSim': ('RockSim document expected (root <RockSimDocument>)', 'Document RockSim attendu (racine <RockSimDocument>)', 'Se esperaba un documento RockSim (raíz <RockSimDocument>)', 'RockSim-Dokument erwartet (Wurzel <RockSimDocument>)', 'Atteso un documento RockSim (radice <RockSimDocument>)'),
'err.noRocketDesign': ('<RocketDesign> not found', '<RocketDesign> introuvable', '<RocketDesign> no encontrado', '<RocketDesign> nicht gefunden', '<RocketDesign> non trovato'),
# ---------------------------------------------------------------- avertissements d'import
'warn.podIgnored': ("Booster / pod '%s' ignored (not supported)", "Booster / pod '%s' ignoré (non supporté)", "Booster / pod '%s' ignorado (no compatible)", "Booster / Pod '%s' ignoriert (nicht unterstützt)", "Booster / pod '%s' ignorato (non supportato)"),
'warn.stages': ('%d stages found: simulated as a single body (no separation).', '%d étages détectés : simulés comme un seul corps (pas de séparation).', '%d etapas detectadas: simuladas como un solo cuerpo (sin separación).', '%d Stufen erkannt: als ein Körper simuliert (keine Trennung).', '%d stadi rilevati: simulati come un unico corpo (nessuna separazione).'),
'warn.tubeFins': ("Tube fins '%s' ignored (not supported)", "Ailerons tubulaires '%s' ignorés (non supportés)", "Aletas tubulares '%s' ignoradas (no compatibles)", "Röhrenflossen '%s' ignoriert (nicht unterstützt)", "Alette tubolari '%s' ignorate (non supportate)"),
'warn.asPointMass': ("Component '%s' imported as a point mass", "Composant '%s' importé comme masse ponctuelle", "Componente '%s' importado como masa puntual", "Bauteil '%s' als Punktmasse importiert", "Componente '%s' importato come massa puntiforme"),
'warn.componentIgnored': ("Component '%s' ignored", "Composant '%s' ignoré", "Componente '%s' ignorado", "Bauteil '%s' ignoriert", "Componente '%s' ignorato"),
'warn.radiusUnknown': ("Radius of '%s' undetermined: 12.5 mm used", "Rayon de '%s' indéterminé : 12,5 mm utilisés", "Radio de '%s' indeterminado: se usan 12,5 mm", "Radius von '%s' unbestimmt: 12,5 mm verwendet", "Raggio di '%s' indeterminato: usati 12,5 mm"),
'warn.customFin': ("Custom fin '%s' approximated by a trapezoid", "Aileron personnalisé '%s' approximé par un trapèze", "Aleta personalizada '%s' aproximada por un trapecio", "Benutzerdefinierte Flosse '%s' durch ein Trapez angenähert", "Aletta personalizzata '%s' approssimata da un trapezio"),
# ---------------------------------------------------------------- auto-tuner
'warn.tvcRoll': ('TVC only: at burnout (t = %.2f s) the estimated roll drift is %.0f° (rate %.0f°/s) because of asymmetries; roll cannot be controlled with a single gimballed motor. Add small fins, roll thrusters (cold gas) or switch to hybrid mode.',
  "TVC seul : au burnout (t = %.2f s), dérive de roulis estimée %.0f° (vitesse %.0f°/s) due aux asymétries ; le roulis n'est pas contrôlable avec un seul moteur à cardan. Ajoutez des micro-ailerons, des propulseurs de roulis (gaz froid) ou passez en mode hybride.",
  'Solo TVC: al final de la combustión (t = %.2f s) la deriva de alabeo estimada es de %.0f° (velocidad %.0f°/s) por las asimetrías; el alabeo no se puede controlar con un solo motor con cardán. Añada microaletas, propulsores de alabeo (gas frío) o pase al modo híbrido.',
  'Nur TVC: bei Brennschluss (t = %.2f s) beträgt die geschätzte Rolldrift %.0f° (Rate %.0f°/s) aufgrund von Asymmetrien; das Rollen ist mit einem einzigen Schwenkmotor nicht regelbar. Fügen Sie kleine Flossen oder Rolldüsen (Kaltgas) hinzu oder wechseln Sie in den Hybridmodus.',
  "Solo TVC: allo spegnimento (t = %.2f s) la deriva di rollio stimata è di %.0f° (velocità %.0f°/s) a causa delle asimmetrie; il rollio non è controllabile con un solo motore cardanico. Aggiungere micro-alette, propulsori di rollio (gas freddo) o passare alla modalità ibrida."),
'warn.tvcAfterBurnout': ('After motor burnout (t = %.2f s) the TVC has no authority left: a rocket without fins (CP ahead of CG) will diverge during the coast phase.',
  "Après l'extinction moteur (t = %.2f s) le TVC n'a plus d'autorité : une fusée sans ailerons (CP devant le CG) va diverger en phase balistique.",
  'Tras el fin de la combustión (t = %.2f s) el TVC ya no tiene autoridad: un cohete sin aletas (CP delante del CG) divergirá en la fase balística.',
  'Nach Brennschluss (t = %.2f s) hat der TVC keine Wirkung mehr: Eine Rakete ohne Flossen (DP vor dem SP) wird in der Freiflugphase divergieren.',
  "Dopo lo spegnimento del motore (t = %.2f s) il TVC non ha più autorità: un razzo senza alette (CP davanti al CG) divergerà nella fase balistica."),
'warn.passive': ('Passive mode: no gains computed, the simulation shows the natural behaviour.', 'Mode passif : aucun gain calculé, la simulation montre le comportement naturel.', 'Modo pasivo: no se calculan ganancias, la simulación muestra el comportamiento natural.', 'Passiver Modus: keine Verstärkungen berechnet, die Simulation zeigt das natürliche Verhalten.', 'Modalità passiva: nessun guadagno calcolato, la simulazione mostra il comportamento naturale.'),
'warn.unstableLatency': ('Some points remain unstable in closed loop with the configured latency: reduce the latency, increase the loop rate or the deflection.', 'Certains points restent instables en boucle fermée avec la latence configurée : réduisez la latence, augmentez la fréquence de boucle ou le débattement.', 'Algunos puntos siguen inestables en lazo cerrado con la latencia configurada: reduzca la latencia, aumente la frecuencia del bucle o la deflexión.', 'Einige Punkte bleiben im geschlossenen Regelkreis mit der eingestellten Latenz instabil: Latenz verringern, Regelfrequenz oder Ausschlag erhöhen.', 'Alcuni punti restano instabili ad anello chiuso con la latenza configurata: ridurre la latenza, aumentare la frequenza del ciclo o l’escursione.'),
'warn.minStaticMargin': ('Minimum static margin %.2f calibres: aerodynamically unstable rocket (active control is mandatory).', 'Marge statique minimale %.2f calibres : fusée aérodynamiquement instable (le contrôle actif est indispensable).', 'Margen estático mínimo %.2f calibres: cohete aerodinámicamente inestable (el control activo es imprescindible).', 'Minimale statische Stabilitätsreserve %.2f Kaliber: aerodynamisch instabile Rakete (aktive Regelung zwingend).', 'Margine statico minimo %.2f calibri: razzo aerodinamicamente instabile (il controllo attivo è indispensabile).'),
'warn.lowAuthority': ('Low authority at t = %.2f s (q = %.0f Pa): the maximum deflection only compensates %.1f° of angle of attack.', "Autorité faible à t = %.2f s (q = %.0f Pa) : le débattement maximal ne compense que %.1f° d'incidence.", 'Autoridad baja en t = %.2f s (q = %.0f Pa): la deflexión máxima solo compensa %.1f° de ángulo de ataque.', 'Geringe Wirkung bei t = %.2f s (q = %.0f Pa): Der Maximalausschlag gleicht nur %.1f° Anstellwinkel aus.', "Autorità bassa a t = %.2f s (q = %.0f Pa): l'escursione massima compensa solo %.1f° di incidenza."),
'note.passive': ('passive', 'passif', 'pasivo', 'passiv', 'passivo'),
'note.tvcNoThrust': ('TVC without thrust', 'TVC sans poussée', 'TVC sin empuje', 'TVC ohne Schub', 'TVC senza spinta'),
'note.noAuthority': ('insufficient authority', 'autorité insuffisante', 'autoridad insuficiente', 'unzureichende Wirkung', 'autorità insufficiente'),
'note.ok': ('OK', 'OK', 'OK', 'OK', 'OK'),
'note.lowPm': ('low phase margin', 'marge de phase faible', 'margen de fase bajo', 'geringe Phasenreserve', 'margine di fase basso'),
'note.unstableLatency': ('unstable (latency)', 'instable (latence)', 'inestable (latencia)', 'instabil (Latenz)', 'instabile (latenza)'),
'note.limitedAuthority': ('limited authority (%s)', 'autorité limitée (%s)', 'autoridad limitada (%s)', 'begrenzte Wirkung (%s)', 'autorità limitata (%s)'),
# ---------------------------------------------------------------- simulation
'sim.warn.lowRail': ('Low rail exit speed (%.1f m/s): typical of a long-burn motor, active control is then mandatory.', "Vitesse de sortie de rampe faible (%.1f m/s) : typique d'un moteur Long Burn, le contrôle actif est alors indispensable.", 'Velocidad de salida de rampa baja (%.1f m/s): típica de un motor de larga combustión, el control activo es entonces imprescindible.', 'Geringe Schienenendgeschwindigkeit (%.1f m/s): typisch für Langbrenner, aktive Regelung ist dann zwingend.', 'Velocità di uscita dalla rampa bassa (%.1f m/s): tipica di un motore a lunga combustione, il controllo attivo è quindi indispensabile.'),
'sim.cause.tilt': ('tilt %.1f° > %.0f°', 'inclinaison %.1f° > %.0f°', 'inclinación %.1f° > %.0f°', 'Neigung %.1f° > %.0f°', 'inclinazione %.1f° > %.0f°'),
'sim.cause.alpha': ('angle of attack %.1f° > %.0f°', 'incidence %.1f° > %.0f°', 'ángulo de ataque %.1f° > %.0f°', 'Anstellwinkel %.1f° > %.0f°', 'incidenza %.1f° > %.0f°'),
'sim.cause.rate': ('diverging angular rate %.0f°/s', 'vitesse angulaire %.0f°/s divergente', 'velocidad angular divergente %.0f°/s', 'divergierende Drehrate %.0f°/s', 'velocità angolare divergente %.0f°/s'),
'sim.cause.afterBurnout': (', %.2f s after burnout', ", %.2f s après l'extinction", ', %.2f s tras el fin de la combustión', ', %.2f s nach Brennschluss', ', %.2f s dopo lo spegnimento'),
'sim.cause.powered': (' (powered phase)', ' (phase propulsée)', ' (fase propulsada)', ' (Antriebsphase)', ' (fase propulsa)'),
'sim.warn.mach': ('Max Mach %.2f: the transonic model is approximate.', 'Mach max %.2f : le modèle transsonique est approximatif.', 'Mach máx. %.2f: el modelo transónico es aproximado.', 'Max. Mach %.2f: das transsonische Modell ist eine Näherung.', 'Mach max %.2f: il modello transonico è approssimato.'),
'sim.warn.tvcSat': ('TVC saturated %.0f %% of the powered time: increase the deflection or reduce the gains.', 'TVC saturé %.0f %% du temps propulsé : augmenter le débattement ou réduire les gains.', 'TVC saturado el %.0f %% del tiempo propulsado: aumente la deflexión o reduzca las ganancias.', 'TVC %.0f %% der Antriebszeit gesättigt: Ausschlag erhöhen oder Verstärkungen verringern.', 'TVC saturato per il %.0f %% del tempo propulso: aumentare l’escursione o ridurre i guadagni.'),
'sim.warn.divergence': ('Numerical divergence at t = %.3f s', 'Divergence numérique à t = %.3f s', 'Divergencia numérica en t = %.3f s', 'Numerische Divergenz bei t = %.3f s', 'Divergenza numerica a t = %.3f s'),
# ---------------------------------------------------------------- synthèse du vol
'summary.apogee': ('Apogee              : %.1f m at t = %.2f s', 'Apogée              : %.1f m à t = %.2f s', 'Apogeo              : %.1f m en t = %.2f s', 'Gipfelhöhe          : %.1f m bei t = %.2f s', 'Apogeo              : %.1f m a t = %.2f s'),
'summary.maxSpeed': ('Max speed           : %.1f m/s (Mach %.2f), max q = %.0f Pa, max a = %.1f g', 'Vitesse max         : %.1f m/s (Mach %.2f), q max = %.0f Pa, a max = %.1f g', 'Velocidad máx.      : %.1f m/s (Mach %.2f), q máx. = %.0f Pa, a máx. = %.1f g', 'Max. Geschwindigkeit: %.1f m/s (Mach %.2f), max. q = %.0f Pa, max. a = %.1f g', 'Velocità max        : %.1f m/s (Mach %.2f), q max = %.0f Pa, a max = %.1f g'),
'summary.railExit': ('Rail exit           : %.1f m/s', 'Sortie de rampe     : %.1f m/s', 'Salida de rampa     : %.1f m/s', 'Schienenende        : %.1f m/s', 'Uscita rampa        : %.1f m/s'),
'summary.burnout': ('Motor burnout       : t = %.2f s, z = %.1f m, V = %.1f m/s', 'Extinction moteur   : t = %.2f s, z = %.1f m, V = %.1f m/s', 'Fin de combustión   : t = %.2f s, z = %.1f m, V = %.1f m/s', 'Brennschluss        : t = %.2f s, z = %.1f m, V = %.1f m/s', 'Spegnimento motore  : t = %.2f s, z = %.1f m, V = %.1f m/s'),
'summary.tilt': ('Max tilt (powered)  : %.2f°, max TVC deflection: %.2f°, saturation: %.1f %%', 'Inclinaison max (propulsé) : %.2f°, braquage TVC max : %.2f°, saturation : %.1f %%', 'Inclinación máx. (propulsado): %.2f°, deflexión TVC máx.: %.2f°, saturación: %.1f %%', 'Max. Neigung (Antrieb): %.2f°, max. TVC-Ausschlag: %.2f°, Sättigung: %.1f %%', 'Inclinazione max (propulso): %.2f°, escursione TVC max: %.2f°, saturazione: %.1f %%'),
'summary.stable': ('Stability           : no loss of control detected before apogee', "Stabilité           : aucune perte de contrôle détectée avant l'apogée", 'Estabilidad         : no se detectó pérdida de control antes del apogeo', 'Stabilität          : kein Kontrollverlust vor dem Gipfelpunkt', "Stabilità           : nessuna perdita di controllo prima dell'apogeo"),
'summary.unstable': ('LOSS OF STABILITY   : t_unstable = %.3f s, z_unstable = %.1f m (%s)', 'PERTE DE STABILITÉ  : t_instable = %.3f s, z_instable = %.1f m (%s)', 'PÉRDIDA DE ESTABILIDAD: t_inestable = %.3f s, z_inestable = %.1f m (%s)', 'STABILITÄTSVERLUST  : t_instabil = %.3f s, z_instabil = %.1f m (%s)', 'PERDITA DI STABILITÀ: t_instabile = %.3f s, z_instabile = %.1f m (%s)'),
'summary.duration': ('Flight time         : %.1f s, landing distance: %.0f m', "Durée de vol        : %.1f s, distance d'impact : %.0f m", 'Duración del vuelo  : %.1f s, distancia de impacto: %.0f m', 'Flugdauer           : %.1f s, Landeentfernung: %.0f m', "Durata del volo     : %.1f s, distanza d'impatto: %.0f m"),
# ---------------------------------------------------------------- CLI
'cli.banner': ('RocketSim 6-DOF — TVC / active fin simulator', 'RocketSim 6-DOF — simulateur TVC / gouvernes actives', 'RocketSim 6-DOF — simulador TVC / timones activos', 'RocketSim 6-DOF — Simulator für TVC / aktive Ruder', 'RocketSim 6-DOF — simulatore TVC / timoni attivi'),
'cli.motor': ('Motor: %s', 'Moteur : %s', 'Motor: %s', 'Motor: %s', 'Motore: %s'),
'cli.approxMotor': ('Approximate built-in curve: import the official .eng file (thrustcurve.org) for a real flight.', 'Courbe embarquée approximative : importez le .eng officiel (thrustcurve.org) pour un vol réel.', 'Curva integrada aproximada: importe el .eng oficial (thrustcurve.org) para un vuelo real.', 'Eingebaute Näherungskurve: Importieren Sie für einen echten Flug die offizielle .eng-Datei (thrustcurve.org).', 'Curva integrata approssimata: importare il file .eng ufficiale (thrustcurve.org) per un volo reale.'),
'cli.mass': ('Mass      : %.1f g at lift-off, %.1f g after burnout', 'Masse     : %.1f g au décollage, %.1f g après combustion', 'Masa      : %.1f g al despegue, %.1f g tras la combustión', 'Masse     : %.1f g beim Start, %.1f g nach Brennschluss', 'Massa     : %.1f g al decollo, %.1f g dopo la combustione'),
'cli.cg': ('CG        : %.1f mm → %.1f mm from the nose tip', 'CG        : %.1f mm → %.1f mm depuis la pointe', 'CG        : %.1f mm → %.1f mm desde la punta', 'SP        : %.1f mm → %.1f mm ab Spitze', 'CG        : %.1f mm → %.1f mm dalla punta'),
'cli.cp': ('CP (M0.1) : %.1f mm from the nose tip', 'CP (M0.1) : %.1f mm depuis la pointe', 'CP (M0.1) : %.1f mm desde la punta', 'DP (M0.1) : %.1f mm ab Spitze', 'CP (M0.1) : %.1f mm dalla punta'),
'cli.margin': ('Static margin: %.2f → %.2f calibres%s', 'Marge statique : %.2f → %.2f calibres%s', 'Margen estático: %.2f → %.2f calibres%s', 'Statische Stabilitätsreserve: %.2f → %.2f Kaliber%s', 'Margine statico: %.2f → %.2f calibri%s'),
'cli.unstable': ('  (UNSTABLE: CP ahead of CG)', '  (INSTABLE : CP devant le CG)', '  (INESTABLE: CP delante del CG)', '  (INSTABIL: DP vor SP)', '  (INSTABILE: CP davanti al CG)'),
'cli.inertia': ('Inertia   : Ixx = %.3e, Iyy = Izz = %.3e kg.m² (lift-off)', 'Inerties  : Ixx = %.3e, Iyy = Izz = %.3e kg.m² (décollage)', 'Inercias  : Ixx = %.3e, Iyy = Izz = %.3e kg.m² (despegue)', 'Trägheit  : Ixx = %.3e, Iyy = Izz = %.3e kg.m² (Start)', 'Inerzie   : Ixx = %.3e, Iyy = Izz = %.3e kg.m² (decollo)'),
'cli.tvc': ('TVC       : pivot at %.1f mm, lever arm %.1f mm, ±%.1f°, %.0f°/s, latency %.0f ms', 'TVC       : pivot à %.1f mm, bras de levier %.1f mm, ±%.1f°, %.0f°/s, latence %.0f ms', 'TVC       : pivote a %.1f mm, brazo de palanca %.1f mm, ±%.1f°, %.0f°/s, latencia %.0f ms', 'TVC       : Drehpunkt bei %.1f mm, Hebelarm %.1f mm, ±%.1f°, %.0f°/s, Latenz %.0f ms', 'TVC       : perno a %.1f mm, braccio di leva %.1f mm, ±%.1f°, %.0f°/s, latenza %.0f ms'),
'cli.aero': ('Aerodynamic contributions (Barrowman):', 'Contributions aérodynamiques (Barrowman) :', 'Contribuciones aerodinámicas (Barrowman):', 'Aerodynamische Beiträge (Barrowman):', 'Contributi aerodinamici (Barrowman):'),
'cli.thrustCurve': ('Thrust curve:', 'Courbe de poussée :', 'Curva de empuje:', 'Schubkurve:', 'Curva di spinta:'),
'cli.gains': ('Gain synthesis (%s, mode %s):', 'Synthèse des gains (%s, mode %s) :', 'Síntesis de ganancias (%s, modo %s):', 'Verstärkungssynthese (%s, Modus %s):', 'Sintesi dei guadagni (%s, modalità %s):'),
'cli.gainsHeader': ('   t(s)   V(m/s)   q(Pa)    F(N)     a(1/s²)  b(1/s²)    Kp      Ki      Kd     PM(°)  note', '   t(s)   V(m/s)   q(Pa)    F(N)     a(1/s²)  b(1/s²)    Kp      Ki      Kd     MP(°)  note', '   t(s)   V(m/s)   q(Pa)    F(N)     a(1/s²)  b(1/s²)    Kp      Ki      Kd     MF(°)  nota', '   t(s)   V(m/s)   q(Pa)    F(N)     a(1/s²)  b(1/s²)    Kp      Ki      Kd     PR(°)  Notiz', '   t(s)   V(m/s)   q(Pa)    F(N)     a(1/s²)  b(1/s²)    Kp      Ki      Kd     MF(°)  nota'),
'cli.nominalApogee': ('Nominal apogee (vertical, 1-DOF): %.1f m at t = %.2f s', 'Apogée nominale (vertical, 1-DDL) : %.1f m à t = %.2f s', 'Apogeo nominal (vertical, 1 GDL): %.1f m en t = %.2f s', 'Nominale Gipfelhöhe (vertikal, 1 FG): %.1f m bei t = %.2f s', 'Apogeo nominale (verticale, 1 GDL): %.1f m a t = %.2f s'),
'cli.windowNone': ('Guaranteed control window: none', 'Fenêtre de contrôle garanti : aucune', 'Ventana de control garantizado: ninguna', 'Garantiertes Regelfenster: keines', 'Finestra di controllo garantito: nessuna'),
'cli.window': ('Guaranteed control window: %.2f s → %.2f s', 'Fenêtre de contrôle garanti : %.2f s → %.2f s', 'Ventana de control garantizado: %.2f s → %.2f s', 'Garantiertes Regelfenster: %.2f s → %.2f s', 'Finestra di controllo garantito: %.2f s → %.2f s'),
'cli.events': ('Events:', 'Événements :', 'Eventos:', 'Ereignisse:', 'Eventi:'),
'cli.written': ('→ written: %s', '→ écrit : %s', '→ escrito: %s', '→ geschrieben: %s', '→ scritto: %s'),
'cli.extraMass': ('CLI mass', 'Masse CLI', 'Masa CLI', 'CLI-Masse', 'Massa CLI'),
'cli.motorNotFound': ('Motor not found: %s (--list-motors)', 'Moteur introuvable : %s (--list-motors)', 'Motor no encontrado: %s (--list-motors)', 'Motor nicht gefunden: %s (--list-motors)', 'Motore non trovato: %s (--list-motors)'),
}

USAGE = {
'en': '''Usage: java -jar rocket-core.jar [options]
  --rocket <file.ork|.rkt>       rocket (default: finless TVC demo)
  --motor <name|file.eng|.rse>   motor (default: motor of the .ork or F10)
  --list-motors                  list the built-in database
  --mode TVC|FINS|HYBRID|NONE    control mode
  --lang en|fr|es|de|it          language (default: system language)
  --tvc-max <deg> --slew <deg/s> --latency <s> --pivot <m from nose tip>
  --fin-x <m> --fin-root <m> --fin-tip <m> --fin-span <m> --fin-max <deg>
  --wind <m/s> --turbulence <m/s> --rail <m> --rail-angle <deg> --rate <Hz>
  --tuner LQR|POLE  --by-velocity  --stop-apogee  --roll-asym <Cl0>  --tipoff <deg/s>
  --mass <kg>@<x m>[,<kg>@<x m>]  extra masses (ballast, avionics...)
  --export-h gains.h  --export-json gains.json  --csv telemetry.csv''',
'fr': '''Usage : java -jar rocket-core.jar [options]
  --rocket <fichier.ork|.rkt>    fusée (défaut : démo TVC sans ailerons)
  --motor <nom|fichier.eng|.rse> moteur (défaut : moteur du .ork ou F10)
  --list-motors                  liste la base embarquée
  --mode TVC|FINS|HYBRID|NONE    mode de contrôle
  --lang en|fr|es|de|it          langue (défaut : langue du système)
  --tvc-max <deg> --slew <deg/s> --latency <s> --pivot <m depuis la pointe>
  --fin-x <m> --fin-root <m> --fin-tip <m> --fin-span <m> --fin-max <deg>
  --wind <m/s> --turbulence <m/s> --rail <m> --rail-angle <deg> --rate <Hz>
  --tuner LQR|POLE  --by-velocity  --stop-apogee  --roll-asym <Cl0>  --tipoff <deg/s>
  --mass <kg>@<x m>[,<kg>@<x m>]  masses additionnelles (lest, avionique...)
  --export-h gains.h  --export-json gains.json  --csv telemetrie.csv''',
'es': '''Uso: java -jar rocket-core.jar [opciones]
  --rocket <archivo.ork|.rkt>    cohete (por defecto: demo TVC sin aletas)
  --motor <nombre|archivo.eng|.rse> motor (por defecto: motor del .ork o F10)
  --list-motors                  lista la base integrada
  --mode TVC|FINS|HYBRID|NONE    modo de control
  --lang en|fr|es|de|it          idioma (por defecto: idioma del sistema)
  --tvc-max <grados> --slew <grados/s> --latency <s> --pivot <m desde la punta>
  --fin-x <m> --fin-root <m> --fin-tip <m> --fin-span <m> --fin-max <grados>
  --wind <m/s> --turbulence <m/s> --rail <m> --rail-angle <grados> --rate <Hz>
  --tuner LQR|POLE  --by-velocity  --stop-apogee  --roll-asym <Cl0>  --tipoff <grados/s>
  --mass <kg>@<x m>[,<kg>@<x m>]  masas adicionales (lastre, aviónica...)
  --export-h gains.h  --export-json gains.json  --csv telemetria.csv''',
'de': '''Aufruf: java -jar rocket-core.jar [Optionen]
  --rocket <Datei.ork|.rkt>      Rakete (Standard: TVC-Demo ohne Flossen)
  --motor <Name|Datei.eng|.rse>  Motor (Standard: Motor aus der .ork oder F10)
  --list-motors                  integrierte Motordatenbank auflisten
  --mode TVC|FINS|HYBRID|NONE    Regelungsmodus
  --lang en|fr|es|de|it          Sprache (Standard: Systemsprache)
  --tvc-max <Grad> --slew <Grad/s> --latency <s> --pivot <m ab Spitze>
  --fin-x <m> --fin-root <m> --fin-tip <m> --fin-span <m> --fin-max <Grad>
  --wind <m/s> --turbulence <m/s> --rail <m> --rail-angle <Grad> --rate <Hz>
  --tuner LQR|POLE  --by-velocity  --stop-apogee  --roll-asym <Cl0>  --tipoff <Grad/s>
  --mass <kg>@<x m>[,<kg>@<x m>]  Zusatzmassen (Ballast, Avionik...)
  --export-h gains.h  --export-json gains.json  --csv telemetrie.csv''',
'it': '''Uso: java -jar rocket-core.jar [opzioni]
  --rocket <file.ork|.rkt>       razzo (predefinito: demo TVC senza alette)
  --motor <nome|file.eng|.rse>   motore (predefinito: motore del .ork o F10)
  --list-motors                  elenca il database integrato
  --mode TVC|FINS|HYBRID|NONE    modalità di controllo
  --lang en|fr|es|de|it          lingua (predefinita: lingua di sistema)
  --tvc-max <gradi> --slew <gradi/s> --latency <s> --pivot <m dalla punta>
  --fin-x <m> --fin-root <m> --fin-tip <m> --fin-span <m> --fin-max <gradi>
  --wind <m/s> --turbulence <m/s> --rail <m> --rail-angle <gradi> --rate <Hz>
  --tuner LQR|POLE  --by-velocity  --stop-apogee  --roll-asym <Cl0>  --tipoff <gradi/s>
  --mass <kg>@<x m>[,<kg>@<x m>]  masse aggiuntive (zavorra, avionica...)
  --export-h gains.h  --export-json gains.json  --csv telemetria.csv''',
}
