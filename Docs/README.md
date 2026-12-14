# Moteur physique, équipe Sonic

Moteur physique écrit en Java pour le cours **8INF935** (UQAC), par le **Groupe 2, Sonic**.
La **phase 4** ajoute les collisions entre corps rigides, mises en jeu dans **« Tir de caisses »**.

| Phase | Contenu | Sketch Processing |
|---|---|---|
| 1 | Particules, intégrateur d'Euler, tir balistique | `src/sketch/Jeu` |
| 2 | Forces, ressorts, contraintes, jeu de blob | `src/sketch/Blob` |
| 3 | Quaternions, matrices, tenseur d'inertie, rotation | `src/sketch/Phase3` |
| **4** | **Octree, détection des collisions, impulsions** | **`src/sketch/Phase4Jeu`** |

## Démarrage rapide

Prérequis : **JDK 17** ou plus, **Maven** et **Processing 4**. La première compilation télécharge les dépendances (connexion Internet nécessaire).

1. À la racine du projet (dossier contenant `pom.xml`) :

   ```powershell
   mvn clean package
   ```

   Cette commande compile le moteur, lance les tests et copie le jar dans le dossier `code` des sketches.

2. Ouvrir `src/sketch/Phase4Jeu/Phase4Jeu.pde` dans Processing, puis cliquer sur **Run**.

Refaire l'étape 1 après chaque modification du moteur.

## Le jeu : « Tir de caisses »

Il faut renverser au moins **70 %** des caisses avec un nombre limité de tirs. L'impulsion de lancement est appliquée en dehors du centre de masse : le projectile part en tournant.

| Niveau | Structure | Tirs |
|---|---|---|
| 1 | Le mur | 5 |
| 2 | La tour | 5 |
| 3 | La pyramide derrière un rempart | 6 |

**Score** : 100 points par caisse renversée (300 pour une caisse dorée), 25 points par choc entre projectiles, 100 points par tir restant si le niveau est réussi.

### Commandes

| Touche | Effet |
|---|---|
| Flèches | Direction et élévation |
| W / S | Puissance |
| A / D, Q / E | Point d'application (latéral, vertical) |
| 1 / 2 / 3 | Cube, planche, barre |
| Espace | Tirer |
| F | Rafale de trois projectiles |
| O / B / C | Afficher l'octree, les sphères englobantes, les contacts |
| P / M | Pause, ralenti |
| R / Entrée | Recommencer, niveau suivant |
| H | Afficher ou masquer l'aide |
| N / V | Masquer, recentrer la mini-carte |
| Souris | Glisser pour orbiter, molette pour zoomer (sur la mini-carte : déplacer et zoomer la carte) |

## Comment fonctionne la phase 4

Le moteur (`com.team.game.rigide`) avance par pas fixes de **1/240 s** :

```text
gravité → intégration → phase élargie → phase restreinte → résolution
```

| Étape | Méthode |
|---|---|
| Intégration | Euler semi-implicite, orientation par quaternion, rotation limitée à 30 rad/s |
| Phase élargie | Octree reconstruit à chaque pas, sphères englobantes |
| Boîte contre plan | Signe de la distance de chaque sommet au plan |
| Boîte contre boîte | Théorème des axes séparateurs (15 axes), découpage des faces |
| Résolution | Impulsions séquentielles (40 passes), restitution, friction de Coulomb |
| Pénétration | Correction des positions, répartie selon les masses inverses |

Le jeu utilise une restitution `e = 0,2` et une friction `μ = 0,6`. Les unités sont en mètres, kilogrammes et secondes, avec l'axe Y vers le haut.

| Classe | Rôle |
|---|---|
| `MondeRigide` | Boucle de simulation |
| `CorpsRigide`, `Quaternion`, `Matrix3`, `Matrix4` | État et rotation des corps |
| `Box`, `Plane`, `Sphere` | Formes |
| `Octree` | Phase élargie |
| `DetecteurCollisions`, `Contact` | Phase restreinte |
| `ResolveurContacts` | Impulsions et correction |

## Autres lancements

Démonstration technique du moteur (touches 1 et 2 pour les scènes, P, R, O, B) :

```powershell
java -cp target/game-engine-1.0.0.jar com.team.game.rigide.DemoRigide
```

Le jar ne contient pas de point de lancement : c'est uniquement le moteur. Les jeux se lancent avec Processing.

Les sketches `Jeu` et `Blob` se lancent comme `Phase4Jeu`. Le sketch `Phase3` est conservé à titre d'archive : la compilation Maven ne copie plus le jar dans son dossier.

## Tests

```powershell
mvn test
```

**312 tests**, sans échec au dernier lancement. Ils couvrent les phases 1 à 4. Le code des sketches (`.pde`) n'est pas testé automatiquement.

## Organisation du dépôt

```text
Moteur/
├── pom.xml
├── src/
│   ├── main/java/com/team/game/          Moteur des phases 1 à 3
│   ├── main/java/com/team/game/rigide/   Moteur de la phase 4
│   ├── test/java/com/team/game/          Tests JUnit
│   └── sketch/                           Jeux Processing
├── Docs/                                 Présentation de la phase 4
├── Files/                                Vidéo et README de remise
└── .github/workflows/                    Intégration continue
```

## Limites connues

- La rotation existe en deux versions (phase 3 et phase 4), à réunir.
- La détection est discrète : un objet très rapide peut traverser un obstacle.
- Les sphères englobantes sont peu précises autour des objets allongés.
- Avec peu de boîtes très serrées, l'octree fait plus de tests qu'une comparaison de toutes les paires.
- Les formes sont limitées aux boîtes et aux plans.

## Documentation

- [Présentation de la phase 4](Docs/Presentation%20Phase4.pdf)
