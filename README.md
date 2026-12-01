# RocketSim 6-DOF — Simulateur de vol à contrôle actif (TVC & gouvernes)

Application Java desktop (Windows / macOS / Linux) qui importe une fusée OpenRocket (`.ork`) ou RockSim (`.rkt`), lui associe un moteur Long Burn (ThrustCurve `.eng` / `.rse`), **calcule automatiquement les gains PID séquencés** (LQR ou placement de pôles) pour un cardan moteur et/ou des gouvernes mobiles, puis **simule le vol complet en 6 degrés de liberté** et détermine **l'instant et l'altitude de perte de stabilité**.

![Vol 3D](docs/capture_vol3d.png)

---

## 1. Démarrage rapide

### Avec Maven (recommandé)
```bash
mvn package                               # compile + tests + jars
mvn -pl rocket-desktop javafx:run         # interface JavaFX
java -jar rocket-core/target/rocket-core-1.0.0.jar --help   # ligne de commande
```
Le jar `rocket-desktop/target/rocketsim-desktop.jar` est autonome (JavaFX inclus pour la plateforme du build).

### Sans Maven
```bash
JAVAFX_LIB=/chemin/javafx-sdk-21/lib ./build.sh
build/run-desktop.sh
```

### Exécutable Windows (.exe)
```bat
build-exe.bat              :: -> dist\RocketSim\RocketSim.exe (dossier portable, Java embarqué)
build-exe.bat installer    :: -> dist\RocketSim-1.0.0.exe (installeur, nécessite WiX Toolset)
```
Prérequis : JDK 17+ (ex. Temurin 21) et, au choix, `set JAVAFX_JMODS=C:\javafx-jmods-21.0.5` (JavaFX Windows jmods, gluonhq.com) **ou** Maven dans le PATH. Un second lanceur `RocketSim-CLI.exe` donne accès à la ligne de commande (`chcp 65001` pour les accents dans la console).

### Ligne de commande (étape 1 de la feuille de route + pipeline complet)
```bash
java -jar rocket-core.jar --rocket examples/exemple_tvc_sans_ailerons.ork --motor F10 \
     --mode TVC --wind 2 --export-h gains_tvc.h --export-json gains.json --csv vol.csv
```
Options : `--mode TVC|FINS|HYBRID|NONE`, `--tvc-max`, `--slew`, `--latency`, `--pivot`, `--fin-x/--fin-root/--fin-tip/--fin-span/--fin-max`, `--wind`, `--turbulence`, `--rail`, `--rail-angle`, `--rate`, `--tuner LQR|POLE`, `--by-velocity`, `--mass kg@x`, `--list-motors`.

Résultat typique (fusée de démo Ø54 sans ailerons, F10, vent 2 m/s) :
```
Marge statique : -3,89 → -3,52 calibres  (INSTABLE : CP devant le CG)
Fenêtre de contrôle garanti : 0,00 s → 7,10 s
Apogée              : 359,3 m à t = 11,48 s
PERTE DE STABILITÉ  : t_instable = 7,970 s, z_instable = 287,3 m (incidence 20,0° > 20°, 0,57 s après l'extinction)
```
La fusée tient la verticale à ±1,2° pendant toute la combustion, puis diverge 0,57 s après l'extinction. C'est le scénario décrit par le cahier des charges.

---

## Langues de l'interface

L'application et la ligne de commande sont disponibles en **anglais, français, espagnol, allemand et italien**.
* Au premier lancement, la langue est **celle du PC** (anglais si elle n'est pas prise en charge).
* Le sélecteur **Langue** en haut du panneau de configuration change la langue à chaud : les réglages sont conservés et les résultats sont recalculés dans la nouvelle langue. Le choix est mémorisé (`java.util.prefs`).
* Ligne de commande : `--lang en|fr|es|de|it`. Lancement forcé de l'interface : `-Drocketsim.lang=de`.
* Les textes sont dans `rocket-core/src/main/resources/fr/rocketsim/core/i18n/messages_xx.properties`, **générés** à partir des tables `tools/i18n/core_texts.py` et `tools/i18n/ui_texts.py` par `python3 tools/i18n/generate_bundles.py`. Ce script vérifie aussi que chaque clé utilisée dans le code existe et que les marqueurs `%s`/`%.2f` sont identiques dans les 5 langues. Pour ajouter une langue, ajoutez une colonne aux tables puis la locale dans `I18n.SUPPORTED`.
* Le module `rocket-core` reste en Java pur : `ResourceBundle` standard, compatible Android.
* Les fichiers exportés (.h, .json, .csv) gardent un format neutre (point décimal, commentaires du .h en anglais).

---

## 2. Architecture

```
rocketsim/
├── pom.xml                      POM parent multi-modules
├── rocket-core/                 100 % Java pur — AUCUN import javafx.* / java.awt.*
│   └── fr/rocketsim/core/
│       ├── math/      Vec3, Quaternion, Matrix (LU/Gauss-Jordan), Complex (Durand-Kerner)
│       ├── io/        OrkParser (ZIP/GZIP/XML), RktParser, RocketLoader, XmlUtil (DOM), MiniJson
│       ├── rocket/    Arbre de composants : NoseCone, BodyTube, Transition, FinSet, RingComponent, MassObject
│       ├── motor/     Motor, EngParser (RASP), RseParser, MotorDatabase, ThrustCurveClient (API REST v1)
│       ├── mass/      MassModel : m(t), CG(t), Ixx(t), Iyy(t), Izz(t)
│       ├── aero/      AeroModel : Barrowman étendu (CNα(M), CP(α,M), Cd, amortissements)
│       ├── env/       Atmosphere (ISA), WindModel (moyen + gradient + Dryden + rafale 1-cos)
│       ├── actuator/  TvcConfig, ActiveFinConfig, ServoModel (latence + 1er ordre + slew + saturation)
│       ├── control/   AutoTuner, LqrSolver (Riccati), LoopAnalysis (marges), GainSchedule, PidController
│       ├── sim/       SixDofSimulator (RK4), FlightComputer, Vehicle, TelemetryFrame, TelemetryListener
│       ├── export/    GainExporter : .h C/C++, .json, télémétrie .csv
│       ├── cli/       Main (console)
│       └── RocketSimProject   Façade (CLI, desktop, futur Android)
├── rocket-desktop/              JavaFX (MVVM)
│   └── fr/rocketsim/desktop/
│       ├── viewmodel/MainViewModel   Propriétés observables, calculs en tâche de fond
│       └── view/      MainView, ConfigPanel, Rocket3DView, TelemetryDashboard, GainsView, MeshFactory
├── examples/                    .ork, .rkt, gains exportés, télémétrie, firmware Arduino d'exemple
└── docs/                        Captures d'écran
```

**Choix techniques par rapport au tableau du cahier des charges**

| Prévu | Retenu | Raison |
|---|---|---|
| Java 17/21 | `release 17` (compatible 21) | Portabilité maximale. |
| Maven ou Gradle | Maven multi-modules | `rocket-core` réutilisable tel quel par un module Android. |
| JavaFX + JavaFX 3D / JMonkeyEngine | JavaFX 21 + JavaFX 3D | Une seule pile graphique, maillages générés depuis la géométrie importée. |
| EJML | `fr.rocketsim.core.math.Matrix` (API proche de SimpleMatrix) | Les systèmes sont petits (2 à 6 états). Le cœur reste sans dépendance, ce qui simplifie Android. EJML reste facile à rebrancher. |
| JAXB / Jackson XML | `javax.xml` DOM | Inclus dans le JDK **et** dans Android. JAXB a été retiré du JDK 11+ et n'existe pas sur Android. XXE désactivé. |

**Patron MVVM / Observer** : `SixDofSimulator` émet des `TelemetryFrame` immuables vers des `TelemetryListener`. Le `MainViewModel` JavaFX les relaie sur le thread graphique. Une vue Jetpack Compose / OpenGL ES pourra consommer exactement les mêmes objets.

---

## 3. Modèles physiques (correspondance avec le cahier des charges)

### Module 1 — Fusée
* **Parseur .ork** : archive ZIP (ou XML / GZIP anciens), positions `<position type>` (OR ≤ 15) et `<axialoffset method>` (OR ≥ 22), rayons `auto`, matériaux volumiques / surfaciques / linéiques, surcharges de masse et de CG (y compris `overridesubcomponentsmass`). Composants : ogive, tube, transition, ailerons trapézoïdaux / elliptiques / libres (convertis en trapèze équivalent), tube interne et porte-moteur, bague, cloison, coupleur, butée, masse, parachute, banderole, sangle, tube et patins de guidage.
* **Parseur .rkt** : unités RockSim (mm, g), étages `Stage3Parts → Stage1Parts`, `LocationMode` 0/1/2, `KnownMass` / `CalcMass`.
* **Propriétés massiques** : intégration numérique des profils (coque mince ou pleine), théorème de Huygens. Le moteur est modélisé ainsi : enveloppe constante plus grain qui se vide selon l'impulsion consommée. Cela donne **m(t), CG(t), Ixx(t), Iyy(t) = Izz(t)**.
* **Barrowman étendu** :
  * Ogive et transitions (corps élancés) : `CNα = 2(A_ar − A_av)/A_ref`, `X_CP = (x_ar·A_ar − x_av·A_av − V)/(A_ar − A_av)`.
  * Ailerons : pente de Diederich `2πAR(A_f/A_ref)/(2+√(4+(βAR/cosΓc)²))`, qui inclut Prandtl-Glauert. Interférence `1 + r/(s+r)`, CP de Barrowman, Ackeret (`4/β`) en supersonique. Validé contre le Barrowman classique : CNα = 2,80 pour l'exemple .rkt, voir les tests.
  * Portance du corps à forte incidence (Galejs) : `CN = 1,1·(A_plan/A_ref)·sin²α`, d'où **CP(α, M)**.
  * Traînée axiale : frottement (Schlichting turbulent ou rugosité, correction de compressibilité), pression d'ogive et de bords d'attaque, **culot réduit pendant la propulsion**, onde transsonique.
  * Amortissements : aérodynamique `½ρV·A_ref·ΣCNα(x−x_CG)²`, écoulement transverse du corps, **jet damping** `ṁ(x_tuyère − x_CG)²`, roulis.

### Module 2 — Moteurs
* `.eng` (multi-moteurs par fichier, export RASP), `.rse` (avec la courbe de masse si elle est fournie).
* Interpolation linéaire de **F(t)** et de la **masse de propergol** à chaque pas.
* Base embarquée Long Burn : AeroTech F10, G8ST, H13ST, I49N, Cesaroni Pro29/Pro38 LB. **Ce sont des courbes synthétiques approximatives** (impulsion, durée et masses d'ordre de grandeur correct), signalées « (approx.) » partout. Pour un vrai vol, importez le fichier officiel :
* `ThrustCurveClient` : `POST /api/v1/search.json` puis `download.json` (format RASP, données Base64), conforme au schéma OpenAPI publié par thrustcurve.org. Le bouton « thrustcurve.org » de l'interface s'en sert.

### Module 3 — Actionneurs
* **TVC** : pivot (auto = haut du moteur), bras de levier `L_tvc(t) = x_pivot − x_CG(t)` recalculé en continu, δmax, slew rate, **latence (retard pur)**, constante de temps servo et désalignement mécanique. La poussée est vectorisée autour du pivot sur 2 axes.
* **Gouvernes / canards** : 4 surfaces en croix, surface, profil (plaque, NACA, double dièdre), position avant ou arrière du CG (signe géré par l'allocation), efficacité ∝ q. Leur portance passive peut être incluse dans le CP.
* **Hybride** : TVC et gouvernes reçoivent la même commande virtuelle pendant la combustion (b = b_tvc + b_fin), puis les gouvernes prennent seules le relais. Le roulis est confié aux gouvernes.

### Module 4 — Auto-tuner
1. Trajectoire nominale verticale (RK4) pour obtenir v(t), q(t), Mach(t), F(t), I(t), CG(t).
2. Linéarisation à chaque pas de séquencement : **θ̈ = a·θ + c·θ̇ + b·δ**, avec
   `a = q·A·CNα·(x_CG − x_CP)/I_yy` (a > 0 : pendule inversé, CP devant le CG), `b_tvc = F·L_tvc/I_yy`, `b_fin = 2q·A·C_δ·L_fin/I_yy`.
3. **LQR** sur l'état `[∫θ, θ, θ̇]` (règle de Bryson). L'équation de Riccati est résolue par la fonction signe matricielle. On en tire directement `K = [Ki, Kp, Kd]`, c'est-à-dire un PID équivalent. Le **placement de pôles** `(s²+2ζωs+ω²)(s+p)` est disponible en alternative.
4. **Robustesse vis-à-vis de la latence** : la boucle est vérifiée avec le retard (Padé d'ordre 2 pour la stabilité, retard exact pour les marges) et le servo du 1er ordre. La pondération R est balayée sur 6 décades. Pour un système instable avec retard, il existe une bande de gains admissible : trop faibles, la fusée diverge ; trop forts, la latence la déstabilise. On retient le réglage qui atteint la marge de phase et la marge de gain visées.
5. **Gain scheduling** par le temps ou par la vitesse (montée et descente distinguées). Marges de phase, de gain et de retard sont données pour chaque point.
6. **Roulis** : en TVC seul, le roulis est mécaniquement incontrôlable. Le logiciel avertit, estime la dérive au burnout et propose micro-ailerons, propulseurs de roulis ou mode hybride. Avec des gouvernes, un LQR sur `[φ, φ̇]` est calculé et le mixage tangage/lacet/roulis appliqué.

### Module 5 — Simulateur 6-DDL
* **RK4 à pas fixe 1 ms (1 kHz)**. La boucle de contrôle tourne à une fréquence réglable (500 Hz par défaut) et les commandes sont bloquées pendant chaque période, comme sur un vrai ordinateur de bord.
* Orientation par **quaternion** : aucun gimbal lock, même pendant les tonneaux. Équations d'Euler avec le terme gyroscopique `ω × Iω`.
* Rampe (mouvement contraint, puis perturbation de *tip-off*), ISA, gravité variable avec l'altitude, vent moyen avec gradient, **turbulence de Dryden** (MIL-F-8785C), rafale 1-cos, bruit et biais gyroscopiques.
* **Détection de perte de stabilité** avant l'apogée : inclinaison > 25°, incidence > 20° (si V > 15 m/s) ou vitesse angulaire > 360°/s. On enregistre **t_instable**, **z_instable** et la cause (« 0,57 s après l'extinction »).

### Module 6 — Visualisation
* **Vue 3D** : modèle issu de la géométrie importée, **cardan et gouvernes animés**, flèches **Poussée (rouge)**, **Portance au CP (bleu)** et **Vitesse air (vert)**, HUD, orbite à la souris et zoom à la molette.
* **Télémétrie synchronisée** (curseur commun, marqueurs burnout / instabilité / apogée) : altitude, v_z, Mach et q, tangage/lacet contre la consigne 0°, roulis, **δ_tvc commandé et réel avec limites ±δmax**, **marge statique dynamique**, incidence et inclinaison.
* **Gains** : table complète (lignes rouges = autorité insuffisante, orange = marge faible) et courbes Kp/Ki/Kd et a/b/c.
* **Exports** : `.h` C/C++ autonome (tableaux `KP_PITCH[]`… et fonction inline `gains_lookup()`, compile avec `gcc -Wall -std=c99`), `.json` détaillé, `.csv` de télémétrie. Voir `examples/firmware/tvc_controller/tvc_controller.ino`.

![Télémétrie](docs/capture_telemetrie.png)
![Gains](docs/capture_gains.png)

---

## 4. Préparation Android (phase 2)
* `rocket-core` ne dépend que de `java.base` et `java.xml`, tous deux disponibles sur Android. Le réseau passe par `HttpURLConnection` et il n'y a ni réflexion ni `java.awt`.
* Il suffit de l'ajouter comme module Gradle `java-library`. Une vue Compose s'abonne à `TelemetryListener` (avec `runOnUiThread` à la place de `Platform.runLater`).
* `RocketSimProject` est la façade unique à appeler : `setRocket`, `setMotor`, `tune()`, `simulate(listener)`.

---

## 5. Vérifications effectuées
* 22 tests JUnit 5, tous au vert (dont la cohérence des 5 fichiers de langue) : quaternions, inverse et déterminant, **LQR du double intégrateur contre la solution analytique K = [1, √3]**, Routh-Hurwitz du pendule inversé, racines de polynômes, détection d'une latence excessive, parseurs .eng / .rse / .ork / .rkt, **Barrowman**, ISA, JSON. Côté vol : une fusée passive instable bascule ; en TVC, vol stable propulsé puis perte après le burnout ; en hybride, vol stable jusqu'à l'apogée ; **l'apogée 6-DDL concorde à 2 % près avec la trajectoire verticale RK4 indépendante**.
* L'en-tête `.h` exporté a été compilé et exécuté avec gcc.
* L'interface a été lancée sous un affichage virtuel, avec les captures ci-dessus.

## 6. Limites connues
* Les moteurs embarqués sont **approximatifs** : utilisez les fichiers thrustcurve.org pour dimensionner un vrai vol.
* Le client thrustcurve.org est conforme à la spécification publiée, mais il n'a pas pu être exécuté ici faute d'accès réseau. Le parsing de sa réponse RASP, lui, est testé.
* Régime transsonique et supersonique approximatif (avertissement au-delà de Mach 0,8). CP des ailerons non corrigé en supersonique.
* RockSim : la convention `LocationMode = 2` (depuis l'arrière) et les unités de densité varient selon les versions ; vérifiez la masse et le CG affichés après import.
* Les booster pods et la séparation multi-étages ne sont pas simulés : tout est traité comme un seul corps, avec un avertissement.
* L'estimation d'attitude de l'ordinateur de vol est idéale (plus bruit et biais gyro optionnels). Il n'y a pas de filtre d'estimation simulé.
* Le logiciel aide à concevoir et comprendre ; **les gains doivent être validés au banc puis par des vols progressifs.**
