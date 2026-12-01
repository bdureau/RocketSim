// RocketSim 6-DOF user manual generator (all languages) — docx-js
const fs = require('fs');
const path = require('path');
const {
  Document, Packer, Paragraph, TextRun, ImageRun, Table, TableRow, TableCell, AlignmentType,
  HeadingLevel, LevelFormat, BorderStyle, WidthType, ShadingType, Header, Footer, PageNumber,
  PageBreak, TabStopType,
} = require('docx');
const { imageSize } = (() => { try { return require('image-size'); } catch (e) { return {}; } })();

const LANG = process.argv[2] || 'en';
const OUT = process.argv[3] || `/tmp/manual/RocketSim_User_Manual_${LANG}.docx`;
const IS_EXTRACT = LANG === 'extract';
const IMG = `/tmp/manual/img_${IS_EXTRACT ? 'en' : LANG}/`;
const TX = require(`/tmp/manual/tx_${IS_EXTRACT ? 'en' : LANG}.json`);
const TOKENS = !['en', 'fr'].includes(LANG);           // es, de, it (and extraction): interface labels as tokens
const DICT = TOKENS && !IS_EXTRACT ? require(`/tmp/manual/manual_${LANG}.json`) : null;
const QUOTES = { en: ['“', '”'], fr: ['« ', ' »'], es: ['«', '»'], de: ['„', '“'], it: ['«', '»'], extract: ['“', '”'] };
const quote = (v) => QUOTES[LANG][0] + v + QUOTES[LANG][1];
const EXTRACTED = [];
// Exact interface label in the language of the manual
const K = (key) => {
  const v = TX[key]; if (v === undefined) throw new Error('unknown key ' + key);
  return TOKENS ? `⟦${key}⟧` : quote(v);
};
// Manual text: English / French written here, other languages taken from manual_xx.json (key = English text)
const t = (en, fr) => {
  if (LANG === 'fr') return fr;
  if (LANG === 'en') return en;
  if (IS_EXTRACT) { if (!EXTRACTED.includes(en)) EXTRACTED.push(en); return en; }
  const v = DICT[en];
  if (v === undefined) throw new Error('missing translation [' + LANG + ']: ' + en.slice(0, 80));
  return v;
};
const detok = (s) => s.replace(/⟦([^⟧]+)⟧/g, (m, k) => quote(TX[k].replace('%s', '…')));
const FONT = 'Arial', MONO = 'Consolas';
const ACCENT = 'C65A00', DARK = '1F2A36';
const TEXT_W = 9638; // A4 with ~1.9 cm margins

// ------------------------------------------------------------------ helpers
function runs(text, base = {}) {
  text = detok(text);
  // **bold**  and `code`
  const out = [];
  const re = /(\*\*[^*]+\*\*|`[^`]+`)/g;
  let last = 0, m;
  while ((m = re.exec(text))) {
    if (m.index > last) out.push(new TextRun({ text: text.slice(last, m.index), ...base }));
    const s = m[0];
    if (s.startsWith('**')) out.push(new TextRun({ text: s.slice(2, -2), bold: true, ...base }));
    else out.push(new TextRun({ text: s.slice(1, -1), font: MONO, size: 19, ...base }));
    last = m.index + s.length;
  }
  if (last < text.length) out.push(new TextRun({ text: text.slice(last), ...base }));
  return out;
}
const P = (text, opts = {}) => new Paragraph({ children: runs(text), spacing: { after: 120 }, ...opts });
const H1 = (text) => new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun(text)], pageBreakBefore: true });
const H1nb = (text) => new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun(text)] });
const H2 = (text) => new Paragraph({ heading: HeadingLevel.HEADING_2, children: [new TextRun(text)] });
const H3 = (text) => new Paragraph({ heading: HeadingLevel.HEADING_3, children: [new TextRun(text)] });
const B = (text, level = 0) => new Paragraph({ numbering: { reference: 'bullets', level }, children: runs(text), spacing: { after: 60 } });
let numRef = 0;
const steps = (items) => { const ref = 'steps' + (numRef++ % 12); return items.map((it) => new Paragraph({ numbering: { reference: ref, level: 0 }, children: runs(it), spacing: { after: 80 } })); };

function png(file) {
  const buf = fs.readFileSync(file);
  return { buf, w: buf.readUInt32BE(16), h: buf.readUInt32BE(20) };
}
function img(file, widthPx, caption) {
  const { buf, w, h } = png(IMG + file);
  const height = Math.round(widthPx * h / w);
  const out = [new Paragraph({
    alignment: AlignmentType.CENTER, spacing: { before: 120, after: 60 }, keepNext: true,
    children: [new ImageRun({ type: 'png', data: buf, transformation: { width: widthPx, height },
      altText: { title: caption || file, description: caption || file, name: file } })],
  })];
  if (caption) out.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 200 },
    children: [new TextRun({ text: caption, italics: true, size: 18, color: '555555' })] }));
  return out;
}
let figN = 0;
const fig = (file, width, en, fr) => img(file, width, `${t('Figure', 'Figure')} ${++figN} – ${t(en, fr)}`);

const border = { style: BorderStyle.SINGLE, size: 4, color: 'BFC5CC' };
const borders = { top: border, bottom: border, left: border, right: border };
function table(headers, rows, widths) {
  const total = widths.reduce((a, b) => a + b, 0);
  const cell = (txt, w, head) => new TableCell({
    borders, width: { size: w, type: WidthType.DXA },
    shading: head ? { fill: DARK, type: ShadingType.CLEAR, color: 'auto' } : undefined,
    margins: { top: 60, bottom: 60, left: 100, right: 100 },
    children: String(txt).split('\n').map((line) => new Paragraph({ children: runs(line, head ? { bold: true, color: 'FFFFFF', size: 19 } : { size: 19 }) })),
  });
  return new Table({
    width: { size: total, type: WidthType.DXA }, columnWidths: widths,
    rows: [new TableRow({ tableHeader: true, children: headers.map((h, i) => cell(h, widths[i], true)) }),
      ...rows.map((r) => new TableRow({ children: r.map((c, i) => cell(c, widths[i], false)) }))],
  });
}
const gap = () => new Paragraph({ spacing: { after: 80 }, children: [] });

function box(kind, text) {
  const col = { note: ['E8F1FB', '1E6FB8'], warn: ['FFF3E0', 'C65A00'], tip: ['EAF6EC', '2E7D32'] }[kind];
  const label = { note: t('Note', 'Remarque'), warn: t('Important', 'Important'), tip: t('Tip', 'Astuce') }[kind];
  return new Paragraph({
    shading: { fill: col[0], type: ShadingType.CLEAR, color: 'auto' },
    border: { left: { style: BorderStyle.SINGLE, size: 24, color: col[1], space: 8 } },
    spacing: { before: 120, after: 160 }, indent: { left: 120, right: 120 },
    children: [new TextRun({ text: label + (LANG === 'fr' ? ' : ' : ': '), bold: true, color: col[1] }), ...runs(text)],
  });
}
function code(lines) {
  return lines.map((l, i) => new Paragraph({
    shading: { fill: 'F2F4F7', type: ShadingType.CLEAR, color: 'auto' },
    spacing: { after: 0, before: i === 0 ? 80 : 0 }, indent: { left: 200 },
    children: [new TextRun({ text: l || ' ', font: MONO, size: 18 })],
  })).concat([gap()]);
}

// ------------------------------------------------------------------ contenu
const c = [];

// ---------- title page
const icon = png('/home/claude/rocketsim/packaging/rocketsim.png');
c.push(new Paragraph({ spacing: { before: 1800 }, alignment: AlignmentType.CENTER,
  children: [new ImageRun({ type: 'png', data: icon.buf, transformation: { width: 150, height: 150 },
    altText: { title: 'RocketSim', description: 'RocketSim logo', name: 'logo' } })] }));
c.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 400, after: 120 },
  children: [new TextRun({ text: 'RocketSim 6-DOF', bold: true, size: 64, color: DARK })] }));
c.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 400 },
  children: [new TextRun({ text: t('Active-control flight simulator for amateur rockets (TVC & movable fins)',
    'Simulateur de vol à contrôle actif pour fusées amateurs (TVC & gouvernes)'), size: 28, color: ACCENT })] }));
c.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 120 },
  children: [new TextRun({ text: t('USER MANUAL', 'MANUEL UTILISATEUR'), bold: true, size: 40 })] }));
c.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 1600 },
  children: [new TextRun({ text: t('Software version 1.0.0 – Manual edition December 2026', 'Version du logiciel 1.0.0 – Édition du manuel : décembre 2026'), size: 22, color: '555555' })] }));
c.push(new Paragraph({ alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: t('Windows · macOS · Linux', 'Windows · macOS · Linux'), size: 22, color: '555555' })] }));

// ---------- sommaire
c.push(H1(t('Contents', 'Sommaire')));
const tocFr = [
  '1. Introduction', '2. Installation et lancement', '3. Présentation de l’interface', '4. Démarrage rapide',
  '5. Importer la fusée', '6. Choisir le moteur', '7. Configurer les actionneurs', '8. Environnement et simulation',
  '9. Auto-tuner et critères de stabilité', '10. Calculer les gains (onglet Gains)', '11. Simuler et visualiser le vol (onglet Vol 3D)',
  '12. Analyser la télémétrie', '13. Rapport', '14. Exporter vers l’ordinateur de vol', '15. Ligne de commande',
  '16. Exemples commentés', '17. Dépannage', '18. Limites et sécurité', '19. Glossaire'];
const toc = [
  '1. Introduction', '2. Installation and start-up', '3. The user interface at a glance', '4. Quick start',
  '5. Importing the rocket', '6. Choosing the motor', '7. Configuring the actuators', '8. Environment and simulation settings',
  '9. Auto-tuner and stability criteria', '10. Computing the gains (Gains tab)', '11. Simulating and viewing the flight (3D tab)',
  '12. Analysing the telemetry', '13. Report', '14. Exporting to the flight computer', '15. Command line',
  '16. Worked examples', '17. Troubleshooting', '18. Limitations and safety', '19. Glossary'].map((e, i) => t(e, tocFr[i]));
toc.forEach((s) => c.push(new Paragraph({ spacing: { after: 80 }, children: [new TextRun({ text: s, size: 24 })] })));
c.push(box('note', t(
  'The interface is available in English, French, Spanish, German and Italian (see section 2.5). The screenshots in this manual show the English interface and on-screen labels are quoted exactly as displayed, e.g. “① Compute gains”.',
  'L’interface est disponible en français, anglais, espagnol, allemand et italien (voir section 2.5). Les captures de ce manuel montrent l’interface en français et les libellés sont cités exactement tels qu’ils apparaissent à l’écran, par exemple « ① Calculer les gains ».')));

// ---------- 1. Introduction
c.push(H1(t('1. Introduction', '1. Introduction')));
c.push(P(t(
  'RocketSim 6-DOF helps you design the active stabilisation of an amateur rocket that is aerodynamically unstable – typically a rocket without fins or with reduced fins, flying on a long-burn motor. It answers three practical questions:',
  'RocketSim 6-DOF vous aide à concevoir la stabilisation active d’une fusée amateur aérodynamiquement instable, typiquement sans ailerons ou à ailerons réduits, propulsée par un moteur à longue combustion. Il répond à trois questions concrètes :')));
c.push(B(t('**Which controller gains should my flight computer use?** The software computes PID gains (Kp, Ki, Kd) that change during the flight (gain scheduling) for a gimballed motor (TVC) and/or movable fins.',
  '**Quels gains mettre dans mon ordinateur de vol ?** Le logiciel calcule des gains PID (Kp, Ki, Kd) qui évoluent pendant le vol (séquencement de gains) pour un moteur à cardan (TVC) et/ou des gouvernes mobiles.')));
c.push(B(t('**Will the rocket fly straight, and up to when?** A full six-degree-of-freedom simulation shows the flight in 3D and finds the exact time and altitude at which control is lost (typically just after motor burnout when the rocket has no fins).',
  '**La fusée volera-t-elle droit, et jusqu’à quand ?** Une simulation complète à six degrés de liberté montre le vol en 3D et détermine l’instant et l’altitude exacts de la perte de contrôle (typiquement juste après l’extinction moteur si la fusée n’a pas d’ailerons).')));
c.push(B(t('**What apogee can I expect?** Apogee, maximum speed, Mach number, dynamic pressure and actuator usage are reported.',
  '**Quelle apogée atteindre ?** Apogée, vitesse et Mach maximaux, pression dynamique et sollicitation des actionneurs sont indiqués.')));
c.push(H2(t('1.1 Typical workflow', '1.1 Démarche type')));
c.push(...steps([
  t('Import the rocket from OpenRocket (.ork) or RockSim (.rkt).', 'Importer la fusée depuis OpenRocket (.ork) ou RockSim (.rkt).'),
  t('Select a long-burn motor (built-in list, .eng/.rse file or thrustcurve.org).', 'Choisir un moteur à longue combustion (liste intégrée, fichier .eng/.rse ou thrustcurve.org).'),
  t('Describe your hardware: gimbal or fins, maximum deflection, servo speed and latency.', 'Décrire votre matériel : cardan ou gouvernes, débattement maximal, vitesse et latence des servos.'),
  t('Compute the gains, then simulate the flight.', 'Calculer les gains, puis simuler le vol.'),
  t('Review the 3D replay, telemetry and report; adjust and repeat.', 'Analyser le vol 3D, la télémétrie et le rapport ; ajuster et recommencer.'),
  t('Export the gain table to your flight computer firmware (.h for Arduino/Teensy/ESP32, or .json).', 'Exporter la table de gains vers le firmware de l’ordinateur de vol (.h pour Arduino/Teensy/ESP32, ou .json).'),
]));
c.push(H2(t('1.2 Key notions in one minute', '1.2 Les notions clés en une minute')));
c.push(table([t('Notion', 'Notion'), t('What it means for you', 'Ce que cela signifie pour vous')], [
  [t('CG / CP', 'CG / CP'), t('Centre of gravity / centre of pressure (where aerodynamic forces act). If the CP is ahead of the CG the rocket is unstable and flips without active control.', 'Centre de gravité / centre de poussée aérodynamique (point d’application des forces). Si le CP est devant le CG, la fusée est instable et se retourne sans contrôle actif.')],
  [t('Static margin', 'Marge statique'), t('(CP − CG) divided by the body diameter, in calibres. Positive = naturally stable, negative = unstable.', '(CP − CG) divisé par le diamètre, en calibres. Positive = stable naturellement, négative = instable.')],
  ['TVC', t('Thrust Vector Control: the motor is mounted on a gimbal and tilted by servos. Works only while the motor burns.', 'Thrust Vector Control : le moteur est monté sur cardan et orienté par des servos. N’agit que pendant la combustion.')],
  [t('Movable fins / canards', 'Gouvernes / canards'), t('Fins rotated by servos. Effective only when the rocket is fast enough (effect grows with speed²); they also control roll.', 'Ailerons orientés par des servos. Efficaces seulement si la vitesse est suffisante (effet proportionnel à V²) ; ils contrôlent aussi le roulis.')],
  [t('Gain scheduling', 'Séquencement de gains'), t('Thrust, mass, inertia and speed change a lot during the flight, so the gains are given as a table versus time (or speed).', 'Poussée, masse, inertie et vitesse varient fortement : les gains sont fournis sous forme de table en fonction du temps (ou de la vitesse).')],
  [t('Latency', 'Latence'), t('Delay between measurement and servo motion (10–30 ms typical). It is the main limit to how aggressive the controller can be.', 'Retard entre la mesure et le mouvement du servo (10 à 30 ms typiquement). C’est la principale limite à l’agressivité du régulateur.')],
], [2400, 7238]));

// ---------- 2. Installation
c.push(H1(t('2. Installation and start-up', '2. Installation et lancement')));
c.push(H2(t('2.1 Windows – ready-to-use executable', '2.1 Windows – exécutable prêt à l’emploi')));
c.push(P(t('If you received a packaged version, nothing else needs to be installed: Java and JavaFX are embedded.', 'Si vous avez reçu une version empaquetée, rien d’autre n’est à installer : Java et JavaFX sont intégrés.')));
c.push(B(t('**Portable folder**: unzip `RocketSim`, then double-click `RocketSim.exe`. The folder can be copied to a USB stick.', '**Dossier portable** : dézippez `RocketSim` puis double-cliquez sur `RocketSim.exe`. Le dossier peut être copié sur une clé USB.')));
c.push(B(t('**Installer**: run `RocketSim-1.0.0.exe`, choose the folder; a Start-menu entry and a desktop shortcut are created.', '**Installeur** : lancez `RocketSim-1.0.0.exe`, choisissez le dossier ; une entrée du menu Démarrer et un raccourci bureau sont créés.')));
c.push(B(t('`RocketSim-CLI.exe` (same folder) is the command-line version (see section 15).', '`RocketSim-CLI.exe` (même dossier) est la version en ligne de commande (voir section 15).')));
c.push(H2(t('2.2 Building the executable yourself', '2.2 Construire l’exécutable vous-même')));
c.push(P(t('From the project folder, on Windows with a JDK 17 or later:', 'Depuis le dossier du projet, sous Windows avec un JDK 17 ou plus récent :')));
c.push(...code(['set JAVAFX_JMODS=C:\\javafx\\javafx-jmods-21.0.5', 'build-exe.bat              :: portable folder  -> dist\\RocketSim\\RocketSim.exe', 'build-exe.bat installer    :: installer (WiX)  -> dist\\RocketSim-1.0.0.exe']));
c.push(P(t('Instead of JAVAFX_JMODS you can have Maven in your PATH. On macOS/Linux, or to run from sources: `mvn -pl rocket-desktop javafx:run`, or `JAVAFX_LIB=/path/javafx-sdk/lib ./build.sh` then `build/run-desktop.sh`.',
  'À la place de JAVAFX_JMODS, Maven peut être présent dans le PATH. Sous macOS/Linux, ou pour lancer depuis les sources : `mvn -pl rocket-desktop javafx:run`, ou `JAVAFX_LIB=/chemin/javafx-sdk/lib ./build.sh` puis `build/run-desktop.sh`.')));
c.push(box('warn', t('Use JavaFX jmods whose version matches your JDK. The project targets JavaFX 21 LTS with JDK 17/21. A newer JavaFX (e.g. 27) needs a newer JDK and the `--release` option must be raised accordingly.',
  'Utilisez des jmods JavaFX dont la version correspond à votre JDK. Le projet vise JavaFX 21 LTS avec JDK 17/21. Un JavaFX plus récent (ex. 27) exige un JDK plus récent et l’option `--release` doit être relevée en conséquence.')));
c.push(H2(t('2.3 System requirements', '2.3 Configuration requise')));
c.push(table([t('Item', 'Élément'), t('Minimum', 'Minimum'), t('Recommended', 'Recommandé')], [
  [t('Operating system', 'Système'), 'Windows 10 64-bit, macOS 12, Linux x64', 'Windows 11, macOS 14, Ubuntu 22.04+'],
  [t('Memory', 'Mémoire'), '4 GB', '8 GB'],
  [t('Graphics', 'Carte graphique'), t('OpenGL 2 / Direct3D 9 for the 3D view', 'OpenGL 2 / Direct3D 9 pour la vue 3D'), t('Any recent GPU', 'GPU récent')],
  [t('Screen', 'Écran'), '1366 × 768', '1920 × 1080'],
  [t('Internet', 'Internet'), t('Not required', 'Non requis'), t('Only for thrustcurve.org downloads', 'Uniquement pour thrustcurve.org')],
], [2400, 3600, 3638]));
c.push(H2(t('2.4 First start', '2.4 Premier lancement')));
c.push(P(t('At start-up a demonstration rocket is loaded automatically: a 54 mm rocket without fins, 0.6 m long, ~600 g, with an AeroTech F10 long-burn motor. It is deliberately unstable (static margin −3.9 calibres), so you can try all functions straight away.',
  'Au démarrage, une fusée de démonstration est chargée automatiquement : Ø 54 mm sans ailerons, 0,6 m, environ 600 g, moteur AeroTech F10 à longue combustion. Elle est volontairement instable (marge statique −3,9 calibres) pour tester toutes les fonctions immédiatement.')));

c.push(H2(t('2.5 Interface language', '2.5 Langue de l’interface')));
c.push(...fig('language_zoom.png', 330, 'Language selector at the top of the configuration panel', 'Sélecteur de langue en haut du panneau de configuration'));
c.push(P(t(`On first start RocketSim uses the language of your computer (English, French, Spanish, German or Italian; English for any other language). To change it, open the ${K('ui.language')} list at the top of the configuration panel and pick a language, or ${K('ui.lang.auto').replace('%s', '…')} to follow the system language again.`,
  `Au premier lancement, RocketSim utilise la langue de votre ordinateur (français, anglais, espagnol, allemand ou italien ; anglais pour toute autre langue). Pour la changer, ouvrez la liste ${K('ui.language')} en haut du panneau de configuration et choisissez une langue, ou ${K('ui.lang.auto').replace('%s', '…')} pour suivre à nouveau la langue du système.`)));
c.push(B(t('The change is immediate: all settings are kept, and gains and simulation results already computed are recomputed in the new language (report, warnings, event names).', 'Le changement est immédiat : tous les réglages sont conservés, et les gains et résultats déjà calculés sont recalculés dans la nouvelle langue (rapport, avertissements, noms d’événements).')));
c.push(B(t('The choice is remembered for the next start. The selector is unavailable while a computation is running.', 'Le choix est mémorisé pour le prochain lancement. Le sélecteur est indisponible pendant un calcul.')));
c.push(B(t('Decimal separators follow the language (0.57 in English, 0,57 in French, Spanish, German and Italian). Input fields accept both “.” and “,”. Exported files (.h, .json, .csv) always use “.”.', 'Les séparateurs décimaux suivent la langue (0.57 en anglais, 0,57 en français, espagnol, allemand et italien). Les champs de saisie acceptent « . » et « , ». Les fichiers exportés (.h, .json, .csv) utilisent toujours « . ».')));
c.push(B(t('Command line: add `--lang en|fr|es|de|it`.', 'En ligne de commande : ajoutez `--lang en|fr|es|de|it`.')));

// ---------- 3. Interface
c.push(H1nb(t('3. The user interface at a glance', '3. Présentation de l’interface')));
c.push(...fig('overview_annotated.png', LANG === 'de' ? 560 : 620, 'Main window (3D tab during powered flight)', 'Fenêtre principale (onglet Vol 3D, phase propulsée)'));
c.push(table(['#', t('Area', 'Zone'), t('Role', 'Rôle')], [
  ['1', t('Configuration panel', 'Panneau de configuration'), t('Five collapsible sections: rocket, motor, actuators, environment, auto-tuner. Scroll to reach all fields.', 'Cinq sections repliables : fusée, moteur, actionneurs, environnement, auto-tuner. Faites défiler pour accéder à tous les champs.')],
  ['2', t('Tabs', 'Onglets'), t(`${K('ui.tab.3d')}, ${K('ui.tab.telemetry')}, ${K('ui.tab.gains')}, ${K('ui.tab.report')}.`, `${K('ui.tab.3d')}, ${K('ui.tab.telemetry')}, ${K('ui.tab.gains')}, ${K('ui.tab.report')}.`)],
  ['3', t('3D view', 'Vue 3D'), t('The rocket oriented as simulated, with animated gimbal and fins. Drag to orbit, mouse wheel to zoom.', 'La fusée orientée comme dans la simulation, cardan et gouvernes animés. Glisser pour tourner, molette pour zoomer.')],
  ['4', 'HUD', t('Time, flight phase, altitude, vertical speed, Mach, tilt, angle of attack, roll, gimbal angles, thrust, static margin, current gains.', 'Temps, phase de vol, altitude, vitesse verticale, Mach, inclinaison, incidence, roulis, angles du cardan, poussée, marge statique, gains courants.')],
  ['5', t('Detail panel', 'Panneau de détail'), t('All instantaneous values for the displayed instant.', 'Toutes les valeurs instantanées à l’instant affiché.')],
  ['6', t('Vector legend', 'Légende des vecteurs'), t('Red = thrust, blue = aerodynamic lift at the CP, green = air velocity.', 'Rouge = poussée, bleu = portance au CP, vert = vitesse air.')],
  ['7', t('Playback bar', 'Barre de lecture'), t('Play/pause, speed, time slider, jump to burnout / instability. Drives the 3D view and all charts together.', 'Lecture/pause, vitesse, curseur de temps, saut au burnout / à l’instabilité. Pilote ensemble la vue 3D et tous les graphiques.')],
  ['8', t('Action buttons', 'Boutons d’action'), t(`${K('ui.btn.tune')}, ${K('ui.btn.simulate')}, stop and export buttons.`, `${K('ui.btn.tune')}, ${K('ui.btn.simulate')}, arrêt et exports.`)],
  ['9', t('Status bar', 'Barre d’état'), t('Progress bar and result of the last action (e.g. instability time and apogee).', 'Barre de progression et résultat de la dernière action (ex. instant d’instabilité et apogée).')],
  ['10', t('Language selector', 'Sélecteur de langue'), t('Interface language (see section 2.5).', 'Langue de l’interface (voir section 2.5).')],
], [500, 2300, 6838]));

// ---------- 4. Quick start
c.push(H1(t('4. Quick start (5 minutes)', '4. Démarrage rapide (5 minutes)')));
c.push(...steps([
  t('Start RocketSim: the demonstration rocket and the F10 motor are already loaded.', 'Lancez RocketSim : la fusée de démonstration et le moteur F10 sont déjà chargés.'),
  t(`Keep the mode ${K('mode.TVC')} in section 3.`, `Laissez le mode ${K('mode.TVC')} dans la section 3.`),
  t(`Click ${K('ui.btn.tune')}. After about a second the ${K('ui.tab.gains')} tab is filled.`, `Cliquez sur ${K('ui.btn.tune')}. Après environ une seconde, l’onglet ${K('ui.tab.gains')} est rempli.`),
  t(`Click ${K('ui.btn.simulate')}. The flight is computed (5–15 s) and the status bar shows the result, e.g. “Loss of stability at t = 7.970 s (z = 287.3 m) — apogee 359.3 m”.`, `Cliquez sur ${K('ui.btn.simulate')}. Le vol est calculé (5 à 15 s) et la barre d’état affiche le résultat, par exemple « Perte de stabilité à t = 7.970 s (z = 287.3 m) — apogée 359.3 m ».`),
  t('Press ▶ in the playback bar to replay the flight in 3D, or click “→ Burnout” / “→ Instability” to jump to the key moments.', 'Appuyez sur ▶ dans la barre de lecture pour rejouer le vol en 3D, ou cliquez sur « → Burnout » / « → Instabilité » pour aller aux moments clés.'),
  t(`Open ${K('ui.tab.telemetry')} to analyse the curves, then export the gains with ${K('ui.btn.exportH')}.`, `Ouvrez ${K('ui.tab.telemetry')} pour analyser les courbes, puis exportez les gains avec ${K('ui.btn.exportH')}.`),
]));
c.push(box('tip', t('Whenever you change a parameter, press Enter or leave the field: the rocket summary updates immediately. Gains and simulation are recomputed the next time you click the buttons.',
  'Après toute modification d’un paramètre, appuyez sur Entrée ou quittez le champ : le résumé de la fusée se met à jour aussitôt. Gains et simulation sont recalculés au prochain clic sur les boutons.')));

// ---------- 5. Rocket
c.push(H1(t('5. Importing the rocket', '5. Importer la fusée')));
c.push(...fig('panel_rocket_motor.png', 270, 'Sections 1 (rocket) and 2 (motor)', 'Sections 1 (fusée) et 2 (moteur)'));
c.push(P(t(`In section ${K('ui.sec.rocket')}:`, `Dans la section ${K('ui.sec.rocket')} :`)));
c.push(B(t(`${K('ui.cfg.importRocket')} opens an OpenRocket (.ork) or RockSim (.rkt) file. Nose cone, body tubes, transitions, fins (trapezoidal, elliptical, free-form), inner tubes and motor mount, rings, bulkheads, mass components, parachutes, shock cords and launch lugs are read, with material densities and mass/CG overrides.`,
  `${K('ui.cfg.importRocket')} ouvre un fichier OpenRocket (.ork) ou RockSim (.rkt). Ogive, tubes, transitions, ailerons (trapézoïdaux, elliptiques, libres), tubes internes et porte-moteur, bagues, cloisons, masses, parachutes, sangles et tubes de guidage sont lus, avec les densités des matériaux et les surcharges de masse/CG.`)));
c.push(B(t(`${K('ui.cfg.demo')} reloads the demonstration rocket.`, `${K('ui.cfg.demo')} recharge la fusée de démonstration.`)));
c.push(B(t('If the .ork file declares a motor (e.g. AeroTech F10) it is selected automatically when available.', 'Si le fichier .ork déclare un moteur (ex. AeroTech F10), il est sélectionné automatiquement s’il est disponible.')));
c.push(H2(t('5.1 Reading the rocket summary', '5.1 Lire le résumé de la fusée')));
c.push(table([t('Line', 'Ligne'), t('Meaning', 'Signification')], [
  ['L, Ø', t('Overall length and reference (maximum) diameter.', 'Longueur totale et diamètre de référence (maximal).')],
  [t('Mass a → b', 'Masse a → b'), t('Lift-off mass → mass after burnout (propellant consumed).', 'Masse au décollage → masse après combustion.')],
  [t('CG a → b, CP', 'CG a → b, CP'), t('Centre of gravity at lift-off and at burnout, and centre of pressure (mm from the nose tip).', 'Centre de gravité au décollage et au burnout, centre de poussée (mm depuis la pointe).')],
  [t('Static margin', 'Marge statique'), t('Static margin in calibres. “⚠ UNSTABLE” means the CP is ahead of the CG.', 'Marge statique en calibres. « ⚠ INSTABLE » signifie que le CP est devant le CG.')],
  ['Iyy, Ixx', t('Pitch/yaw and roll moments of inertia: they set how fast the rocket reacts.', 'Inerties de tangage/lacet et de roulis : elles fixent la réactivité de la fusée.')],
  [t('TVC lever arm', 'Bras de levier TVC'), t('Distance from the gimbal pivot to the CG: the longer, the more control authority.', 'Distance du pivot du cardan au CG : plus il est long, plus l’autorité est grande.')],
], [2400, 7238]));
c.push(box('tip', t('Compare mass, CG and CP with the values shown by OpenRocket or RockSim. A large difference usually means a missing component or a density/unit issue (especially with RockSim files). Import warnings are listed in the Report tab.',
  'Comparez masse, CG et CP avec les valeurs d’OpenRocket ou RockSim. Un écart important signale souvent un composant manquant ou un problème de densité/unité (surtout avec RockSim). Les avertissements d’import figurent dans l’onglet Rapport.')));

// ---------- 6. Motor
c.push(H1(t('6. Choosing the motor', '6. Choisir le moteur')));
c.push(P(t(`Section ${K('ui.sec.motor')} offers three ways to select a motor. The thrust curve of the selected motor is plotted below the list.`, `La section ${K('ui.sec.motor')} propose trois façons de choisir un moteur. La courbe de poussée du moteur sélectionné est tracée sous la liste.`)));
c.push(table([t('Method', 'Méthode'), t('How', 'Comment'), t('Comment', 'Commentaire')], [
  [t('Built-in list', 'Liste intégrée'), t('Drop-down list', 'Liste déroulante'), t('AeroTech F10, G8ST, H13ST, I49N, Cesaroni Pro29/Pro38 long burn. Marked “(approx.)”: synthetic curves for early studies only.', 'AeroTech F10, G8ST, H13ST, I49N, Cesaroni Pro29/Pro38 longue combustion. Marqués « (approx.) » : courbes synthétiques pour une première étude uniquement.')],
  [t('Local file', 'Fichier local'), K('ui.cfg.importMotor'), t('RASP (.eng, several motors per file allowed) or RockSim (.rse, with mass curve).', 'RASP (.eng, plusieurs moteurs par fichier) ou RockSim (.rse, avec courbe de masse).')],
  ['thrustcurve.org', t('Type a name (F10, G8ST, H13…) and click “thrustcurve.org”', 'Tapez un nom (F10, G8ST, H13…) et cliquez sur « thrustcurve.org »'), t('Searches the public database, then downloads the official certified curve of the motor you pick. Internet required.', 'Interroge la base publique puis télécharge la courbe officielle certifiée du moteur choisi. Internet requis.')],
], [2000, 3200, 4438]));
c.push(box('warn', t('Always use an official curve (file or thrustcurve.org) before relying on gains for a real flight. The built-in curves only have realistic orders of magnitude.',
  'Utilisez toujours une courbe officielle (fichier ou thrustcurve.org) avant de vous fier aux gains pour un vol réel. Les courbes intégrées n’ont que des ordres de grandeur réalistes.')));

// ---------- 7. Actuators
c.push(H1(t('7. Configuring the actuators', '7. Configurer les actionneurs')));
c.push(...fig('panel_actuators.png', 260, 'Section 3 in hybrid mode (TVC + canards)', 'Section 3 en mode hybride (TVC + canards)'));
c.push(H2(t('7.1 Control modes', '7.1 Modes de contrôle')));
c.push(table([t('Mode (on screen)', 'Mode (à l’écran)'), t('Controls', 'Contrôle'), t('When to use it', 'Quand l’utiliser')], [
  [K('mode.NONE'), t('Nothing', 'Rien'), t('Reference flight: shows how fast the uncontrolled rocket diverges.', 'Vol de référence : montre la vitesse de divergence sans contrôle.')],
  [K('mode.TVC'), t('Pitch & yaw during the burn', 'Tangage et lacet pendant la combustion'), t('Finless rockets. No authority after burnout, roll cannot be controlled with a single motor.', 'Fusées sans ailerons. Aucune autorité après l’extinction, roulis non contrôlable avec un seul moteur.')],
  [K('mode.FINS'), t('Pitch, yaw & roll', 'Tangage, lacet et roulis'), t('Effective at speed only; weak just off the launch rail.', 'Efficaces seulement en vitesse ; faibles en sortie de rampe.')],
  [K('mode.HYBRID'), t('Everything', 'Tout'), t('TVC at low speed, fins take over after burnout and control roll. Most robust option.', 'TVC à basse vitesse, gouvernes en relais après l’extinction et pour le roulis. Option la plus robuste.')],
], [3000, 2400, 4238]));
c.push(H2(t('7.2 Gimbal (TVC) parameters', '7.2 Paramètres du cardan (TVC)')));
c.push(table([t('Field', 'Champ'), t('Typical value', 'Valeur typique'), t('Description', 'Description')], [
  [K('ui.cfg.tvc.pivot'), t('empty', 'vide'), t('Gimbal pivot position from the nose tip. Empty = top of the motor.', 'Position du pivot depuis la pointe. Vide = haut du moteur.')],
  [K('ui.cfg.tvc.max'), '5–10', t('Mechanical limit of each axis.', 'Limite mécanique de chaque axe.')],
  [K('ui.cfg.servoSpeed'), '200–600', t('Slew-rate limit, referred to the motor angle.', 'Vitesse maximale, ramenée à l’angle moteur.')],
  [K('ui.cfg.latency'), '10–30', t('IMU + computation + PWM delay. Strongly limits achievable gains.', 'Retard IMU + calcul + PWM. Limite fortement les gains atteignables.')],
  [K('ui.cfg.tvc.tau'), '10–20', t('Small-signal response of the servo.', 'Réponse du servo en petits signaux.')],
  [K('ui.cfg.tvc.misalign'), '0–0.5', t('Mounting error, to test robustness.', 'Erreur de montage, pour tester la robustesse.')],
], [3400, 1500, 4738]));
c.push(H2(t('7.3 Movable fin parameters', '7.3 Paramètres des gouvernes')));
c.push(P(t('Four identical surfaces arranged in a cross. Geometry fields are in millimetres; leading-edge position is measured from the nose tip. Placed ahead of the CG they act as canards (destabilising, but effective); behind the CG they act as tail fins (they also add passive stability). The software handles the sign automatically.',
  'Quatre surfaces identiques disposées en croix. La géométrie est en millimètres ; la position du bord d’attaque est mesurée depuis la pointe. Placées devant le CG ce sont des canards (déstabilisants mais efficaces) ; derrière le CG ce sont des gouvernes arrière (qui ajoutent de la stabilité passive). Le logiciel gère le signe automatiquement.')));
c.push(table([t('Field', 'Champ'), t('Description', 'Description')], [
  [K('ui.cfg.fin.le'), t('Axial position of the root leading edge.', 'Position axiale du bord d’attaque à l’emplanture.')],
  [t('Root chord, Tip chord, Span, Sweep', 'Corde emplanture / saumon, Envergure, Flèche'), t('Root chord, tip chord, span and sweep of one surface.', 'Corde à l’emplanture, au saumon, envergure et flèche d’une surface.')],
  [t('Max deflection, Servo speed, Latency', 'Débattement max, Vitesse servo, Latence'), t('Same meaning as for the gimbal.', 'Même signification que pour le cardan.')],
  [K('ui.cfg.fin.mass'), t('Added to the mass model at the fin position.', 'Ajoutée au modèle massique à l’emplacement des gouvernes.')],
  [K('ui.cfg.fin.profile'), t('Flat plate, symmetric airfoil or double wedge: changes lift efficiency and drag.', 'Plaque plane, profil symétrique ou double dièdre : modifie l’efficacité et la traînée.')],
], [3400, 6238]));

// ---------- 8. Environment
c.push(H1(t('8. Environment and simulation settings', '8. Environnement et simulation')));
c.push(...fig('panel_env_tuner.png', 250, 'Environment and auto-tuner sections', 'Sections Environnement et Auto-tuner'));
c.push(table([t('Field', 'Champ'), t('Default', 'Défaut'), t('Description', 'Description')], [
  [K('ui.cfg.env.wind'), '2', t('Mean wind at 10 m; increases with altitude (1/7 power law).', 'Vent moyen à 10 m ; augmente avec l’altitude (loi en puissance 1/7).')],
  [K('ui.cfg.env.windFrom'), '270', t('Meteorological direction (270 = from the West).', 'Direction météo (270 = vent d’Ouest).')],
  [K('ui.cfg.env.turb'), '0', t('Random turbulence intensity (0.5–2 for gusty days).', 'Intensité de turbulence aléatoire (0,5 à 2 par temps agité).')],
  [t('1-cos gust / Gust start', 'Rafale 1-cos / Début rafale'), '0 / 1 s', t('Discrete side gust amplitude and start time: a classic robustness test.', 'Amplitude et instant d’une rafale latérale : test de robustesse classique.')],
  [t('Rail length / Rail tilt', 'Longueur / Inclinaison rampe'), '1 m / 0°', t('Launch rail length and tilt from vertical.', 'Longueur de rampe et inclinaison par rapport à la verticale.')],
  [K('ui.cfg.env.tipoff'), '3', t('Pitch rate disturbance given when leaving the rail.', 'Perturbation de tangage appliquée en sortie de rampe.')],
  [K('ui.cfg.env.rate'), '500', t('Flight computer loop frequency (physics is always 1 kHz).', 'Fréquence de la boucle de l’ordinateur de vol (la physique tourne toujours à 1 kHz).')],
  [K('ui.cfg.env.gyro'), '0', t('Sensor noise added to measured rates.', 'Bruit capteur ajouté aux vitesses mesurées.')],
  [K('ui.cfg.env.site'), '0', t('Launch site altitude (air density).', 'Altitude du site (densité de l’air).')],
  [K('ui.cfg.env.rollAsym'), '2e-5', t('Small manufacturing asymmetry that makes a finless rocket spin.', 'Petite asymétrie de fabrication qui fait tourner une fusée sans ailerons.')],
], [3600, 1300, 4738]));

// ---------- 9. Auto-tuner
c.push(H1(t('9. Auto-tuner and stability criteria', '9. Auto-tuner et critères de stabilité')));
c.push(P(t('The auto-tuner first computes a nominal vertical trajectory, then, every 0.1 s, a simplified model of the rocket’s rotation: an instability term a (how fast the rocket would tip over), a control authority b (how much angular acceleration one radian of deflection produces) and a damping term c. Gains are computed for each point and checked against the latency and servo dynamics so that the phase and gain margins stay acceptable.',
  'L’auto-tuner calcule d’abord une trajectoire verticale nominale, puis, toutes les 0,1 s, un modèle simplifié de la rotation de la fusée : un terme d’instabilité a (vitesse à laquelle la fusée basculerait), une autorité de commande b (accélération angulaire produite par un radian de braquage) et un amortissement c. Les gains sont calculés pour chaque point et vérifiés vis-à-vis de la latence et des servos pour garder des marges de phase et de gain acceptables.')));
c.push(table([t('Field', 'Champ'), t('Default', 'Défaut'), t('Effect', 'Effet')], [
  [K('ui.cfg.tun.method'), 'LQR', t('LQR (optimal, recommended) or pole placement (direct choice of damping).', 'LQR (optimal, recommandé) ou placement de pôles (choix direct de l’amortissement).')],
  [K('ui.cfg.tun.maxAngle'), '3', t('Smaller = stiffer attitude holding, larger deflections.', 'Plus petit = tenue d’attitude plus raide, braquages plus forts.')],
  [K('ui.cfg.tun.maxRate'), '30', t('Smaller = more damping.', 'Plus petit = plus d’amortissement.')],
  [K('ui.cfg.tun.usage'), '0.5', t('Share of δmax used for nominal corrections; the rest is a margin for gusts.', 'Part de δmax utilisée pour les corrections nominales ; le reste est une marge pour les rafales.')],
  [K('ui.cfg.tun.damping'), '0.75', t('Pole placement only.', 'Placement de pôles uniquement.')],
  [K('ui.cfg.tun.pm'), '40', t('Robustness target taking the latency into account.', 'Objectif de robustesse tenant compte de la latence.')],
  [K('ui.cfg.tun.step'), '0.1', t('Spacing of the gain table points.', 'Espacement des points de la table de gains.')],
  [K('ui.cfg.tun.byVel'), t('off', 'non'), t('Index the table by airspeed instead of time.', 'Indexer la table par la vitesse au lieu du temps.')],
  [t('Tilt / angle-of-attack / angular rate criteria', 'Critères inclinaison / incidence / vitesse angulaire'), '25° / 20° / 360°/s', t('Thresholds that define the loss of stability (checked before apogee). The first one crossed gives t_instable and z_instable.', 'Seuils définissant la perte de stabilité (avant l’apogée). Le premier franchi donne t_instable et z_instable.')],
], [3600, 1300, 4738]));

// ---------- 10. Gains
c.push(H1(t('10. Computing the gains (Gains tab)', '10. Calculer les gains (onglet Gains)')));
c.push(P(t(`Click ${K('ui.btn.tune')}. The ${K('ui.tab.gains')} tab shows the schedule table (top) and two charts (bottom).`, `Cliquez sur ${K('ui.btn.tune')}. L’onglet ${K('ui.tab.gains')} affiche la table de séquencement (en haut) et deux graphiques (en bas).`)));
c.push(...fig('05_gains.png', 620, 'Gain schedule table and charts', 'Table de séquencement et graphiques'));
c.push(table([t('Column', 'Colonne'), t('Meaning', 'Signification')], [
  ['t, V, Mach, q, F', t('Time, speed, Mach number, dynamic pressure and thrust of the operating point.', 'Temps, vitesse, Mach, pression dynamique et poussée du point de fonctionnement.')],
  [t('Iyy, Margin', 'Iyy, Marge'), t('Pitch inertia and static margin at that instant.', 'Inertie de tangage et marge statique à cet instant.')],
  ['a, b', t('Instability (a > 0 = tips over) and control authority. Control is guaranteed while b × δmax is clearly larger than a × a few degrees.', 'Instabilité (a > 0 = bascule) et autorité. Le contrôle est garanti tant que b × δmax reste nettement supérieur à a × quelques degrés.')],
  ['Kp, Ki, Kd', t('Pitch and yaw PID gains (dimensionless ratios: identical whether angles are in degrees or radians).', 'Gains PID tangage et lacet (rapports sans dimension : identiques en degrés ou en radians).')],
  [t('Kp roll, Kd roll', 'Kp roulis, Kd roulis'), t('Roll gains (fins only).', 'Gains de roulis (gouvernes uniquement).')],
  [t('ωn, PM, GM, Delay margin', 'ωn, MP, MG, Marge retard'), t('Closed-loop frequency, phase margin, gain margin and additional delay tolerated.', 'Pulsation en boucle fermée, marge de phase, marge de gain et retard supplémentaire toléré.')],
  [t('Note', 'Note'), t('OK, “low phase margin”, “limited authority (…)”, “TVC without thrust”, “insufficient authority”…', 'OK, « marge de phase faible », « autorité limitée », « TVC sans poussée »…')],
], [2600, 7038]));
c.push(P(t('Row colours: **red** = no guaranteed control at that point; **orange** = controllable but phase margin below 30° or unstable with latency. A spike of Kp at the very end of the burn is normal: thrust falls to zero so the gains must grow to keep the same effect.',
  'Couleurs des lignes : **rouge** = contrôle non garanti à ce point ; **orange** = contrôlable mais marge de phase < 30° ou instable avec la latence. Un pic de Kp en toute fin de combustion est normal : la poussée tombe à zéro, les gains doivent augmenter pour garder le même effet.')));

// ---------- 11. 3D
c.push(H1(t('11. Simulating and viewing the flight (3D tab)', '11. Simuler et visualiser le vol (onglet Vol 3D)')));
c.push(P(t(`Click ${K('ui.btn.simulate')}. If the gains are not yet computed, they are computed first. The rocket moves live in the 3D view during the computation; ${K('ui.btn.stop')} cancels it.`, `Cliquez sur ${K('ui.btn.simulate')}. Si les gains ne sont pas encore calculés, ils le sont d’abord. La fusée bouge en direct dans la vue 3D pendant le calcul ; ${K('ui.btn.stop')} l’interrompt.`)));
c.push(H2(t('11.1 The 3D view', '11.1 La vue 3D')));
c.push(...fig('06_3d_powered.png', 560, 'Powered flight: the gimbal keeps the rocket vertical', 'Phase propulsée : le cardan maintient la fusée verticale'));
c.push(B(t('**Mouse**: drag to rotate around the rocket, wheel to zoom.', '**Souris** : glisser pour tourner autour de la fusée, molette pour zoomer.')));
c.push(B(t('**Ground grid**: fixed in space; red axis = East, green axis = North, yellow line = vertical (set-point).', '**Grille au sol** : fixe ; axe rouge = Est, axe vert = Nord, ligne jaune = verticale (consigne).')));
c.push(B(t('**Arrows**: red = thrust (ends at the nozzle, tilts with the gimbal), blue = aerodynamic normal force applied at the CP, green = air velocity drawn from the nose.', '**Flèches** : rouge = poussée (se termine à la tuyère, s’incline avec le cardan), bleu = force normale aérodynamique au CP, vert = vitesse air depuis l’ogive.')));
c.push(B(t('**Animated parts**: the motor rotates around its pivot; movable fins (cyan) rotate around their hinge.', '**Pièces animées** : le moteur tourne autour de son pivot ; les gouvernes (cyan) autour de leur axe.')));
c.push(...fig('hud_zoom.png', 400, 'HUD detail', 'Détail du HUD'));
c.push(H2(t('11.2 Playback bar', '11.2 Barre de lecture')));
c.push(...fig('playback_zoom.png', 600, 'Playback bar and status bar', 'Barre de lecture et barre d’état'));
c.push(table([t('Control', 'Commande'), t('Action', 'Action')], [
  ['▶ / ❚❚', t('Play / pause the replay.', 'Lecture / pause.')],
  ['x0.25 … x5', t('Replay speed relative to real time.', 'Vitesse de lecture par rapport au temps réel.')],
  [t('Slider', 'Curseur'), t('Drag to any instant: 3D view, detail panel and chart cursors follow.', 'Glisser vers n’importe quel instant : vue 3D, panneau de détail et curseurs des graphiques suivent.')],
  [t('→ Burnout / → Instability', '→ Burnout / → Instabilité'), t('Jump to motor burnout / to the detected loss of stability.', 'Aller à l’extinction moteur / à la perte de stabilité détectée.')],
], [3000, 6638]));
c.push(...fig('07_3d_instability.png', 560, 'Just after the loss of stability (TVC only, 0.6 s after burnout)', 'Juste après la perte de stabilité (TVC seul, 0,6 s après l’extinction)'));
c.push(P(t('In this picture the motor has stopped (no red arrow); the aerodynamic force (blue) acts ahead of the CG and makes the rocket tip over. The angle of attack is 30° and the HUD phase is “Coast”.',
  'Sur cette image le moteur est éteint (pas de flèche rouge) ; la force aérodynamique (bleue) agit devant le CG et fait basculer la fusée. L’incidence atteint 30° et la phase affichée est « Balistique ».')));

// ---------- 12. Telemetry
c.push(H1(t('12. Analysing the telemetry', '12. Analyser la télémétrie')));
c.push(...fig('08_telemetry.png', 620, 'Telemetry dashboard (TVC flight)', 'Tableau de bord de télémétrie (vol TVC)'));
c.push(table([t('Chart', 'Graphique'), t('What to look at', 'Ce qu’il faut regarder')], [
  [t('Altitude z(t)', 'Altitude z(t)'), t('Apogee and shape of the trajectory.', 'Apogée et forme de la trajectoire.')],
  [t('Vertical speed', 'Vitesse verticale'), t('Vertical speed and airspeed; a sudden drop of v_z after burnout reveals tumbling.', 'Vitesse verticale et vitesse air ; une chute brutale de v_z après le burnout révèle un basculement.')],
  [t('Mach and dynamic pressure', 'Mach et pression dynamique'), t('Fin effectiveness grows with q.', 'L’efficacité des gouvernes croît avec q.')],
  [t('Pitch / yaw vs set-point', 'Tangage / lacet vs consigne'), t('Should stay close to 0° while controlled.', 'Doivent rester proches de 0° tant que le contrôle agit.')],
  [t('Roll', 'Roulis'), t('Roll angle (±180°) and roll rate. A sawtooth means continuous spinning (TVC only).', 'Angle (±180°) et vitesse de roulis. Une dent de scie signifie une rotation continue (TVC seul).')],
  [t('Actuator commands', 'Commande actionneurs'), t('Commanded and actual gimbal angles, fin 1, and ±δmax limits. Curves touching the limits = saturation.', 'Angles du cardan commandés et réels, gouverne 1, limites ±δmax. Courbes collées aux limites = saturation.')],
  [t('Dynamic static margin', 'Marge statique dynamique'), t('Evolution of the static margin as the CG moves and Mach changes.', 'Évolution de la marge statique avec le déplacement du CG et le Mach.')],
  [t('Angle of attack α and tilt', 'Incidence α et inclinaison'), t('The clearest indicator of the loss of control.', 'L’indicateur le plus clair de la perte de contrôle.')],
], [3000, 6638]));
c.push(P(t('Vertical lines: **yellow** = current playback instant; **grey dashed** = burnout and apogee; **red dashed** = loss of stability. All charts share the same time axis.',
  'Lignes verticales : **jaune** = instant de lecture ; **gris pointillé** = extinction et apogée ; **rouge pointillé** = perte de stabilité. Tous les graphiques partagent le même axe de temps.')));

// ---------- 13. Report
c.push(H1(t('13. Report', '13. Rapport')));
c.push(...fig('09_report.png', 600, 'Text report', 'Rapport texte'));
c.push(P(t('The Report tab gathers, in plain text that you can copy: the flight results (apogee, max speed, Mach, max q and acceleration, rail exit speed, burnout, maximum tilt, TVC saturation, t_instable / z_instable and cause, flight duration and landing distance), all warnings, the chronological list of events, the auto-tuner summary and the detailed component list of the rocket with the aerodynamic contributions.',
  'L’onglet Rapport regroupe, en texte copiable : les résultats du vol (apogée, vitesse et Mach max, q et accélération max, vitesse de sortie de rampe, extinction, inclinaison max, saturation TVC, t_instable / z_instable et cause, durée de vol, distance d’impact), tous les avertissements, la liste chronologique des événements, le résumé de l’auto-tuner et la liste détaillée des composants avec les contributions aérodynamiques.')));
c.push(box('note', t('Warnings worth reading: low rail exit speed (typical of long-burn motors), roll drift estimate in TVC-only mode, limited authority, TVC saturation, transonic approximation above Mach 0.8.',
  'Avertissements à lire : vitesse de sortie de rampe faible (typique des moteurs longue combustion), dérive de roulis estimée en TVC seul, autorité limitée, saturation TVC, approximation transsonique au-delà de Mach 0,8.')));

// ---------- 14. Export
c.push(H1(t('14. Exporting to the flight computer', '14. Exporter vers l’ordinateur de vol')));
c.push(...fig('buttons_zoom.png', 300, 'Action and export buttons', 'Boutons d’action et d’export'));
c.push(table([t('Button', 'Bouton'), t('File', 'Fichier'), t('Content', 'Contenu')], [
  [K('ui.btn.exportH'), 'gains_tvc.h', t('C/C++ header for Arduino, Teensy, ESP32, STM32: gain tables, actuator limits, burn time and an inline `gains_lookup()` interpolation function.', 'En-tête C/C++ pour Arduino, Teensy, ESP32, STM32 : tables de gains, limites d’actionneurs, durée de combustion et fonction d’interpolation `gains_lookup()`.')],
  [K('ui.btn.exportJson'), 'gains_tvc.json', t('Same data plus the linear model and margins at each point, for scripts or your own tools.', 'Mêmes données plus le modèle linéaire et les marges à chaque point, pour vos scripts ou outils.')],
  [K('ui.btn.exportCsv'), t('telemetry.csv', 'telemetrie.csv'), t('Full simulated telemetry (100 Hz, “;” separator) to compare with real flight logs in a spreadsheet.', 'Télémétrie simulée complète (100 Hz, séparateur « ; ») pour comparer aux enregistrements réels dans un tableur.')],
], [2400, 1900, 5338]));
c.push(H2(t('14.1 Using the header in your firmware', '14.1 Utiliser l’en-tête dans le firmware')));
c.push(P(t('Control law, per axis: δ = Kp·e + Ki·∫e·dt − Kd·gyro, where e is the angle to correct (set-point = vertical) and gyro the measured rate of the same axis. Example:', 'Loi de commande, par axe : δ = Kp·e + Ki·∫e·dt − Kd·gyro, où e est l’angle à corriger (consigne = verticale) et gyro la vitesse angulaire mesurée sur le même axe. Exemple :')));
c.push(...code([
  '#include "gains_tvc.h"',
  '',
  'float t = (micros() - tLaunchUs) * 1e-6f;          // ' + t('time since lift-off', 'temps depuis le décollage'),
  'GainSet g = gains_lookup(t);                       // ' + t('interpolated gains', 'gains interpolés'),
  'float dPitch = g.kp * ePitch + g.ki * intPitch - g.kd * gyroPitch;',
  'dPitch = constrain(dPitch, -TVC_MAX_DEFLECTION_DEG, TVC_MAX_DEFLECTION_DEG);',
  'if (t > MOTOR_BURN_TIME_S) dPitch = 0;              // ' + t('no thrust: gimbal to neutral', 'plus de poussée : cardan au neutre'),
]));
c.push(P(t('A complete example sketch is provided in `examples/firmware/tvc_controller/tvc_controller.ino` (anti-windup, fixed loop rate, servo lock when CTRL_OK = 0). Run the flight computer at the same loop rate as in the simulation.',
  'Un sketch complet est fourni dans `examples/firmware/tvc_controller/tvc_controller.ino` (anti-windup, fréquence fixe, verrouillage des servos quand CTRL_OK = 0). Faites tourner l’ordinateur de vol à la même fréquence que dans la simulation.')));

// ---------- 15. CLI
c.push(H1(t('15. Command line', '15. Ligne de commande')));
c.push(P(t('`RocketSim-CLI.exe` (or `java -jar rocket-core.jar`) runs the whole chain without a window: summary of the rocket and motor, gain table, events and flight results, and exports. Useful for batch studies. In a Windows console type `chcp 65001` first so that accents display correctly.',
  '`RocketSim-CLI.exe` (ou `java -jar rocket-core.jar`) exécute toute la chaîne sans fenêtre : résumé de la fusée et du moteur, table de gains, événements, résultats du vol et exports. Pratique pour des études en série. Dans une console Windows, tapez d’abord `chcp 65001` pour afficher correctement les accents.')));
c.push(...code(['RocketSim-CLI.exe --rocket my_rocket.ork --motor F10 --mode HYBRID --fin-x 0.16 ^', '                  --wind 3 --export-h gains_tvc.h --csv flight.csv']));
c.push(table([t('Option', 'Option'), t('Description', 'Description')], [
  ['--rocket <file>', t('.ork or .rkt (default: demonstration rocket)', '.ork ou .rkt (défaut : fusée de démonstration)')],
  ['--motor <name|file>', t('Motor name (F10…) or .eng/.rse file', 'Nom du moteur (F10…) ou fichier .eng/.rse')],
  ['--list-motors', t('List the built-in motors', 'Liste les moteurs intégrés')],
  ['--lang en|fr|es|de|it', t('Output language (default: system language)', 'Langue des messages (défaut : langue du système)')],
  ['--mode TVC|FINS|HYBRID|NONE', t('Control mode', 'Mode de contrôle')],
  ['--tvc-max, --slew, --latency, --pivot', t('Gimbal: degrees, °/s, seconds, metres from nose', 'Cardan : degrés, °/s, secondes, mètres depuis la pointe')],
  ['--fin-x, --fin-root, --fin-tip, --fin-span, --fin-max', t('Movable fins (metres, degrees)', 'Gouvernes (mètres, degrés)')],
  ['--wind, --turbulence, --rail, --rail-angle, --rate, --tipoff', t('Environment and loop rate', 'Environnement et fréquence de boucle')],
  ['--tuner LQR|POLE, --by-velocity', t('Tuning method and schedule index', 'Méthode de réglage et index de la table')],
  ['--mass <kg>@<x m>', t('Extra masses, e.g. 0.05@0.12,0.02@0.4', 'Masses additionnelles, ex. 0.05@0.12,0.02@0.4')],
  ['--export-h, --export-json, --csv', t('Output files', 'Fichiers de sortie')],
], [4200, 5438]));

// ---------- 16. Worked examples
c.push(H1(t('16. Worked examples', '16. Exemples commentés')));
c.push(P(t('Demonstration rocket (Ø 54 mm, no fins, 600 g), AeroTech F10, wind 2 m/s, default settings.', 'Fusée de démonstration (Ø 54 mm, sans ailerons, 600 g), AeroTech F10, vent 2 m/s, réglages par défaut.')));
c.push(table([t('Scenario', 'Scénario'), t('Result', 'Résultat'), t('Lesson', 'Enseignement')], [
  [t('Passive (no control)', 'Passif (sans contrôle)'), t('Loss of stability at t = 1.5 s, z = 17 m; apogee only 41 m.', 'Perte de stabilité à t = 1,5 s, z = 17 m ; apogée de 41 m seulement.'), t('Active control is mandatory.', 'Le contrôle actif est indispensable.')],
  [t('TVC only', 'TVC seul'), t('Tilt < 1.2° during the whole burn; loss of stability at t = 7.97 s, z = 287 m (0.57 s after burnout); apogee 359 m. The rocket spins in roll.', 'Inclinaison < 1,2° pendant toute la combustion ; perte de stabilité à t = 7,97 s, z = 287 m (0,57 s après l’extinction) ; apogée 359 m. La fusée tourne en roulis.'), t('TVC alone cannot protect the coast phase.', 'Le TVC seul ne protège pas la phase balistique.')],
  [t('Canards only (fins at 160 mm)', 'Canards seuls (à 160 mm)'), t('Lost at t = 1.7 s, z = 18 m: leaving the rail at 7 m/s, the fins have almost no authority.', 'Perdue à t = 1,7 s, z = 18 m : sortie de rampe à 7 m/s, les gouvernes n’ont presque aucune autorité.'), t('Fins alone need speed (long rail or fast motor).', 'Les gouvernes seules exigent de la vitesse (rampe longue ou moteur vif).')],
  [t('Hybrid TVC + canards', 'Hybride TVC + canards'), t('Stable flight up to apogee (≈ 329 m), roll held.', 'Vol stable jusqu’à l’apogée (≈ 329 m), roulis tenu.'), t('Best combination for long-burn finless rockets.', 'Meilleure combinaison pour une fusée sans ailerons à moteur longue combustion.')],
], [2300, 4300, 3038]));
c.push(...fig('10_3d_hybrid.png', 540, 'Hybrid mode after burnout: the canards (cyan) keep the rocket vertical', 'Mode hybride après l’extinction : les canards (cyan) maintiennent la fusée verticale'));
c.push(...fig('11_telemetry_hybrid.png', 600, 'Hybrid mode telemetry: attitude held until apogee', 'Télémétrie en mode hybride : attitude tenue jusqu’à l’apogée'));
c.push(H2(t('16.1 What to change if stability is lost', '16.1 Que modifier en cas de perte de stabilité')));
c.push(B(t('**During the burn**: reduce latency, increase the loop rate, increase δmax, move the pivot further aft (longer lever arm) or move mass forward (CG ahead).', '**Pendant la combustion** : réduire la latence, augmenter la fréquence de boucle, augmenter δmax, reculer le pivot (bras de levier plus long) ou avancer des masses (CG plus en avant).')));
c.push(B(t('**After burnout**: add movable fins (hybrid mode), add small fixed fins, or deploy the recovery system before the predicted t_instable.', '**Après l’extinction** : ajouter des gouvernes (mode hybride), de petits ailerons fixes, ou déclencher la récupération avant le t_instable prévu.')));
c.push(B(t('**Saturation**: if the actuator curves touch ±δmax, the rocket is too unstable for the hardware – reduce the instability (CG forward) rather than the gains.', '**Saturation** : si les courbes d’actionneurs touchent ±δmax, la fusée est trop instable pour le matériel – réduisez l’instabilité (CG en avant) plutôt que les gains.')));

// ---------- 17. Troubleshooting
c.push(H1(t('17. Troubleshooting', '17. Dépannage')));
c.push(table([t('Symptom', 'Symptôme'), t('Cause / solution', 'Cause / solution')], [
  [t('The 3D view is black or empty', 'La vue 3D est noire ou vide'), t('Graphics driver without 3D support. Update the driver; on a virtual machine enable 3D acceleration.', 'Pilote graphique sans 3D. Mettez à jour le pilote ; sur une machine virtuelle, activez l’accélération 3D.')],
  [t('“Import error” when opening a file', '« Erreur d’import » à l’ouverture'), t('File is not an OpenRocket/RockSim document, or is damaged. Re-save it from OpenRocket.', 'Fichier non OpenRocket/RockSim ou endommagé. Réenregistrez-le depuis OpenRocket.')],
  [t('Mass or CG differs from OpenRocket', 'Masse ou CG différents d’OpenRocket'), t('Check the Report warnings (ignored components, unknown radius). Use mass overrides in OpenRocket for complex parts.', 'Consultez les avertissements du rapport (composants ignorés, rayon inconnu). Utilisez des surcharges de masse dans OpenRocket pour les pièces complexes.')],
  [t('“thrustcurve.org unreachable”', '« thrustcurve.org inaccessible »'), t('No Internet or proxy. Download the .eng file in a browser and use “Import .eng / .rse…”.', 'Pas d’Internet ou proxy. Téléchargez le .eng avec un navigateur et utilisez « Importer .eng / .rse… ».')],
  [t('Field outlined in red', 'Champ entouré de rouge'), t('Invalid number. Use digits with “.” or “,” as decimal separator.', 'Nombre invalide. Utilisez des chiffres avec « . » ou « , » comme séparateur décimal.')],
  [t('Many orange rows in the Gains tab', 'Nombreuses lignes orange dans Gains'), t('Latency too high for this rocket: reduce latency or raise the loop rate.', 'Latence trop élevée pour cette fusée : réduisez-la ou augmentez la fréquence de boucle.')],
  [t('Accents garbled in RocketSim-CLI', 'Accents illisibles dans RocketSim-CLI'), t('Type `chcp 65001` in the console before running.', 'Tapez `chcp 65001` dans la console avant de lancer.')],
], [3400, 6238]));

// ---------- 18. Limitations
c.push(H1(t('18. Limitations and safety', '18. Limites et sécurité')));
c.push(B(t('Built-in motor curves are approximate; use official curves for real flights.', 'Les courbes moteur intégrées sont approximatives ; utilisez des courbes officielles pour un vol réel.')));
c.push(B(t('The transonic and supersonic aerodynamics are approximate (warning above Mach 0.8).', 'L’aérodynamique transsonique et supersonique est approximative (avertissement au-delà de Mach 0,8).')));
c.push(B(t('Multi-stage rockets and booster pods are simulated as a single body; there is no stage separation.', 'Les fusées multi-étages et les boosters sont simulés comme un seul corps, sans séparation.')));
c.push(B(t('The flight computer’s attitude estimate is ideal (optional gyro noise and bias only); real sensor fusion errors are not simulated.', 'L’estimation d’attitude de l’ordinateur de vol est idéale (bruit et biais gyro optionnels uniquement) ; les erreurs réelles de fusion de capteurs ne sont pas simulées.')));
c.push(B(t('For RockSim files, check mass and CG after import (unit conventions vary between versions).', 'Pour les fichiers RockSim, vérifiez masse et CG après l’import (les conventions d’unités varient selon les versions).')));
c.push(box('warn', t('RocketSim is a design and learning tool. Gains must be validated on a test bench (static gimbal tests, hardware-in-the-loop) and then by progressive flights, in compliance with the safety code of your national rocketry association and local regulations.',
  'RocketSim est un outil de conception et d’apprentissage. Les gains doivent être validés au banc (essais statiques du cardan, matériel dans la boucle) puis par des vols progressifs, dans le respect du code de sécurité de votre association nationale et de la réglementation locale.')));

// ---------- 19. Glossary
c.push(H1nb(t('19. Glossary', '19. Glossaire')));
c.push(table([t('Term', 'Terme'), t('Definition', 'Définition')], [
  [t('6-DOF / 6-DDL', '6-DOF / 6-DDL'), t('Six degrees of freedom: 3 translations + 3 rotations.', 'Six degrés de liberté : 3 translations + 3 rotations.')],
  [t('Apogee', 'Apogée'), t('Highest point of the trajectory.', 'Point le plus haut de la trajectoire.')],
  [t('Burnout', 'Burnout / extinction'), t('End of motor thrust.', 'Fin de la poussée du moteur.')],
  [t('Calibre', 'Calibre'), t('Unit of length equal to the body diameter.', 'Unité de longueur égale au diamètre du corps.')],
  [t('Dynamic pressure q', 'Pression dynamique q'), t('½ρV²; aerodynamic forces are proportional to it.', '½ρV² ; les forces aérodynamiques lui sont proportionnelles.')],
  ['LQR', t('Linear Quadratic Regulator: optimal control method used to derive the PID gains.', 'Régulateur linéaire quadratique : méthode optimale utilisée pour obtenir les gains PID.')],
  [t('Phase margin', 'Marge de phase'), t('Robustness indicator; 40° or more is comfortable.', 'Indicateur de robustesse ; 40° ou plus est confortable.')],
  [t('Slew rate', 'Vitesse servo (slew rate)'), t('Maximum angular speed of a servo.', 'Vitesse angulaire maximale d’un servo.')],
  [t('Tip-off', 'Tip-off'), t('Rotation disturbance when the rocket leaves the rail.', 'Perturbation de rotation à la sortie de rampe.')],
  [t('Angle of attack α', 'Incidence α'), t('Angle between the rocket axis and the air velocity.', 'Angle entre l’axe de la fusée et la vitesse air.')],
], [2800, 6838]));

// ------------------------------------------------------------------ document
const numberingConfig = [{ reference: 'bullets', levels: [{ level: 0, format: LevelFormat.BULLET, text: '•', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 540, hanging: 270 } } } }] }];
for (let i = 0; i < 12; i++) numberingConfig.push({ reference: 'steps' + i, levels: [{ level: 0, format: LevelFormat.DECIMAL, text: '%1.', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 540, hanging: 360 } } } }] });

const doc = new Document({
  creator: 'RocketSim', title: t('RocketSim 6-DOF – User manual', 'RocketSim 6-DOF – Manuel utilisateur'),
  styles: {
    default: { document: { run: { font: FONT, size: 21 } } },
    paragraphStyles: [
      { id: 'Heading1', name: 'Heading 1', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 34, bold: true, color: DARK },
        paragraph: { spacing: { before: 240, after: 200 }, keepNext: true, outlineLevel: 0,
          border: { bottom: { style: BorderStyle.SINGLE, size: 12, color: ACCENT, space: 4 } } } },
      { id: 'Heading2', name: 'Heading 2', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 26, bold: true, color: ACCENT },
        paragraph: { spacing: { before: 240, after: 120 }, keepNext: true, outlineLevel: 1 } },
      { id: 'Heading3', name: 'Heading 3', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 22, bold: true, color: DARK },
        paragraph: { spacing: { before: 180, after: 80 }, keepNext: true, outlineLevel: 2 } },
    ],
  },
  numbering: { config: numberingConfig },
  sections: [{
    properties: { page: { size: { width: 11906, height: 16838 }, margin: { top: 1134, bottom: 1134, left: 1134, right: 1134 } }, titlePage: true },
    headers: {
      default: new Header({ children: [new Paragraph({ alignment: AlignmentType.RIGHT, children: [new TextRun({ text: t('RocketSim 6-DOF – User manual', 'RocketSim 6-DOF – Manuel utilisateur'), size: 16, color: '888888' })] })] }),
      first: new Header({ children: [new Paragraph({ children: [] })] }),
    },
    footers: {
      default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER, children: [new TextRun({ text: t('Page ', 'Page '), size: 16, color: '888888' }), new TextRun({ children: [PageNumber.CURRENT], size: 16, color: '888888' })] })] }),
      first: new Footer({ children: [new Paragraph({ children: [] })] }),
    },
    children: c,
  }],
});
if (IS_EXTRACT) { fs.writeFileSync('/tmp/manual/strings_en.json', JSON.stringify(EXTRACTED, null, 1)); console.log(EXTRACTED.length + ' textes extraits'); }
else Packer.toBuffer(doc).then((b) => { fs.writeFileSync(OUT, b); console.log('écrit', OUT); });
