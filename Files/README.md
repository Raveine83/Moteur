# Moteur physique — Jeu de tir de boîtes (phase 3)

Projet de l’équipe **Sonic** (Groupe 2) — Phase #3 : corps rigides et rotation, cours 8INF935, UQAC.

## Contexte

Cette phase spécialise le moteur physique des phases 1 et 2 par l’ajout de la **physique rotationnelle**. Le projet contient :

- `Quaternion` : orientation (produit de Hamilton, rotation `q p q*`, exponentiation, SLERP, intégration à partir de la vitesse angulaire) ;
- `Matrix3` et `Matrix4` : matrices de rotation, tenseurs d’inertie et transformation affine (3×4) ;
- `TenseursInertie` : tenseurs des solides usuels et théorème des axes parallèles ;
- `CorpsRigide` : une `Particule` avec orientation, vitesse angulaire, accumulateur de couples et un intégrateur complet ;
- un jeu de tir balistique en 3D avec Processing : on lance des boîtes en leur appliquant une force **hors de leur centre de masse**, pour les faire tourner. Le centre de masse et la rotation sont clairement visibles.

Le moteur est écrit en Java (Maven, tests JUnit). Le jeu est un sketch Processing (P3D) qui importe le moteur sous forme de jar. Les collisions ne sont pas gérées dans cette phase.

## Prérequis

- JDK 17
- Maven
- [Processing 4](https://processing.org/download)

## Lancer le jeu

1. Compiler le moteur et générer le jar (les tests sont exécutés au passage) :

   ```bash
   mvn package
   ```

   Le jar est copié automatiquement dans `src/sketch/Phase3/code/game-engine.jar`. Ce fichier n’est pas versionné : il faut refaire cette étape après un `git clone` ou après une modification du moteur.

2. Ouvrir `src/sketch/Phase3/Phase3.pde` dans Processing, puis cliquer sur **Run**.

Dans le dossier de remise, on peut aussi lancer directement `Application/Phase3.exe` (garder tout le dossier `Application`, qui contient son propre Java).

Pour lancer uniquement les tests unitaires : `mvn test`.

## Contrôles

| Action | Commande |
|---|---|
| Direction et élévation du tir | Flèches |
| Puissance | `W` / `S` |
| Point d’application de la force | `J` / `L`, `I` / `K`, `U` / `O` (axes x, y, z de la boîte) |
| Lancer | `Espace` |
| Tir suivant / nouvelle partie | `N` / `R` |
| Choisir l’objet | `1` Cube, `2` Planche, `3` Barre |
| Boîte de référence (force au centre de masse) | `C` |
| Terme gyroscopique | `G` (avant le tir) |
| Ralenti | `M` |
| Panneau quaternion et matrices | `P` |
| Caméra | Glisser la souris pour orbiter, molette pour zoomer |

Le but est de poser la boîte sur les cibles : jusqu’à 100 points selon la distance, plus 50 points si la face au sol a la couleur de la cible. Une partie compte 5 essais.

Sphère jaune : centre de masse. Point rouge : point d’application de la force. Axes rouge, vert, bleu : axes locaux x, y, z de la boîte. Ligne blanche : trajectoire prévue. Ligne jaune : trajectoire réelle.

## Comment ça fonctionne

### Structure du projet

```
src/main/java/com/team/game/   Moteur (Java) : Vecteur3D, Particule, Quaternion, Matrix3, Matrix4,
                               TenseursInertie, CorpsRigide, ForceAuPoint, et le moteur des phases 1 et 2
src/test/java/com/team/game/   Tests unitaires JUnit
src/sketch/Phase3/             Jeu de la phase 3 (Processing) : Phase3.pde
pom.xml                        Build Maven (génère le jar du moteur)
.github/workflows/ci.yml       CI : compilation, tests et livrable
Docs/, Files/                  Diapositives et vidéo de démonstration
```

### Le moteur rotationnel

À chaque pas de simulation (fixe, 1/240 s), `CorpsRigide.integrer(dt)` applique :

```
a  = (somme des forces) / m              alpha = J⁻¹ · (somme des couples)
position += vitesse * dt                 orientation = normaliser(q + ½ [0, ω] q dt)
vitesse  += a * dt                       ω += alpha * dt
vitesse  *= damping ^ dt                 ω *= dampingAngulaire ^ dt
```

- Une force appliquée en un point crée un couple `τ = r × F`, avec `r = point − centre de masse`. Les couples s’additionnent un à un (principe de d’Alembert).
- `J⁻¹` du monde est recalculé à chaque pas : `J⁻¹ = R J⁻¹ₗₒc Rᵀ`, avec `R` la matrice de l’orientation.
- Le quaternion est renormalisé à chaque pas pour éviter la dérive due à Euler explicite.
- Le terme gyroscopique `−ω × (J ω)` est optionnel (désactivé par défaut, conforme au cours).
- Le jeu dessine la boîte avec la matrice du moteur (`getTransformation()`, passée à `applyMatrix`).

Les unités sont des pixels (px, px/s, px/s²) et une masse conventionnelle, pas des unités SI.

### Tests

`QuaternionTest`, `Matrix3Test`, `Matrix4Test`, `TenseursInertieTest` et `CorpsRigideTest` couvrent la phase 3, dans une suite de 267 tests pour tout le moteur. Le code du sketch (`.pde`) n’est pas testé automatiquement : Processing le compile en une classe dérivée de `PApplet`, ce qui empêche de le tester avec JUnit directement.

### Limites

Euler explicite (dérive d’énergie possible, non mesurée), aucune collision entre corps rigides, sol approximatif, boîtes homogènes seulement.

### Intégration continue

Le workflow GitHub Actions compile et exécute les tests à chaque push. Sur `master` et `dev`, il assemble aussi le livrable selon la structure demandée (`Application`, `Sources`, `Docs`, `Files`).
