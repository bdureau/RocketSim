# -*- coding: utf-8 -*-
S = [
'Simulatore di volo a controllo attivo per razzi amatoriali (TVC e timoni mobili)',  # 0
'MANUALE UTENTE',
'Versione del software 1.0.0 – Edizione del manuale: dicembre 2026',
'Windows · macOS · Linux',
'Indice',
'1. Introduzione',  # 5
'2. Installazione e avvio',
"3. L'interfaccia in sintesi",
'4. Avvio rapido',
'5. Importare il razzo',
'6. Scegliere il motore',  # 10
'7. Configurare gli attuatori',
'8. Ambiente e simulazione',
'9. Auto-tuner e criteri di stabilità',
'10. Calcolare i guadagni (scheda Guadagni)',
'11. Simulare e visualizzare il volo (scheda Volo 3D)',  # 15
'12. Analizzare la telemetria',
'13. Rapporto',
'14. Esportare verso il computer di volo',
'15. Riga di comando',
'16. Esempi commentati',  # 20
'17. Risoluzione dei problemi',
'18. Limiti e sicurezza',
'19. Glossario',
"L'interfaccia è disponibile in italiano, inglese, francese, spagnolo e tedesco (vedere la sezione 2.5). Le schermate di questo manuale mostrano l'interfaccia in italiano e le diciture sono citate esattamente come appaiono sullo schermo, per esempio ⟦ui.btn.tune⟧.",
'Nota',  # 25
'Importante',
'Suggerimento',
"RocketSim 6-DOF aiuta a progettare la stabilizzazione attiva di un razzo amatoriale aerodinamicamente instabile, tipicamente un razzo senza alette o con alette ridotte, spinto da un motore a lunga combustione. Risponde a tre domande pratiche:",
'**Quali guadagni deve usare il mio computer di volo?** Il software calcola guadagni PID (Kp, Ki, Kd) che variano durante il volo (gain scheduling) per un motore cardanico (TVC) e/o timoni mobili.',
"**Il razzo volerà dritto, e fino a quando?** Una simulazione completa a sei gradi di libertà mostra il volo in 3D e determina l'istante e la quota esatti in cui si perde il controllo (tipicamente subito dopo lo spegnimento del motore se il razzo non ha alette).",  # 30
"**Quale apogeo aspettarsi?** Vengono indicati apogeo, velocità massima, numero di Mach, pressione dinamica e utilizzo degli attuatori.",
'1.1 Flusso di lavoro tipico',
'Importare il razzo da OpenRocket (.ork) o RockSim (.rkt).',
'Scegliere un motore a lunga combustione (elenco integrato, file .eng/.rse o thrustcurve.org).',
"Descrivere l'hardware: cardano o timoni, escursione massima, velocità e latenza dei servo.",  # 35
'Calcolare i guadagni, poi simulare il volo.',
'Esaminare la riproduzione 3D, la telemetria e il rapporto; regolare e ripetere.',
'Esportare la tabella dei guadagni nel firmware del computer di volo (.h per Arduino/Teensy/ESP32, oppure .json).',
'1.2 I concetti chiave in un minuto',
'Concetto',  # 40
'Che cosa significa per voi',
'CG / CP',
"Centro di gravità / centro di pressione (dove agiscono le forze aerodinamiche). Se il CP è davanti al CG il razzo è instabile e si ribalta senza controllo attivo.",
'Margine statico',
'(CP − CG) diviso per il diametro del corpo, in calibri. Positivo = stabile per natura, negativo = instabile.',  # 45
'Thrust Vector Control: il motore è montato su un cardano e orientato da servo. Agisce solo mentre il motore brucia.',
'Timoni mobili / canard',
'Alette orientate da servo. Efficaci solo se il razzo è abbastanza veloce (l\'effetto cresce con la velocità²); controllano anche il rollio.',
'Gain scheduling',
'Spinta, massa, inerzia e velocità cambiano molto durante il volo, quindi i guadagni sono forniti come tabella in funzione del tempo (o della velocità).',  # 50
'Latenza',
"Ritardo tra la misura e il movimento del servo (10–30 ms tipicamente). È il limite principale all'aggressività del regolatore.",
'2.1 Windows – eseguibile pronto all\'uso',
'Se avete ricevuto una versione pacchettizzata non serve installare altro: Java e JavaFX sono inclusi.',
'**Cartella portatile**: decomprimere `RocketSim` e fare doppio clic su `RocketSim.exe`. La cartella può essere copiata su una chiavetta USB.',  # 55
"**Programma di installazione**: eseguire `RocketSim-1.0.0.exe` e scegliere la cartella; vengono creati una voce nel menu Start e un collegamento sul desktop.",
'`RocketSim-CLI.exe` (stessa cartella) è la versione a riga di comando (vedere la sezione 15).',
"2.2 Creare l'eseguibile da soli",
'Dalla cartella del progetto, su Windows con un JDK 17 o successivo:',
'Al posto di JAVAFX_JMODS si può avere Maven nel PATH. Su macOS/Linux, o per avviare dai sorgenti: `mvn -pl rocket-desktop javafx:run`, oppure `JAVAFX_LIB=/percorso/javafx-sdk/lib ./build.sh` e poi `build/run-desktop.sh`.',  # 60
"Usate jmods JavaFX la cui versione corrisponda al vostro JDK. Il progetto è pensato per JavaFX 21 LTS con JDK 17/21. Un JavaFX più recente (es. 27) richiede un JDK più recente e l'opzione `--release` va aumentata di conseguenza.",
'2.3 Requisiti di sistema',
'Elemento',
'Minimo',
'Consigliato',  # 65
'Sistema operativo',
'Memoria',
'Grafica',
'OpenGL 2 / Direct3D 9 per la vista 3D',
'Qualsiasi GPU recente',  # 70
'Schermo',
'Internet',
'Non necessario',
'Solo per i download da thrustcurve.org',
'2.4 Primo avvio',  # 75
"All'avvio viene caricato automaticamente un razzo dimostrativo: Ø 54 mm senza alette, lungo 0,6 m, circa 600 g, con un motore AeroTech F10 a lunga combustione. È volutamente instabile (margine statico −3,9 calibri) per poter provare subito tutte le funzioni.",
"2.5 Lingua dell'interfaccia",
'Figura',
'Selettore della lingua in cima al pannello di configurazione',
"Al primo avvio RocketSim usa la lingua del computer (italiano, inglese, francese, spagnolo o tedesco; inglese per qualsiasi altra lingua). Per cambiarla, aprire l'elenco ⟦ui.language⟧ in cima al pannello di configurazione e scegliere una lingua, oppure ⟦ui.lang.auto⟧ per seguire di nuovo la lingua di sistema.",  # 80
'Il cambio è immediato: tutte le impostazioni vengono conservate, e i guadagni e i risultati già calcolati vengono ricalcolati nella nuova lingua (rapporto, avvisi, nomi degli eventi).',
"La scelta viene memorizzata per l'avvio successivo. Il selettore non è disponibile durante un calcolo.",
'I separatori decimali seguono la lingua (0.57 in inglese, 0,57 in italiano, francese, spagnolo e tedesco). I campi di immissione accettano sia «.» sia «,». I file esportati (.h, .json, .csv) usano sempre «.».',
'Riga di comando: aggiungere `--lang en|fr|es|de|it`.',
'Finestra principale (scheda Volo 3D durante la fase propulsa)',  # 85
'Zona',
'Funzione',
'Pannello di configurazione',
'Cinque sezioni comprimibili: razzo, motore, attuatori, ambiente, auto-tuner. Scorrere per raggiungere tutti i campi.',
'Schede',  # 90
'⟦ui.tab.3d⟧, ⟦ui.tab.telemetry⟧, ⟦ui.tab.gains⟧, ⟦ui.tab.report⟧.',
'Vista 3D',
'Il razzo orientato come nella simulazione, con cardano e timoni animati. Trascinare per ruotare, rotella del mouse per lo zoom.',
"Tempo, fase di volo, quota, velocità verticale, Mach, inclinazione, incidenza, rollio, angoli del cardano, spinta, margine statico, guadagni correnti.",
'Pannello dei dettagli',  # 95
"Tutti i valori istantanei all'istante visualizzato.",
'Legenda dei vettori',
'Rosso = spinta, blu = portanza aerodinamica al CP, verde = velocità dell\'aria.',
'Barra di riproduzione',
'Riproduci/pausa, velocità, cursore temporale, salto allo spegnimento / all\'instabilità. Comanda insieme la vista 3D e tutti i grafici.',  # 100
'Pulsanti di azione',
'⟦ui.btn.tune⟧, ⟦ui.btn.simulate⟧, arresto ed esportazioni.',
'Barra di stato',
"Barra di avanzamento e risultato dell'ultima azione (es. istante di instabilità e apogeo).",
'Selettore della lingua',  # 105
"Lingua dell'interfaccia (vedere la sezione 2.5).",
'4. Avvio rapido (5 minuti)',
'Avviare RocketSim: il razzo dimostrativo e il motore F10 sono già caricati.',
'Lasciare la modalità ⟦mode.TVC⟧ nella sezione 3.',
'Fare clic su ⟦ui.btn.tune⟧. Dopo circa un secondo la scheda ⟦ui.tab.gains⟧ viene compilata.',  # 110
'Fare clic su ⟦ui.btn.simulate⟧. Il volo viene calcolato (5–15 s) e la barra di stato mostra il risultato, per esempio «Perdita di stabilità a t = 7,970 s (z = 287,3 m) — apogeo 359,3 m».',
'Premere ▶ nella barra di riproduzione per rivedere il volo in 3D, oppure fare clic su ⟦ui.btn.toBurnout⟧ / ⟦ui.btn.toInstab⟧ per saltare ai momenti chiave.',
'Aprire ⟦ui.tab.telemetry⟧ per analizzare le curve, poi esportare i guadagni con ⟦ui.btn.exportH⟧.',
'Dopo ogni modifica di un parametro, premere Invio o lasciare il campo: il riepilogo del razzo si aggiorna subito. Guadagni e simulazione vengono ricalcolati al successivo clic sui pulsanti.',
'Sezioni 1 (razzo) e 2 (motore)',  # 115
'Nella sezione ⟦ui.sec.rocket⟧:',
'⟦ui.cfg.importRocket⟧ apre un file OpenRocket (.ork) o RockSim (.rkt). Vengono letti ogiva, tubi, transizioni, alette (trapezoidali, ellittiche, libere), tubi interni e portamotore, anelli, paratie, masse, paracadute, cavi elastici e guide di lancio, con le densità dei materiali e le masse/CG imposti.',
'⟦ui.cfg.demo⟧ ricarica il razzo dimostrativo.',
'Se il file .ork dichiara un motore (es. AeroTech F10), questo viene selezionato automaticamente se disponibile.',
'5.1 Leggere il riepilogo del razzo',  # 120
'Riga',
'Significato',
'Lunghezza totale e diametro di riferimento (massimo).',
'Massa a → b',
'Massa al decollo → massa dopo la combustione (propellente consumato).',  # 125
'CG a → b, CP',
"Centro di gravità al decollo e allo spegnimento, e centro di pressione (mm dalla punta dell'ogiva).",
'Margine statico in calibri. «⚠ INSTABILE» significa che il CP è davanti al CG.',
'Momenti di inerzia di beccheggio/imbardata e di rollio: determinano la rapidità di reazione del razzo.',
'Braccio di leva TVC',  # 130
'Distanza dal perno del cardano al CG: più è lungo, maggiore è l\'autorità di controllo.',
'Confrontare massa, CG e CP con i valori di OpenRocket o RockSim. Una forte differenza indica di solito un componente mancante o un problema di densità/unità (soprattutto con i file RockSim). Gli avvisi di importazione sono elencati nella scheda Rapporto.',
'La sezione ⟦ui.sec.motor⟧ offre tre modi per scegliere un motore. La curva di spinta del motore selezionato è tracciata sotto l\'elenco.',
'Metodo',
'Come',  # 135
'Commento',
'Elenco integrato',
'Elenco a discesa',
'AeroTech F10, G8ST, H13ST, I49N, Cesaroni Pro29/Pro38 a lunga combustione. Contrassegnati «(approx.)»: curve sintetiche solo per studi preliminari.',
'File locale',  # 140
'RASP (.eng, sono ammessi più motori per file) o RockSim (.rse, con curva di massa).',
'Digitare un nome (F10, G8ST, H13…) e fare clic su «thrustcurve.org»',
'Interroga il database pubblico, poi scarica la curva ufficiale certificata del motore scelto. Serve Internet.',
'Usare sempre una curva ufficiale (file o thrustcurve.org) prima di fidarsi dei guadagni per un volo reale. Le curve integrate hanno solo ordini di grandezza realistici.',
'Sezione 3 in modalità ibrida (TVC + canard)',  # 145
'7.1 Modalità di controllo',
'Modalità (sullo schermo)',
'Controlla',
'Quando usarla',
'Niente',  # 150
'Volo di riferimento: mostra la rapidità con cui il razzo non controllato diverge.',
'Beccheggio e imbardata durante la combustione',
'Razzi senza alette. Nessuna autorità dopo lo spegnimento; il rollio non è controllabile con un solo motore.',
'Beccheggio, imbardata e rollio',
"Efficace solo in velocità; debole subito dopo l'uscita dalla rampa.",  # 155
'Tutto',
"TVC a bassa velocità, i timoni subentrano dopo lo spegnimento e controllano il rollio. L'opzione più robusta.",
'7.2 Parametri del cardano (TVC)',
'Campo',
'Valore tipico',  # 160
'Descrizione',
'vuoto',
'Posizione del perno del cardano dalla punta. Vuoto = parte superiore del motore.',
'Limite meccanico di ciascun asse.',
"Limite di velocità, riferito all'angolo del motore.",  # 165
'Ritardo IMU + calcolo + PWM. Limita fortemente i guadagni ottenibili.',
'Risposta del servo ai piccoli segnali.',
'Errore di montaggio, per testare la robustezza.',
'7.3 Parametri dei timoni mobili',
"Quattro superfici identiche disposte a croce. I campi geometrici sono in millimetri; la posizione del bordo d'attacco è misurata dalla punta. Davanti al CG agiscono come canard (destabilizzanti ma efficaci); dietro al CG come timoni di coda (che aggiungono anche stabilità passiva). Il software gestisce automaticamente il segno.",  # 170
"Posizione assiale del bordo d'attacco alla radice.",
"Corda alla radice, corda all'estremità, apertura, freccia",
"Corda alla radice, corda all'estremità, apertura e freccia di una superficie.",
'Escursione max, velocità servo, latenza',
'Stesso significato che per il cardano.',  # 175
'Aggiunta al modello di massa nella posizione dei timoni.',
"Lastra piana, profilo simmetrico o doppio cuneo: cambia l'efficacia della portanza e la resistenza.",
'Sezioni Ambiente e Auto-tuner',
'Predefinito',
'Vento medio a 10 m; aumenta con la quota (legge di potenza 1/7).',  # 180
'Direzione meteorologica (270 = vento da ovest).',
'Intensità della turbolenza casuale (0,5–2 nelle giornate ventose).',
'Raffica 1-cos / Inizio raffica',
'Ampiezza e istante di una raffica laterale: un classico test di robustezza.',
'Lunghezza / inclinazione della rampa',  # 185
'Lunghezza della rampa e inclinazione rispetto alla verticale.',
"Disturbo di beccheggio applicato all'uscita dalla rampa.",
'Frequenza del ciclo del computer di volo (la fisica gira sempre a 1 kHz).',
'Rumore del sensore aggiunto alle velocità misurate.',
"Altitudine del sito di lancio (densità dell'aria).",  # 190
'Piccola asimmetria di fabbricazione che fa ruotare un razzo senza alette.',
"L'auto-tuner calcola prima una traiettoria verticale nominale, poi, ogni 0,1 s, un modello semplificato della rotazione del razzo: un termine di instabilità a (quanto velocemente il razzo si ribalterebbe), un'autorità di controllo b (accelerazione angolare prodotta da un radiante di escursione) e uno smorzamento c. I guadagni sono calcolati per ogni punto e verificati rispetto alla latenza e alla dinamica dei servo, in modo che i margini di fase e di guadagno restino accettabili.",
'Effetto',
"LQR (ottimale, consigliato) o assegnazione dei poli (scelta diretta dello smorzamento).",
"Più piccolo = assetto più rigido, escursioni maggiori.",  # 195
'Più piccolo = più smorzamento.',
'Quota di δmax usata per le correzioni nominali; il resto è un margine per le raffiche.',
'Solo assegnazione dei poli.',
'Obiettivo di robustezza che tiene conto della latenza.',
'Spaziatura dei punti della tabella dei guadagni.',  # 200
'no',
"Indicizzare la tabella in base alla velocità dell'aria invece che al tempo.",
'Criteri di inclinazione / incidenza / velocità angolare',
"Soglie che definiscono la perdita di stabilità (verificate prima dell'apogeo). La prima superata fornisce t_instabile e z_instabile.",
'Fare clic su ⟦ui.btn.tune⟧. La scheda ⟦ui.tab.gains⟧ mostra la tabella di schedulazione (in alto) e due grafici (in basso).',  # 205
'Tabella di schedulazione dei guadagni e grafici',
'Colonna',
'Tempo, velocità, numero di Mach, pressione dinamica e spinta del punto di funzionamento.',
'Iyy, Margine',
"Inerzia di beccheggio e margine statico in quell'istante.",  # 210
"Instabilità (a > 0 = si ribalta) e autorità di controllo. Il controllo è garantito finché b × δmax resta nettamente superiore ad a × qualche grado.",
'Guadagni PID di beccheggio e imbardata (rapporti adimensionali: identici con angoli in gradi o in radianti).',
'Kp rollio, Kd rollio',
'Guadagni di rollio (solo timoni).',
'ωn, MF, MG, Margine di ritardo',  # 215
'Frequenza ad anello chiuso, margine di fase, margine di guadagno e ritardo aggiuntivo tollerato.',
'⟦note.ok⟧, ⟦note.lowPm⟧, ⟦note.limitedAuthority⟧, ⟦note.tvcNoThrust⟧, ⟦note.noAuthority⟧…',
"Colori delle righe: **rosso** = nessun controllo garantito in quel punto; **arancione** = controllabile ma margine di fase inferiore a 30° o instabile con la latenza. Un picco di Kp proprio alla fine della combustione è normale: la spinta scende a zero, quindi i guadagni devono crescere per mantenere lo stesso effetto.",
'Fare clic su ⟦ui.btn.simulate⟧. Se i guadagni non sono ancora calcolati, vengono calcolati prima. Il razzo si muove in diretta nella vista 3D durante il calcolo; ⟦ui.btn.stop⟧ lo interrompe.',
'11.1 La vista 3D',  # 220
'Fase propulsa: il cardano mantiene il razzo verticale',
'**Mouse**: trascinare per ruotare intorno al razzo, rotella per lo zoom.',
'**Griglia al suolo**: fissa nello spazio; asse rosso = est, asse verde = nord, linea gialla = verticale (riferimento).',
"**Frecce**: rosso = spinta (termina all'ugello, si inclina con il cardano), blu = forza normale aerodinamica applicata al CP, verde = velocità dell'aria tracciata dall'ogiva.",
'**Parti animate**: il motore ruota intorno al suo perno; i timoni mobili (ciano) ruotano intorno al proprio asse.',  # 225
'Dettaglio dello HUD',
'11.2 Barra di riproduzione',
'Barra di riproduzione e barra di stato',
'Comando',
'Azione',  # 230
'Riproduci / pausa.',
'Velocità di riproduzione rispetto al tempo reale.',
'Cursore',
'Trascinare a qualsiasi istante: vista 3D, pannello dei dettagli e cursori dei grafici seguono.',
'⟦ui.btn.toBurnout⟧ / ⟦ui.btn.toInstab⟧',  # 235
'Salta allo spegnimento del motore / alla perdita di stabilità rilevata.',
'Subito dopo la perdita di stabilità (solo TVC, 0,6 s dopo lo spegnimento)',
"In questa immagine il motore è spento (nessuna freccia rossa); la forza aerodinamica (blu) agisce davanti al CG e fa ribaltare il razzo. L'incidenza raggiunge 30° e la fase dello HUD è ⟦phase.coast⟧.",
'Pannello di telemetria (volo TVC)',
'Grafico',  # 240
'Che cosa osservare',
'Altitudine z(t)',
"Apogeo e forma della traiettoria.",
'Velocità verticale',
"Velocità verticale e velocità dell'aria; un calo improvviso di v_z dopo lo spegnimento rivela un ribaltamento.",  # 245
'Mach e pressione dinamica',
"L'efficacia dei timoni cresce con q.",
'Beccheggio / imbardata vs riferimento',
'Devono restare vicini a 0° finché il controllo agisce.',
'Rollio',  # 250
"Angolo (±180°) e velocità di rollio. Un dente di sega indica una rotazione continua (solo TVC).",
'Comandi degli attuatori',
'Angoli del cardano comandati e reali, timone 1 e limiti ±δmax. Curve a contatto con i limiti = saturazione.',
'Margine statico dinamico',
"Evoluzione del margine statico con lo spostamento del CG e la variazione del Mach.",  # 255
'Incidenza α e inclinazione',
"L'indicatore più chiaro della perdita di controllo.",
"Linee verticali: **giallo** = istante di riproduzione; **grigio tratteggiato** = spegnimento e apogeo; **rosso tratteggiato** = perdita di stabilità. Tutti i grafici condividono lo stesso asse temporale.",
'Rapporto testuale',
"La scheda Rapporto raccoglie, in testo copiabile: i risultati del volo (apogeo, velocità e Mach massimi, q e accelerazione massime, velocità di uscita dalla rampa, spegnimento, inclinazione massima, saturazione del TVC, t_instabile / z_instabile e causa, durata del volo e distanza d'impatto), tutti gli avvisi, l'elenco cronologico degli eventi, la sintesi dell'auto-tuner e l'elenco dettagliato dei componenti del razzo con i contributi aerodinamici.",  # 260
"Avvisi da leggere: velocità di uscita dalla rampa bassa (tipica dei motori a lunga combustione), deriva di rollio stimata in modalità solo TVC, autorità limitata, saturazione del TVC, approssimazione transonica oltre Mach 0,8.",
'Pulsanti di azione e di esportazione',
'Pulsante',
'File',
'Contenuto',  # 265
'Header C/C++ per Arduino, Teensy, ESP32, STM32: tabelle dei guadagni, limiti degli attuatori, tempo di combustione e una funzione di interpolazione inline `gains_lookup()`.',
'Gli stessi dati più il modello lineare e i margini in ogni punto, per script o strumenti propri.',
'telemetria.csv',
'Telemetria simulata completa (100 Hz, separatore «;») da confrontare con le registrazioni di volo reali in un foglio di calcolo.',
"14.1 Usare l'header nel firmware",  # 270
"Legge di controllo, per asse: δ = Kp·e + Ki·∫e·dt − Kd·gyro, dove e è l'angolo da correggere (riferimento = verticale) e gyro la velocità angolare misurata sullo stesso asse. Esempio:",
'tempo dal decollo',
'guadagni interpolati',
'senza spinta: cardano in posizione neutra',
"Uno sketch di esempio completo è fornito in `examples/firmware/tvc_controller/tvc_controller.ino` (anti-windup, frequenza fissa, blocco dei servo quando CTRL_OK = 0). Fate funzionare il computer di volo alla stessa frequenza della simulazione.",  # 275
"`RocketSim-CLI.exe` (oppure `java -jar rocket-core.jar`) esegue l'intera catena senza finestra: riepilogo del razzo e del motore, tabella dei guadagni, eventi, risultati del volo ed esportazioni. Utile per studi in serie. In una console di Windows digitare prima `chcp 65001` perché gli accenti siano visualizzati correttamente.",
'Opzione',
'.ork o .rkt (predefinito: razzo dimostrativo)',
'Nome del motore (F10…) o file .eng/.rse',
'Elenca i motori integrati',  # 280
'Lingua dei messaggi (predefinita: lingua di sistema)',
'Modalità di controllo',
'Cardano: gradi, °/s, secondi, metri dalla punta',
'Timoni mobili (metri, gradi)',
'Ambiente e frequenza del ciclo',  # 285
'Metodo di taratura e indice della tabella',
'Masse aggiuntive, es. 0.05@0.12,0.02@0.4',
'File di uscita',
'Razzo dimostrativo (Ø 54 mm, senza alette, 600 g), AeroTech F10, vento 2 m/s, impostazioni predefinite.',
'Scenario',  # 290
'Risultato',
'Insegnamento',
'Passivo (senza controllo)',
'Perdita di stabilità a t = 1,5 s, z = 17 m; apogeo di soli 41 m.',
'Il controllo attivo è indispensabile.',  # 295
'Solo TVC',
"Inclinazione < 1,2° per tutta la combustione; perdita di stabilità a t = 7,97 s, z = 287 m (0,57 s dopo lo spegnimento); apogeo 359 m. Il razzo ruota in rollio.",
'Il TVC da solo non protegge la fase balistica.',
'Solo canard (timoni a 160 mm)',
"Perso a t = 1,7 s, z = 18 m: all'uscita dalla rampa a 7 m/s i timoni non hanno quasi autorità.",  # 300
'I timoni da soli hanno bisogno di velocità (rampa lunga o motore potente).',
'Ibrido TVC + canard',
"Volo stabile fino all'apogeo (≈ 329 m), rollio controllato.",
'La migliore combinazione per razzi senza alette con motore a lunga combustione.',
'Modalità ibrida dopo lo spegnimento: i canard (ciano) mantengono il razzo verticale',  # 305
"Telemetria in modalità ibrida: assetto mantenuto fino all'apogeo",
'16.1 Che cosa cambiare in caso di perdita di stabilità',
'**Durante la combustione**: ridurre la latenza, aumentare la frequenza del ciclo, aumentare δmax, arretrare il perno (braccio di leva più lungo) o avanzare delle masse (CG più avanti).',
'**Dopo lo spegnimento**: aggiungere timoni mobili (modalità ibrida), aggiungere piccole alette fisse, oppure attivare il recupero prima del t_instabile previsto.',
"**Saturazione**: se le curve degli attuatori toccano ±δmax, il razzo è troppo instabile per l'hardware – ridurre l'instabilità (CG in avanti) piuttosto che i guadagni.",  # 310
'Sintomo',
'Causa / soluzione',
'La vista 3D è nera o vuota',
"Driver grafico senza supporto 3D. Aggiornare il driver; su una macchina virtuale attivare l'accelerazione 3D.",
"«Errore di importazione» all'apertura di un file",  # 315
'Il file non è un documento OpenRocket/RockSim oppure è danneggiato. Salvarlo di nuovo da OpenRocket.',
'Massa o CG diversi da OpenRocket',
'Controllare gli avvisi del rapporto (componenti ignorati, raggio sconosciuto). Usare masse imposte in OpenRocket per le parti complesse.',
'«thrustcurve.org non raggiungibile»',
'Nessuna connessione Internet o proxy. Scaricare il file .eng con un browser e usare ⟦ui.cfg.importMotor⟧.',  # 320
'Campo bordato di rosso',
'Numero non valido. Usare cifre con «.» o «,» come separatore decimale.',
'Molte righe arancioni nella scheda Guadagni',
'Latenza troppo alta per questo razzo: ridurla o aumentare la frequenza del ciclo.',
'Accenti illeggibili in RocketSim-CLI',  # 325
'Digitare `chcp 65001` nella console prima dell\'avvio.',
'Le curve dei motori integrate sono approssimate; per voli reali usare curve ufficiali.',
"L'aerodinamica transonica e supersonica è approssimata (avviso oltre Mach 0,8).",
'I razzi a più stadi e i booster sono simulati come un unico corpo; non c\'è separazione degli stadi.',
"La stima dell'assetto del computer di volo è ideale (solo rumore e bias del giroscopio opzionali); gli errori reali di fusione dei sensori non sono simulati.",  # 330
"Per i file RockSim, verificare massa e CG dopo l'importazione (le convenzioni sulle unità variano tra le versioni).",
"RocketSim è uno strumento di progettazione e di apprendimento. I guadagni devono essere convalidati al banco (prove statiche del cardano, hardware-in-the-loop) e poi con voli progressivi, nel rispetto del codice di sicurezza della vostra associazione missilistica nazionale e delle normative locali.",
'Termine',
'Definizione',
'6-GDL',  # 335
'Sei gradi di libertà: 3 traslazioni + 3 rotazioni.',
'Apogeo',
'Punto più alto della traiettoria.',
'Spegnimento (burnout)',
'Fine della spinta del motore.',  # 340
'Calibro',
'Unità di lunghezza pari al diametro del corpo.',
'Pressione dinamica q',
'½ρV²; le forze aerodinamiche sono proporzionali a essa.',
'Regolatore lineare quadratico: metodo di controllo ottimo usato per ricavare i guadagni PID.',  # 345
'Margine di fase',
'Indicatore di robustezza; 40° o più è confortevole.',
'Velocità del servo (slew rate)',
'Velocità angolare massima di un servo.',
'Tip-off',  # 350
"Disturbo di rotazione quando il razzo lascia la rampa.",
'Incidenza α',
"Angolo tra l'asse del razzo e la velocità dell'aria.",
'RocketSim 6-DOF – Manuale utente',
'Pagina ',  # 355
]
