# Bilan de livraison : moteur de phase 4

## Travail réalisé

Le moteur dispose de corps rigides 3D, d'une dynamique rotationnelle, d'un octree
à sphères englobantes, de contacts boîte-plan et boîte-boîte, et d'un résolveur
itératif par impulsions avec restitution et friction. Le monde pilote l'ensemble
à pas fixe. Le code du jeu de blob est conservé.

Les bases de phase 3 ont été ajoutées car elles n'étaient pas présentes dans les
sources fournies. Deux scènes de diagnostic et un sketch Processing permettent
de visualiser le moteur et la partition spatiale. Le gameplay de phase 4 reste
à intégrer par le collègue de l'utilisateur.

## Fichiers créés

Tous les chemins de ce document sont relatifs au dossier `Moteur`.

### Sources du moteur

Répertoire : `src/main/java/com/team/game/rigide/`.

| Fichier | Utilité |
|---|---|
| `Maths.java` | Validation des valeurs numériques et utilitaires internes |
| `Matrix3.java` | Matrices 3 × 3, produits, déterminant, transposition et inversion |
| `Matrix4.java` | Transformations rigides 4 × 4 : positions, directions, composition et inverse |
| `Quaternion.java` | Orientation normalisée et intégration de la rotation |
| `CorpsRigide.java` | État physique, inertie, intégration, forces, couples et impulsions |
| `Primitive.java` | Base des géométries associées à un corps rigide |
| `Box.java` | Boîtes orientées, sommets, axes, dimensions et calcul de l'inertie |
| `Sphere.java` | Volumes sphériques englobants utilisés dans la phase élargie |
| `Plane.java` | Plan orienté et distance signée au demi-espace solide |
| `Octree.java` | Partition spatiale, paires candidates et cellules exposées pour le rendu |
| `Contact.java` | Point, normale, profondeur, corps et impulsions d'un contact rigide |
| `CollisionData.java` | Collection de contacts et coefficients du matériau |
| `DetecteurCollisions.java` | Contacts boîte-plan ; SAT, découpage des faces et contacts d'arêtes boîte-boîte |
| `ResolveurContacts.java` | Impulsions itératives, restitution, friction et correction de pénétration |
| `MondeRigide.java` | Gestion des objets, gravité, pas fixe et pipeline complet de simulation |
| `VisualisationPhysique.java` | Affichage de diagnostic : boîtes, centres, octree, sphères et contacts |
| `DemoRigide.java` | Application Java de démonstration technique et deux scènes reproductibles |

### Tests

Répertoire : `src/test/java/com/team/game/rigide/`.

| Fichier | Utilité |
|---|---|
| `MathematiquesRigidesTest.java` | Matrices, transformations et quaternions |
| `CorpsRigideTest.java` | Forces, couples, inerties, impulsions, amortissement et corps statiques |
| `OctreeTest.java` | Comparaison exhaustive, frontières, doublons, subdivision et racine dynamique |
| `CollisionsRigidesTest.java` | Géométrie des contacts, SAT, lois de conservation, restitution et friction |
| `MondeRigideTest.java` | Chute, repos, pile, gravité, plans inclinés, cadence et forces continues |
| `VisualisationPhysiqueTest.java` | Simulation des scènes, présence des collisions et images de diagnostic |

### Démonstration et documents

| Fichier | Utilité |
|---|---|
| `src/sketch/Phase4/Phase4.pde` | Sketch à ouvrir dans Processing après compilation Maven |
| `Docs/Phase4-Moteur.md` | Compilation, conventions, exemples pour le gameplay, algorithmes et limites |
| `Docs/Phase4-Journal.md` | Journal factuel de cette intervention et décisions techniques |
| `Docs/Phase4-Bilan.md` | Description du travail et inventaire des fichiers livrés |

## Fichiers modifiés

| Fichier | Modification et utilité |
|---|---|
| `README.md` | Ajout du démarrage phase 4 et liens vers les documents ; documentation phase 2 conservée |
| `pom.xml` | Version explicite du compilateur Maven ; copie du moteur vers le nouveau sketch Phase4 |
| `.gitignore` | Exclusion des JAR générés dans les dossiers `code` de Phase4 et Blob |
| `src/sketch/Jeu/code/game-engine.jar` | Copie binaire du moteur actualisée automatiquement par `mvn package` |

## Fichiers générés par la compilation

| Chemin | Utilité |
|---|---|
| `target/game-engine-1.0.0.jar` | JAR avec dépendances ; contient l'ancienne application et la démonstration phase 4 |
| `target/original-game-engine-1.0.0.jar` | Bibliothèque moteur sans dépendances, utilisée par Processing |
| `src/sketch/Phase4/code/game-engine.jar` | Bibliothèque copiée pour le nouveau sketch, ignorée par Git |
| `src/sketch/Blob/code/game-engine.jar` | Bibliothèque créée par la tâche de copie existante pour le sketch Blob, ignorée par Git |
| `target/surefire-reports/` | Résultats détaillés des tests JUnit |
| `target/verification-visuelle/phase4/` | Six images des deux scènes à différents instants |

Ces fichiers sont reproductibles par le build. La copie du sketch `Jeu` est déjà
suivie dans le dépôt ; les copies de `Blob` et `Phase4` sont ignorées.

## Validation

Commande de validation complète : `mvn -o clean package`, exécutée avec le JDK
23.0.2 et une cible Java 17. Le mode hors ligne utilise les dépendances déjà
présentes sur cette machine.

Résultat : **195 tests réussis, aucun échec, aucune erreur, aucun test ignoré**,
dont **43 nouveaux tests** pour le moteur rigide et **152 tests existants**.
Le JAR avec dépendances est généré et les copies destinées à Processing sont produites.
Les images de diagnostic ont été inspectées ; le test vérifie également que la
scène provoque des collisions boîte-boîte et boîte-plan.

Le build signale le chevauchement habituel des manifestes lors de l'assemblage des
dépendances par Maven Shade, puis se termine avec `BUILD SUCCESS`.
L'application interactive et l'export depuis l'IDE Processing n'ont pas été testés
manuellement ; la simulation et le rendu sont validés par les tests automatisés.

## Utilisation immédiate

Depuis `Moteur` :

```powershell
java -cp target/game-engine-1.0.0.jar com.team.game.rigide.DemoRigide
```

Le guide contient le contournement du raccourci Java Oracle de cette machine.
Pour le collègue : commencer par `MondeRigide`, `Box.creer`, `Plane` et
`CorpsRigide.appliquerImpulsion`, puis consulter l'exemple de forces continues.

La détection est discrète : les projectiles extrêmement rapides peuvent traverser
un obstacle entre deux sous-pas. Les grands empilements, le gameplay définitif et
l'export exécutable de remise nécessitent une validation complémentaire adaptée
à l'usage réel de l'équipe.
