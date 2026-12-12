# Journal technique : intervention sur le moteur de phase 4

Date : **11 décembre 2026**. Ce document décrit uniquement le travail réalisé
pendant cette intervention assistée. Il ne reconstitue pas un journal personnel
des membres de l'équipe et ne prétend pas retracer les phases antérieures.

## 1. Analyse du point de départ

Le projet reçu est un moteur Java/Processing de particules avec jeu de blob.
La suite existante comporte 152 tests, tous passés lors de la vérification initiale.
Les sources des corps rigides de phase 3 sont absentes du dossier. Les documents
de phase 4 demandent un octree ou BSP à sphères englobantes, des contacts boîte-plan,
une résolution par impulsions et l'affichage de la partition spatiale. Ils
mentionnent également des collisions entre projectiles en forme de boîtes.

Décision : créer un package `rigide` qui réutilise `Vecteur3D`, complète les
prérequis manquants et préserve le fonctionnement du moteur de particules.
La demande de l'utilisateur limite l'intervention au moteur ; le gameplay reste
à la charge de son collègue.

## 2. Fondations mathématiques et dynamique

Ajout de matrices immuables, d'un quaternion normalisé et d'un corps rigide avec
masse inverse, tenseur d'inertie, forces et couples. Les forces appliquées hors du
centre produisent un couple. Les impulsions modifient simultanément les vitesses
linéaire et angulaire. L'intégration conserve un pas fixe pour limiter les
différences de comportement liées à la fréquence d'affichage.

Vérifications : inverses et composition des matrices, quart de tour, normalisation
après 10 000 intégrations, inertie transformée, masse infinie, amortissement et
protection des états contre la mutation par les getters.

## 3. Partition de l'espace

Choix d'un octree reconstruit à partir des sphères englobantes. Difficulté principale :
ne pas perdre les collisions lorsque les volumes traversent les frontières des
cellules. Les volumes concernés restent dans un parent et chaque requête visite
tous les nœuds intersectés. La racine s'adapte aux objets qui quittent la scène.

Vérifications : égalité des paires avec une recherche exhaustive, volumes tangents,
parent/enfant, absence de doublons, racine dynamique et données de visualisation.

## 4. Géométrie des contacts

Le test boîte-plan utilise les sommets transformés et les distances signées.
Pour les collisions entre projectiles, ajout du SAT sur 15 axes, du découpage des
faces et du calcul des points proches des arêtes. Les sphères ne remplacent pas
la géométrie réelle : deux sphères peuvent se recouvrir alors que leurs boîtes
restent séparées.

Vérifications : contacts au repos, plans inclinés, normales et profondeurs,
boîtes orientées, symétrie A/B, et comparaison SAT avec une projection indépendante
des sommets. Les cas séparés uniquement par les axes croisés sont explicitement
exercés par les tests.

## 5. Résolution des contacts

Choix d'impulsions séquentielles accumulées, avec restitution et friction.
La masse effective incorpore le tenseur d'inertie. Le rebond est désactivé sous
un petit seuil de vitesse pour permettre le repos. La correction géométrique
est séparée des vitesses et mise à jour après chaque déplacement.

Point de vigilance : un contact face-plan produit plusieurs points. Corriger
chaque point avec sa profondeur initiale entière aurait déplacé la boîte trop
loin. Le calcul de profondeur restante tient compte des corrections déjà reçues.

Vérifications : collisions élastiques de masses égales et différentes, conservation
de la quantité de mouvement et du moment cinétique, rotation après impact décentré,
absence d'attraction, friction, chute pendant dix secondes et pile de trois boîtes.

## 6. Intégration et démonstration

Ajout d'un monde à pas fixe, d'un callback pour les forces continues et d'un rendu
Processing de diagnostic. Deux scènes montrent les chocs entre boîtes, les impacts
au sol et le repos d'un empilement. L'octree, les sphères, les centres de masse et
les contacts sont observables. Un sketch Processing et la copie du JAR pendant
le build facilitent la reprise par le collègue chargé du gameplay.

Le rendu orthographique JAVA2D évite de dépendre d'un contexte OpenGL pour les tests.
La physique reste intégralement 3D. Les tests de rendu enregistrent six images
pour inspection visuelle, sans ouvrir de fenêtre interactive.

## 7. Validation et suite du projet

Les commandes, résultats de validation et fichiers livrés sont consignés dans
[le bilan](Phase4-Bilan.md). Les limites techniques et exemples d'API figurent dans
[le guide moteur](Phase4-Moteur.md).

Travail restant pour l'équipe : intégrer le gameplay définitif, vérifier son
comportement avec les vitesses réellement utilisées, préparer l'export Processing,
les supports oraux et la vidéo, puis tester l'ensemble sur la machine de présentation.
Les grilles fournies dans le message et le PDF n'utilisent pas la même répartition
des points ; aucune répartition n'a été substituée à celle de l'utilisateur ici.
