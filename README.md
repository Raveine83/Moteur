# Moteur physique — Phase 4 et phases précédentes

## Nouveau : moteur de corps rigides (phase 4)

Le package `com.team.game.rigide` ajoute les corps rigides 3D, les matrices et
quaternions, un octree utilisant des sphères englobantes, les contacts boîte-plan
et boîte-boîte, et leur résolution itérative par impulsions avec rotation et friction.
La partie gameplay de la phase 4 reste à intégrer par le membre de l'équipe qui en est responsable.

Depuis ce dossier, avec **JDK 17 minimum** et Maven :

```powershell
mvn clean package
java -cp target/game-engine-1.0.0.jar com.team.game.rigide.DemoRigide
```

La démonstration technique montre les collisions, les centres de masse, les contacts
et l'octree. Commandes : **1/2** changer de scène, **P** pause, **R** recommencer,
**O** afficher l'octree, **B** afficher les sphères englobantes.
On peut aussi ouvrir `src/sketch/Phase4/Phase4.pde` dans Processing 4 après compilation.

- [Guide d'intégration, conventions physiques et limites](Docs/Phase4-Moteur.md)
- [Bilan et liste des fichiers créés ou modifiés](Docs/Phase4-Bilan.md)
- [Journal technique de l'intervention](Docs/Phase4-Journal.md)

Les commandes et les fonctionnalités ci-dessous concernent le jeu de la **phase 2**,
qui reste accessible par `java -jar target/game-engine-1.0.0.jar`.

## Documentation de la phase 2

Projet de moteur physique en Java réalisé par l’équipe **Sonic**, dans le cadre du cours **8INF935** à l’UQAC.

Cette phase ajoute la **physique rotationnelle** : quaternions, matrices, tenseur d’inertie et corps rigides avec un intégrateur complet. Le moteur est utilisé dans un jeu de tir balistique en 3D où l’on lance des boîtes en leur appliquant une force **ailleurs que sur leur centre de masse**, pour les faire tourner.

| Phase | Contenu | Sketch Processing |
|---|---|---|
| 1 | Particules et intégrateur d’Euler, jeu de tir balistique | `src/sketch/Jeu` |
| 2 | Forces, ressorts, contraintes, collisions par impulsions, jeu de blob | `src/sketch/Blob` |
| **3** | **Quaternions, matrices, tenseur d’inertie, corps rigides, jeu de tir de boîtes** | **`src/sketch/Phase3`** |

Le moteur des phases 1 et 2 est conservé : `CorpsRigide` hérite de `Particule`, donc la gravité, les ressorts et les frictions existants s’appliquent aussi aux corps rigides (au centre de masse, sans couple).

## Technologies

- **Java 17 ou supérieur** pour compiler et exécuter le projet.
- **Maven** pour les dépendances, la compilation et les tests.
- **Processing 4** pour l’affichage (renderer P3D) et l’export d’une application Windows.
- **JUnit 5** pour les tests automatisés.

Le projet utilise Processing Core **4.5.3**, téléchargé automatiquement par Maven. Une connexion Internet est nécessaire lors de la première compilation pour récupérer les dépendances.

## Installation et lancement

Exécuter les commandes depuis le dossier contenant `pom.xml`.

### Avec Processing (recommandé)

1. Exécuter `mvn package` à la racine du projet. Cette commande compile le moteur, exécute les tests et copie le jar dans le dossier `code` des sketches.
2. Ouvrir `src/sketch/Phase3/Phase3.pde` dans Processing 4.
3. Cliquer sur **Run**.

Les jars copiés dans `src/sketch/*/code/` sont des fichiers générés : il faut refaire l’étape 1 après un `git clone` ou après une modification du moteur.

### Avec l’application Windows exportée

Dans le dossier de remise, lancer `Application/Phase3.exe`. Conserver l’ensemble du dossier `Application`, notamment ses sous-dossiers `java` et `lib` : l’export contient son propre environnement Java.

Les applications exportées se trouvent dans `release/` en local. Ce dossier est ignoré par Git et n’est pas fourni lors d’un clonage du dépôt.

### Autres sketches

`src/sketch/Blob/Blob.pde` (phase 2) et `src/sketch/Jeu/Jeu.pde` (phase 1) se lancent de la même façon.

## Le jeu de la phase 3

### Principe

On lance une boîte (**cube**, **planche** ou **barre**) vers des cibles posées au sol. Avant le tir, on règle la direction, l’élévation, la puissance et surtout le **point d’application de la force** sur la boîte.

- La gravité s’applique au centre de masse : elle ne fait pas tourner la boîte.
- La poussée de lancement dure 0,1 s et s’applique au point choisi. Elle produit un couple `τ = r × F`, donc une rotation.
- Le **déplacement du centre de masse ne dépend pas du point d’application** : seule la rotation en dépend. La touche `C` le montre avec une boîte de référence.

### Score

À l’atterrissage, le score dépend de la distance entre le centre de masse et le centre de la cible (jusqu’à 100 points) et de la **face tournée vers le sol** : un bonus de 50 points est accordé si elle correspond à la couleur de la cible. Une partie compte 5 essais.

Les collisions ne sont pas gérées dans cette phase : l’atterrissage est détecté quand le centre de masse atteint le sol.

### Commandes

| Touche ou action | Effet |
|---|---|
| Flèches gauche / droite | Direction horizontale du tir |
| Flèches haut / bas | Élévation du tir |
| W / S | Puissance de la force |
| J / L, I / K, U / O | Déplacer le point d’application (axes x, y, z de la boîte) |
| Espace | Lancer |
| N | Tir suivant |
| R | Nouvelle partie (score et essais remis à zéro) |
| 1, 2, 3 | Cube, planche, barre |
| C | Boîte grise de référence : même force appliquée au centre de masse (même trajectoire, aucune rotation) |
| G | Terme gyroscopique `−ω × (J ω)` (à régler avant le tir) |
| M | Ralenti ×0,25 |
| P | Panneau : quaternion, matrice de rotation, tenseur d’inertie dans le monde |
| Souris (glisser) / molette | Orbite et zoom de la caméra |

Le changement d’objet est bloqué pendant un vol.

### Indications visuelles

- **Sphère jaune** : centre de masse (dessinée par-dessus la boîte, toujours visible).
- **Point rouge** et flèche : point d’application et force.
- **Axes rouge, vert, bleu** : axes locaux x, y, z de la boîte.
- **Faces colorées** : chaque face a sa couleur ; la couleur d’une cible indique la face à présenter au sol.
- **Ligne blanche** : trajectoire prévue du centre de masse. **Ligne jaune** : trajectoire réelle.
- **HUD** : réglages du tir, couple `r × F`, orientation, `ω`, masse, moments d’inertie, énergie cinétique et `‖L‖`.

Les axes suivent la convention de Processing : x vers la droite, y vers le **bas**, z vers l’observateur. La gravité est donc en `+y`.

### Objets

Tenseurs obtenus avec `TenseursInertie.boite` (unités du projet : pixels et masse conventionnelle).

| Objet | Dimensions (l × h × d), masse | Jxx | Jyy | Jzz |
|---|---|---|---|---|
| Cube | 90 × 90 × 90, m = 1 | 1350 | 1350 | 1350 |
| Planche | 200 × 20 × 110, m = 1 | 1042 | 4342 | 3367 |
| Barre | 260 × 30 × 30, m = 2 | 300 | 11417 | 11417 |

## Moteur rotationnel

| Classe | Rôle |
|---|---|
| `Quaternion` | Orientation : produit de Hamilton, conjugué, inverse, rotation `q p q*`, exponentiation, SLERP, intégration `q ← q + ½ [0, ω] q dt` |
| `Matrix3` | Matrice 3×3 : produit, transposée, déterminant, inverse, conjugaison (`R J Rᵀ`) |
| `Matrix4` | Transformation affine 3×4 (ligne `(0, 0, 0, 1)` implicite) : point (`M p + t`) et direction (`M d`) |
| `TenseursInertie` | Tenseurs des solides usuels (boîte, sphère, cylindre), masse ponctuelle, théorème des axes parallèles |
| `CorpsRigide` | Particule avec orientation, vitesse angulaire, accumulateur de couples et intégrateur complet |
| `ForceAuPoint` | Générateur de force : force fixe appliquée en un point du repère de l’objet |

### Formules principales

| Notion | Formule | Utilisation |
|---|---|---|
| Orientation | `q = [cos(θ/2), sin(θ/2) n]`, `p′ = q p q*` | Rotation d’un vecteur |
| Mise à jour de l’orientation | `q ← q + ½ [0, ω] q dt`, puis normalisation | Intégration à chaque pas |
| Couple | `τ = r × F`, `r = point − centre de masse` | Force hors du centre de masse |
| d’Alembert | `τ = Σ τᵢ` | Accumulation des couples |
| Tenseur d’inertie | `J = m (‖r‖² I − r rᵀ)` ; boîte : `Jxx = m/12 (h² + d²)` | Résistance à la rotation |
| Tenseur dans le monde | `J⁻¹ = R J⁻¹ₗₒc Rᵀ` | Mis à jour avec l’orientation |
| Accélération angulaire | `α = J⁻¹ τ` | Équation du mouvement |
| Vitesse d’un point | `v = v_cm + ω × (p − cm)` | `vitesseDuPoint` |

### Intégrateur

À chaque pas fixe de **1/240 s** (distinct de la fréquence d’affichage) :

1. Les forces et les couples s’accumulent (gravité, poussée).
2. `a = ΣF / m` et `α = J⁻¹ τ`.
3. Position et orientation sont mises à jour avec les vitesses du début de pas (Euler explicite).
4. `v += a dt` et `ω += α dt`, puis amortissement indépendant du nombre d’images par seconde.
5. `J` et `J⁻¹` du monde sont recalculés avec la nouvelle orientation, puis les accumulateurs sont vidés.

Le **terme gyroscopique** `−ω × (J ω)` est désactivé par défaut, conformément au cours (`α = J⁻¹ τ`). Activé avec `G`, il donne l’équation d’Euler des corps rigides et conserve le moment cinétique pour un objet non sphérique.

## Organisation du moteur

| Classe ou groupe | Responsabilité |
|---|---|
| `Vecteur3D`, `Particule`, `ParticuleSphere` | Phase 1 : état physique, calculs vectoriels et intégration |
| `Quaternion`, `Matrix3`, `Matrix4`, `TenseursInertie`, `CorpsRigide`, `ForceAuPoint` | **Phase 3** : rotation et corps rigides |
| `GenerateurForce`, `RegistreForces` | Interface et accumulation des forces |
| `Gravite`, `FrictionTrainee`, `FrictionSolide`, `FrictionSol`, `Flottabilite` | Gravité, traînée, friction et flottabilité |
| `Ressort`, `RessortAncre`, `RessortBungee`, `RessortRigideFactice` | Variantes des ressorts |
| `DetecteurCollisions`, `ContactPlan`, `ContactRectangle`, `ContactTige`, `ContactCable` | Détection des contacts et contraintes de longueur |
| `Contact`, `ResolveurContacts`, `GestionnaireCollisions` | Impulsions et correction des interpénétrations |
| `Monde`, `LienBlob`, `NiveauBlob`, `JeuBlob`, `OscillateurAmorti`, `Main` | Phase 2 : simulation et jeu de blob |

## Tests

```powershell
mvn test
```

La suite comprend **267 tests** au dernier lancement vérifié :

- **63** pour `Quaternion`, `Matrix3` et `Matrix4` ;
- **41** pour `CorpsRigide` ;
- **11** pour `TenseursInertie` ;
- le reste couvre les phases 1 et 2 (forces, ressorts, contacts, contraintes, blob).

Plusieurs tests vérifient des propriétés physiques : norme du quaternion égale à 1, tour complet, trajectoire parabolique du centre de masse même en rotation, `α = J⁻¹ τ`, conservation du moment cinétique avec le terme gyroscopique.

Les tests de rendu de la phase 2 produisent des images dans `target/verification-visuelle/`. Les rapports JUnit sont dans `target/surefire-reports/`.

Le code du sketch (`.pde`) n’est pas testé automatiquement : Processing le compile en une classe dérivée de `PApplet`, ce qui empêche de le tester directement avec JUnit.

## Structure du dépôt

```text
Moteur/
├── pom.xml
├── README.md
├── src/
│   ├── main/java/com/team/game/   # Moteur et logique des jeux
│   ├── test/java/com/team/game/   # Tests JUnit
│   └── sketch/
│       ├── Jeu/                   # Jeu balistique (phase 1)
│       ├── Blob/                  # Jeu de blob (phase 2)
│       └── Phase3/                # Jeu de tir de boîtes (phase 3)
├── Docs/                          # Présentation
├── Files/                         # Vidéo de démonstration et README de remise
├── target/                        # Résultats Maven, ignorés par Git
└── release/                       # Exports locaux, ignorés par Git
```

## Préparer la remise

Après `mvn package`, ouvrir le sketch `Phase3` dans Processing et utiliser **Fichier > Exporter l’application**, puis choisir Windows. En ligne de commande, le même export se fait avec la CLI de Processing 4 (`--export --variant=windows-amd64`) vers `release/Sonic/Application`.

Assembler ensuite le dossier de l’équipe :

```text
Sonic/
├── Application/                 # Export Processing complet, avec Phase3.exe
├── Sources/                     # src/, pom.xml et fichiers nécessaires au projet
├── Docs/
│   └── Presentation Diapositives.pdf
└── Files/
    └── VideoDemoJeux.mp4
```

La vidéo de remise doit durer **2 à 3 minutes**. Tester l’application exportée sur la machine de présentation, puis compresser le dossier en `Sonic.zip` et vérifier que l’archive fait moins de **500 Mo**. La démonstration se fait en direct, à partir du programme exécuté.

## Limites connues

- **Intégration** : Euler explicite ; une dérive d’énergie est possible, surtout avec le terme gyroscopique, et elle n’a pas été mesurée. Le quaternion est renormalisé à chaque pas.
- **Collisions** : aucune entre corps rigides ; le sol est approximatif (atterrissage détecté au centre de masse, une boîte peut visuellement s’enfoncer un peu).
- **Objets** : boîtes homogènes seulement. Le théorème des axes parallèles, SLERP, l’exponentiation de quaternion et les tenseurs de sphère et de cylindre sont implémentés et testés, mais pas utilisés dans le jeu.
- **Phases 1 et 2** : la détection de collisions est discrète, avec un coût quadratique entre particules ; le résolveur a un nombre limité d’itérations.

<details>
<summary><b>Phase 2 : jeu de blob (archive)</b></summary>

### Objectif du jeu

La scène 1 commence avec **8 particules reliées**. Quatre particules dorées sont réparties dans le niveau.

Pour gagner :

1. Recruter les quatre particules dorées en les touchant ou en fusionnant à portée.
2. Franchir le mur de **120 pixels** situé entre les deux plaques.
3. Séparer le blob et placer **deux morceaux distincts** sur les plaques.
4. Maintenir les deux plaques occupées pendant **0,75 seconde** pour ouvrir la porte.
5. Réunir les **12 particules** en un seul morceau et les amener entièrement dans la sortie verte.

La porte reste ouverte après son activation. Un seul morceau étiré sur les deux plaques ne suffit pas à l’ouvrir. Les particules dorées deviennent contrôlables après leur recrutement.

### Commandes

| Touche ou action | Effet |
|---|---|
| Flèches gauche / droite | Déplacer le morceau sélectionné |
| Espace / flèche haut | Sauter dans le niveau 1, depuis le sol ou le dessus du mur |
| Flèches | Appliquer des forces dans les scènes de démonstration ; la scène 8 reste horizontale |
| S | Séparer le morceau sélectionné, dans les scènes 1 et 9 |
| F | Fusionner avec un morceau proche, dans les scènes 1 et 9 |
| Tab / clic sur une particule | Sélectionner un autre morceau contrôlable |
| P | Mettre en pause ou reprendre |
| R | Recommencer la scène actuelle |
| 1 à 9 | Choisir une scène |
| A / D | Appliquer une petite force horizontale dans la scène 8 |

### Scènes de démonstration

| Scène | Contenu |
|---|---|
| 1 | Niveau complet : collecte, mur, saut, plaques, porte et sortie |
| 2 | Ressort classique entre deux particules |
| 3 | Ressort ancré à un point fixe |
| 4 | Ressort bungee, actif uniquement en étirement |
| 5 | Ressort rigide factice amorti |
| 6 | Tige imposant une distance fixe |
| 7 | Câble imposant une distance maximale |
| 8 | Friction statique et cinétique |
| 9 | Blob libre de 12 particules, pour tester la séparation et la fusion |

### Formules principales de la phase 2

| Notion | Formule | Utilisation |
|---|---|---|
| Deuxième loi de Newton | `a = ΣF / m` | Accélération des particules |
| Gravité | `F = m g` | Chute des particules |
| Loi de Hooke | `F = −k (ℓ − ℓ₀) n` | Force des ressorts classiques |
| Impulsion | `Δv = J / m` | Résolution des collisions et saut |
| Friction de Coulomb | `Fs ≤ μs N`, `Fk = μk N` | Repos et glissement |
| Oscillateur amorti | `m x'' + c x' + k x = 0` | Animation du HUD |

La simulation de la phase 2 utilise un pas fixe de **1/240 s**. Le saut applique une impulsion `J = m Δv` avec un changement de vitesse verticale de `−520 px/s`.

</details>
