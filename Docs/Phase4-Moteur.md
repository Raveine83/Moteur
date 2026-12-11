# Phase 4 : guide du moteur physique

## Périmètre et intégration

Cette livraison concerne le **moteur**. Le gameplay de la phase 4 appartient au
collègue chargé du jeu. Les deux scènes fournies sont des bancs de diagnostic sans
objectif, score, niveau ni règles de victoire.

Le dossier reçu contenait les classes des phases 1 et 2, mais pas `CorpsRigide`,
`Matrix3`, `Matrix4` et `Quaternion`. Ces prérequis de la phase 3 ont donc été ajoutés.
Si une autre version de la phase 3 existe ailleurs, il faudra raccorder son jeu à
cette API ; cette intégration ne peut pas être vérifiée sans ses sources.

Le nouveau code est dans `com.team.game.rigide`. Les classes historiques
`com.team.game.Contact`, `DetecteurCollisions` et `ResolveurContacts` restent celles
des particules. Éviter d'importer simultanément les deux packages avec `*` : importer
`com.team.game.Vecteur3D` et les classes rigides nécessaires explicitement.

## Compilation et lancement

Prérequis : JDK 17 ou supérieur, Maven, connexion Internet pour une première
récupération des dépendances. Exécuter depuis `Moteur`, le dossier du `pom.xml` :

```powershell
mvn clean package
java -cp target/game-engine-1.0.0.jar com.team.game.rigide.DemoRigide
```

Le JAR inclut ses dépendances. Le point d'entrée par défaut du JAR est conservé :
`java -jar target/game-engine-1.0.0.jar` lance toujours le jeu de blob de phase 2.

Sur la machine de développement, les commandes de validation ont utilisé le JDK
réel, car le raccourci Oracle de `java` dans le `PATH` ne répondait pas :

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-23'
mvn -o clean package
& "$env:JAVA_HOME\bin\java.exe" -cp target/game-engine-1.0.0.jar com.team.game.rigide.DemoRigide
```

`-o` signifie hors ligne : l'utiliser seulement lorsque les dépendances sont déjà
présentes. Adapter le chemin du JDK sur une autre machine.

### Processing

Après `mvn package`, ouvrir `src/sketch/Phase4/Phase4.pde` dans Processing 4.
Maven copie le JAR du moteur sans dépendances dans `src/sketch/Phase4/code/`.
Le rendu utilise JAVA2D et une projection orthographique de la géométrie 3D ; la
simulation physique comporte bien trois dimensions et trois axes de rotation.

Le rendu montre les boîtes orientées, les centres de masse, les points et normales
de contact, les sphères englobantes et les cellules de l'octree.

| Commande | Effet |
|---|---|
| `1` | Six boîtes lancées deux à deux, avec impulsions décentrées, puis chute au sol |
| `2` | Empilement de trois boîtes pour observer les contacts au repos |
| `P` | Pause ou reprise |
| `R` | Réinitialisation de la scène |
| `O` | Affichage de l'octree, activé initialement |
| `B` | Affichage des sphères englobantes |

L'export Processing, le jeu définitif, la vidéo et les diapositives de phase 4
restent à préparer avec l'équipe. La compilation Java et les rendus automatisés
sont vérifiés ; l'export et l'interaction dans l'IDE Processing ne font pas partie
de cette validation automatisée.

## Exemple minimal pour le gameplay

```java
import com.team.game.Vecteur3D;
import com.team.game.rigide.Box;
import com.team.game.rigide.MondeRigide;
import com.team.game.rigide.Plane;

MondeRigide monde = new MondeRigide();
monde.ajouter(new Plane(new Vecteur3D(0, 1, 0), 0)); // Sol y = 0.
monde.setMateriau(0.3, 0.5); // Restitution, coefficient de friction.

// Demi-dimensions : boîte de 1 x 0,6 x 0,8 m ; masse : 2 kg.
Box projectile = Box.creer(
    new Vecteur3D(-3, 3, 0), new Vecteur3D(0.5, 0.3, 0.4), 2);
monde.ajouter(projectile);

// Une impulsion instantanée hors du centre produit translation et rotation.
Vecteur3D impact = projectile.getCorps().getPosition()
    .additionner(new Vecteur3D(0, 0.2, 0));
projectile.getCorps().appliquerImpulsion(new Vecteur3D(8, 3, 0), impact);

// À chaque frame, durée mesurée en secondes par System.nanoTime().
monde.avancer(dureeFrameSecondes);

// Pour retirer un projectile devenu inutile :
monde.retirer(projectile);
```

Pour une **force continue**, la déposer dans le callback exécuté à chaque sous-pas :

```java
monde.avancer(dureeFrameSecondes, dt -> {
    if (commandeActive) {
        projectile.getCorps().ajouterForceAuPointLocal(
            new Vecteur3D(6, 0, 0), new Vecteur3D(0, 0.2, 0));
    }
});
```

La force est exprimée dans le repère du monde ; seule la position d'application de
`ajouterForceAuPointLocal` est locale. Les accumulateurs de forces et de couples
sont vidés après chaque intégration. Une force ajoutée une seule fois avant
`avancer` n'agit donc que sur le prochain sous-pas. Une impulsion ne dépend pas de
la durée du pas et convient à un tir ou à un choc instantané.

Pour une boîte immobile, utiliser `Box.creer(position, demiDimensions, 0)`.
Une seule boîte par corps est acceptée dans un monde. La fabrique calcule le
tenseur d'inertie d'une boîte homogène. Si la masse est changée ensuite avec
`setMasse`, recalculer aussi le tenseur via `setTenseurInertie` : le corps seul ne
connaît pas sa géométrie. Le constructeur `new Box(corps, demiDimensions)` ne
reconfigure pas un corps existant.

## Conventions

| Élément | Convention |
|---|---|
| Unités | Mètres, kilogrammes, secondes, radians |
| Repère | Direct ; Y vers le haut ; gravité par défaut `(0, -9.81, 0)` |
| Vecteurs | `Vecteur3D` historique, mutable ; les getters du moteur retournent des copies |
| Orientation | Quaternion unitaire `(w, x, y, z)`, local vers monde |
| Rotation | Vitesse angulaire dans le monde, en radians/seconde |
| Matrices | Vecteurs colonnes ; `Matrix3` générale, `Matrix4` limitée aux transformations rigides |
| Plan | `n · p = offset` ; le demi-espace `n · p < offset` est solide |
| Normale de contact | De B vers A ; pour un plan, vers l'espace libre et B est nul |
| Masse inverse nulle | Corps immobile, non affecté par les forces ni les impulsions |
| Matériau | Restitution dans `[0,1]`, friction positive ou nulle, communes au monde |

`Plane` normalise sa normale **et** son offset. Les objets mathématiques nouveaux
sont immuables. Les dimensions, temps, masses et coefficients invalides sont
rejetés par des exceptions explicites.

## Pipeline d'un sous-pas

1. Accumuler les forces externes et la gravité.
2. Intégrer les vitesses et positions avec Euler semi-implicite ; intégrer
   l'orientation par un quaternion axe-angle incrémental.
3. Reconstruire l'octree avec les sphères englobantes des boîtes.
4. Rechercher les paires dont les sphères se chevauchent.
5. Produire les contacts boîte-boîte et boîte-plan.
6. Effectuer 40 passages d'impulsions séquentielles.
7. Corriger les interpénétrations sans modifier les vitesses.
8. Reconstruire l'octree pour que son affichage corresponde aux positions corrigées.

`avancer` utilise un pas fixe de **1/240 s**, conserve le reliquat entre les frames
et limite le temps traité par appel à **0,1 s**. Le surplus est abandonné pour
éviter une accumulation de retard ; la simulation ralentit donc après un blocage
prolongé. `simulerPas(dt)` expose un sous-pas direct pour les tests et les outils.

La dynamique angulaire utilise `I_monde = R I_local Rᵀ` et
`α = I_monde⁻¹ (couple − ω × (I_monde ω))`. Le terme gyroscopique est explicite.

### Phase élargie

La sphère d'une boîte a pour centre son centre de masse et pour rayon la norme de
ses demi-dimensions. Elle reste englobante quelle que soit l'orientation.

L'octree adapte sa racine à tous les objets. Il subdivise les nœuds contenant plus
de quatre entrées, jusqu'à huit niveaux. Une sphère traversant une frontière reste
au nœud parent. Chaque recherche parcourt les cellules intersectées et les entrées
de leurs parents : aucune paire aux frontières n'est volontairement ignorée.
Les indices des entrées éliminent les doublons ; les paires statique/statique sont
écartées. Les plans infinis sont testés à part et ne sont pas insérés dans l'arbre.

### Phase restreinte

- **Boîte-plan** : transformer les huit sommets en coordonnées monde et tester
  leur distance signée au plan. Chaque sommet dans le demi-espace solide produit
  un contact projeté sur le plan ; le contact exact au repos est inclus.
- **Boîte-boîte** : théorème des axes séparateurs (SAT), avec les trois axes de
  chaque boîte et les neuf produits vectoriels des directions d'arêtes. Les axes
  dégénérés sont ignorés. La profondeur minimale définit la normale.
- **Contacts de faces** : découper la face incidente par les quatre bords de la
  face de référence. Conserver les points pénétrants, sans doublons.
- **Contacts d'arêtes** : calculer les points les plus proches des deux segments
  concernés, puis prendre leur milieu comme point de contact.

La collision boîte-boîte dépasse le seul test boîte-plan explicitement détaillé
dans le sujet et permet les chocs entre projectiles demandés dans sa description.
Les sphères restent des volumes de filtrage : elles ne servent pas de surfaces
de contact à la place des boîtes.

### Résolution

Au point de contact, `v_contact = v + ω × r`. Pour une direction unitaire `n`,
l'inverse de la masse effective inclut les deux masses inverses et les termes
rotationnels `(r × n) · I⁻¹(r × n)`. Une impulsion `J` produit
`Δv = J / m` et `Δω = I⁻¹(r × J)`.

Les impulsions normales sont accumulées et bornées à zéro pour éviter d'attirer
les corps. Les vitesses de restitution sont calculées avant la résolution ; les
impacts inférieurs à **0,5 m/s** ne rebondissent pas, afin de stabiliser le repos.
L'impulsion tangentielle est bornée par `μ J_normal` selon la friction de Coulomb.

La correction de position est répartie selon les masses inverses, avec une
tolérance de **0,0001 m**. Elle tient compte des déplacements déjà appliqués aux
autres contacts, pour ne pas corriger quatre fois la même pénétration face-plan.
Cette correction est translationnelle ; les rotations résultent des impulsions.

## Données pour le rendu et le gameplay

- `getBoites()` : corps, orientations et dimensions à afficher.
- `getContacts()` : contacts du dernier sous-pas, normales et impulsions résolues.
- `getCellulesOctree()` : centres, demi-tailles, profondeurs et nombres d'objets.
- `getNombrePairesPotentielles()` : compteur du filtrage de la dernière détection.
- `detecterCollisions()` : mise à jour des contacts sans simuler, par exemple à
  l'initialisation ou après une téléportation.

Les listes exposées sont non modifiables. Les contacts correspondent à la détection
précédant la correction de position : leurs points servent de diagnostic, ils ne
sont pas une nouvelle détection de l'état corrigé. Les cellules sont, elles,
reconstruites après correction. Le moteur ne fournit pas d'événements « début/fin
de collision » : le jeu peut déduire son propre état à partir des paires de corps.

## Tests et limites

```powershell
mvn test
mvn '-Dtest=com.team.game.rigide.*Test' test
```

Les rapports sont dans `target/surefire-reports/`. Le test du rendu produit six
images dans `target/verification-visuelle/phase4/`. La suite vérifie notamment les
matrices, quaternions, couples, inerties, impulsions, contacts orientés, conservation
de la quantité de mouvement et du moment cinétique, restitution, friction, repos,
empilement, indépendance de la fréquence d'affichage et génération des collisions
dans la démonstration. L'octree est comparé à une recherche exhaustive sur douze
nuages déterministes de 90 boîtes. Les axes SAT sont aussi confrontés aux projections
explicites des sommets sur 1 000 configurations orientées.

Limites assumées :

- Détection **discrète**, sans collision continue : un projectile trop rapide ou
  trop petit peut traverser un autre entre deux pas. Adapter vitesses, tailles et
  pas fixe ; une détection continue serait une évolution distincte.
- Nombre fini d'itérations, sans cache d'impulsions entre les pas ni mise en veille.
  Les grands empilements et rapports de masse extrêmes ne sont pas garantis stables.
- Correction de pénétration sans correction angulaire ; petites oscillations
  possibles dans les contacts complexes.
- Intégration explicite du terme gyroscopique : éviter les rotations extrêmes avec
  un grand pas de temps.
- Octree reconstruit plutôt que mis à jour incrémentalement ; le cas dense peut
  rester quadratique, notamment si de nombreuses sphères restent à la racine.
- Boîtes homogènes et plans fixes uniquement pour les contacts. Pas de contacts
  sphère-sphère, maillages, articulations, corps composés ou plans mobiles.
- Le visualiseur est un outil de diagnostic : grille à `y=0`, projection fixe,
  tri des faces par profondeur et aucun moteur de rendu 3D avec tampon de profondeur.
- Aucune garantie de conformité de la remise complète : le gameplay et les livrables
  de présentation doivent être intégrés et vérifiés par l'équipe.
