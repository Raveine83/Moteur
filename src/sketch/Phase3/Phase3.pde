// Phase 3 - Tir de boîtes : corps rigides et rotation.
//
// Convention d'axes : celle de Processing. x vers la droite, y vers le BAS,
// z vers l'observateur. La gravité est donc en +y.
//
// Étape 2 : lisibilité du mouvement.
//   - centre de masse visible (sphère jaune, dessinée par-dessus la boîte)
//   - axes locaux de la boîte (x rouge, y vert, z bleu)
//   - faces de couleurs différentes, boîte semi-transparente
//   - point d'application de la force (rouge) et flèche de la force
//   - trace de la trajectoire du centre de masse
//   - caméra orbitale (glisser la souris, molette pour zoomer)
//
// ESPACE lance la boîte : une force est appliquée pendant 0,1 s en un point
// de la boîte qui n'est pas le centre de masse. R réinitialise.

import com.team.game.Vecteur3D;
import com.team.game.CorpsRigide;
import com.team.game.Matrix3;
import com.team.game.Matrix4;
import com.team.game.TenseursInertie;
import java.util.ArrayList;

// Pas de simulation fixe, indépendant du nombre d'images par seconde.
final double PAS = 1.0 / 240.0;
double accumulateur = 0;
int dernierTemps;

// Objets disponibles : nom, largeur (x), hauteur (y), profondeur (z), masse.
// Dimensions en pixels, masse conventionnelle. Le tenseur d'inertie vient de
// TenseursInertie.boite : même poussée, mais rotations très différentes.
final String[] NOMS = { "Cube", "Planche", "Barre" };
final float[][] DIMENSIONS = {
  { 90, 90, 90 },
  { 200, 20, 110 },
  { 260, 30, 30 }
};
final double[] MASSES = { 1, 1, 2 };

int objetCourant = 0;
float largeur = 90;
float hauteur = 90;
float profondeur = 90;
double masse = 1;

// Monde. Le sol est provisoire : la collision n'est pas demandée en phase 3.
final double GRAVITE = 300;
final float SOL = 560;

// Poussée de lancement : force constante pendant DUREE_POUSSEE secondes.
final double DUREE_POUSSEE = 0.1;
Vecteur3D forceLancement = new Vecteur3D();
Vecteur3D pointForceLocal = new Vecteur3D(60, -25, 15);

// Paramètres réglés par le joueur avant le tir.
float directionTir = 0;        // angle horizontal (rad), 0 = vers +x
float elevationTir = 0.95;     // angle vers le haut (rad)
float puissance = 4000;        // intensité de la force (px/s^2 pour une masse de 1)

// ---------- JEU ----------
// Cibles posées au sol : position (x, z), rayon et face de la boîte à
// présenter au sol pour le bonus. Faces : 0 = verte (axe x), 1 = bleue (axe y),
// 2 = rouge (axe z), peu importe le côté.
final float[][] CIBLES = {
  { 820, 0, 70, 2 },      // atteinte avec les réglages par défaut (cube)
  { 620, -110, 60, 0 },
  { 1000, 110, 70, 1 }
};
final String[] NOMS_FACES = { "verte", "bleue", "rouge" };
final int[] COULEURS_FACES = { 0xFF50C85A, 0xFF5082F0, 0xFFE65050 };
final int ESSAIS_PAR_PARTIE = 5;
final int POINTS_MAX_CIBLE = 100;
final int BONUS_FACE = 50;

int score = 0;
int essaisRestants = ESSAIS_PAR_PARTIE;
boolean atterri = false;
String message = "Règle le tir puis appuie sur ESPACE.";

// ---------- OUTILS PÉDAGOGIQUES ----------
// C : boîte de référence, lancée avec la MÊME force mais appliquée au centre
//     de masse (aucun couple) : même parabole, aucune rotation.
// G : terme gyroscopique -omega x (J omega) (équation d'Euler).
// M : ralenti (x0,25).   P : panneau quaternion / matrice de rotation.
CorpsRigide boiteRef;
boolean comparaison = false;
boolean gyroscopique = false;
boolean panneauMaths = false;
boolean dessinReference = false;
double echelleTemps = 1.0;
final float DECALAGE_REFERENCE_Z = -170;

CorpsRigide boite;
boolean lancee;
double poussee;
ArrayList<PVector> trace = new ArrayList<PVector>();

// Caméra orbitale autour du centre de la scène.
float azimut = 0.5;
float elevation = 0.25;
float distanceCamera = 1100;

void settings() {
  size(1100, 700, P3D);
}

void setup() {
  surface.setTitle("Phase 3 - Corps rigides");
  frameRate(60);
  choisirObjet(0);
  dernierTemps = millis();
}

// Change d'objet : le point d'application revient à un coin de la nouvelle
// boîte (proportionnel à ses dimensions), puis la scène est réinitialisée.
void choisirObjet(int indice) {
  objetCourant = indice;
  float[] d = DIMENSIONS[indice];
  pointForceLocal = new Vecteur3D(d[0] * 0.375, -d[1] * 0.35, d[2] * 0.375);
  reinitialiser();
}

// Borne un point à l'intérieur de la boîte courante.
Vecteur3D limiterAuxDimensions(double x, double y, double z) {
  return new Vecteur3D(
    Math.max(-largeur / 2, Math.min(largeur / 2, x)),
    Math.max(-hauteur / 2, Math.min(hauteur / 2, y)),
    Math.max(-profondeur / 2, Math.min(profondeur / 2, z))
  );
}

void reinitialiser() {
  largeur = DIMENSIONS[objetCourant][0];
  hauteur = DIMENSIONS[objetCourant][1];
  profondeur = DIMENSIONS[objetCourant][2];
  masse = MASSES[objetCourant];
  Matrix3 tenseur = TenseursInertie.boite(masse, largeur, hauteur, profondeur);
  boite = new CorpsRigide(
    new Vecteur3D(width / 2.0 - 250, SOL - hauteur / 2 - 25, 0), masse, tenseur);
  boite.setDampingAngulaire(1.0);
  boite.setTermeGyroscopique(gyroscopique);
  // Boîte de référence : même objet, décalée en z pour ne pas se superposer.
  boiteRef = new CorpsRigide(
    new Vecteur3D(width / 2.0 - 250, SOL - hauteur / 2 - 25, DECALAGE_REFERENCE_Z),
    masse, tenseur);
  boiteRef.setDampingAngulaire(1.0);
  boiteRef.setTermeGyroscopique(gyroscopique);
  lancee = false;
  atterri = false;
  poussee = 0;
  trace.clear();
}

// Nouvelle partie : score et essais remis à zéro.
void nouvellePartie() {
  score = 0;
  essaisRestants = ESSAIS_PAR_PARTIE;
  message = "Règle le tir puis appuie sur ESPACE.";
  reinitialiser();
}

// Tir suivant : même partie, boîte remise au départ.
void tirSuivant() {
  if (essaisRestants > 0 && (!lancee || atterri)) {
    reinitialiser();
  }
}

// Face de la boîte tournée vers le sol : l'axe local dont la direction dans
// le monde est la plus alignée avec la verticale (y).
int faceAuSol() {
  double meilleur = -1;
  int axe = 0;
  Vecteur3D[] axes = {
    new Vecteur3D(1, 0, 0), new Vecteur3D(0, 1, 0), new Vecteur3D(0, 0, 1)
  };
  for (int i = 0; i < 3; i++) {
    double alignement = Math.abs(boite.directionLocalVersMonde(axes[i]).getY());
    if (alignement > meilleur) {
      meilleur = alignement;
      axe = i;
    }
  }
  return axe;
}

// Appelé une fois, quand la boîte touche le sol : calcule le score.
void atterrir() {
  atterri = true;
  double x = boite.getPosition().getX();
  double z = boite.getPosition().getZ();
  int face = faceAuSol();

  int meilleurPoints = 0;
  String detail = "Raté : aucune cible touchée.";
  for (float[] c : CIBLES) {
    double distance = Math.hypot(x - c[0], z - c[1]);
    if (distance <= c[2]) {
      int points = (int) Math.round(POINTS_MAX_CIBLE * (1 - distance / c[2]));
      boolean bonus = face == (int) c[3];
      if (bonus) {
        points += BONUS_FACE;
      }
      if (points >= meilleurPoints) {
        meilleurPoints = points;
        detail = "Cible touchée : " + points + " points"
          + (bonus ? " (bonus face " + NOMS_FACES[face] + ")" : " (face au sol : " + NOMS_FACES[face] + ")");
      }
    }
  }
  score += meilleurPoints;
  message = detail;
}

// Force de lancement construite à partir de la direction, de l'élévation et
// de la puissance. L'axe y pointe vers le bas : "vers le haut" est -y.
void recalculerForce() {
  forceLancement = new Vecteur3D(
    puissance * cos(elevationTir) * cos(directionTir),
    -puissance * sin(elevationTir),
    puissance * cos(elevationTir) * sin(directionTir)
  );
}

void lancer() {
  if (!lancee && essaisRestants > 0) {
    essaisRestants--;
    message = "En vol...";
    recalculerForce();
    lancee = true;
    poussee = DUREE_POUSSEE;
  }
}

void draw() {
  if (!lancee) {
    recalculerForce();
  }
  avancerSimulation();

  background(24);
  placerCamera();
  lights();

  dessinerSol();
  dessinerCibles();
  dessinerTrace();
  if (!lancee) {
    dessinerPrevision();
  }
  if (comparaison) {
    dessinReference = true;
    dessinerBoite(boiteRef);
    dessinReference = false;
    dessinerCentreDeMasse(boiteRef);
  }
  dessinerBoite(boite);
  dessinerPointEtFleche(boite);
  dessinerCentreDeMasse(boite);

  dessinerHud();
}

// ---------- SIMULATION ----------

// Temps réel accumulé, sous-pas fixes. Après une pause longue, 0,1 s simulée au plus.
void avancerSimulation() {
  int maintenant = millis();
  double dt = Math.min((maintenant - dernierTemps) / 1000.0, 0.1);
  dernierTemps = maintenant;
  dt *= echelleTemps;
  if (!lancee || enAttente()) {
    return;
  }
  accumulateur += dt;
  while (accumulateur >= PAS && !enAttente()) {
    // Gravité : appliquée au centre de masse, donc sans couple.
    boite.ajouterForce(new Vecteur3D(0, GRAVITE * masse, 0));
    boiteRef.ajouterForce(new Vecteur3D(0, GRAVITE * masse, 0));
    // Poussée : force hors du centre de masse, donc avec couple.
    if (poussee > 0) {
      boite.ajouterForceAuPointLocal(forceLancement, pointForceLocal);
      // Référence : la même force au centre de masse (couple nul).
      boiteRef.ajouterForceAuPointLocal(forceLancement, new Vecteur3D());
      poussee -= PAS;
    }
    boite.integrer(PAS);
    boiteRef.integrer(PAS);
    accumulateur -= PAS;
  }
  trace.add(vecteurVersPVector(boite.getPosition()));
  if (trace.size() > 900) {
    trace.remove(0);
  }
  if (enAttente() && !atterri) {
    atterrir();
  }
}

// La boîte s'arrête une fois au sol (provisoire).
boolean enAttente() {
  return poussee <= 0 && boite.getPosition().getY() > SOL - hauteur / 2
    && boite.getVitesse().getY() > 0;
}

// ---------- CAMÉRA ----------

void placerCamera() {
  float cibleX = width / 2.0;
  float cibleY = height / 2.0;
  float cibleZ = 0;
  float x = cibleX + distanceCamera * cos(elevation) * sin(azimut);
  float y = cibleY - distanceCamera * sin(elevation);
  float z = cibleZ + distanceCamera * cos(elevation) * cos(azimut);
  camera(x, y, z, cibleX, cibleY, cibleZ, 0, 1, 0);
  perspective(PI / 3.0, (float) width / height, 10, 5000);
}

void mouseDragged() {
  azimut -= (mouseX - pmouseX) * 0.01;
  elevation = constrain(elevation + (mouseY - pmouseY) * 0.01, -0.2, 1.4);
}

void mouseWheel(MouseEvent e) {
  distanceCamera = constrain(distanceCamera + e.getCount() * 40, 400, 2500);
}

// ---------- DESSIN ----------

void dessinerSol() {
  stroke(70);
  strokeWeight(1);
  for (int i = -1000; i <= 2000; i += 100) {
    line(i, SOL, -800, i, SOL, 800);
  }
  for (int k = -800; k <= 800; k += 100) {
    line(-1000, SOL, k, 2000, SOL, k);
  }
}

// Disques posés au sol, de la couleur de la face demandée pour le bonus.
void dessinerCibles() {
  noStroke();
  for (float[] c : CIBLES) {
    fill(COULEURS_FACES[(int) c[3]], 200);
    pushMatrix();
    translate(c[0], SOL - 1, c[1]);
    beginShape(TRIANGLE_FAN);
    vertex(0, 0, 0);
    for (int i = 0; i <= 32; i++) {
      float angle = TWO_PI * i / 32;
      vertex(c[2] * cos(angle), 0, c[2] * sin(angle));
    }
    endShape();
    popMatrix();
  }
}

// Prévision de la parabole du centre de masse. La vitesse de départ est
// l'impulsion F * duree / m : elle ne dépend PAS du point d'application,
// seule la rotation en dépend.
void dessinerPrevision() {
  Vecteur3D v0 = forceLancement.fois(DUREE_POUSSEE / masse);
  Vecteur3D p0 = boite.getPosition();
  stroke(255, 255, 255, 120);
  strokeWeight(2);
  noFill();
  beginShape();
  for (float t = 0; t < 4; t += 0.05) {
    float x = (float) (p0.getX() + v0.getX() * t);
    float y = (float) (p0.getY() + v0.getY() * t + 0.5 * GRAVITE * t * t);
    float z = (float) (p0.getZ() + v0.getZ() * t);
    if (y > SOL) {
      break;
    }
    vertex(x, y, z);
  }
  endShape();
  strokeWeight(1);
}

void dessinerTrace() {
  stroke(255, 220, 0, 160);
  strokeWeight(2);
  noFill();
  beginShape();
  for (PVector p : trace) {
    vertex(p.x, p.y, p.z);
  }
  endShape();
  strokeWeight(1);
}

// Place le repère de Processing dans le repère objet du corps rigide, avec la
// matrice du moteur (quaternion -> Matrix3 -> Matrix4).
void appliquerTransformation(CorpsRigide c) {
  Matrix4 m = c.getTransformation();
  applyMatrix(
    (float) m.get(0, 0), (float) m.get(0, 1), (float) m.get(0, 2), (float) m.get(0, 3),
    (float) m.get(1, 0), (float) m.get(1, 1), (float) m.get(1, 2), (float) m.get(1, 3),
    (float) m.get(2, 0), (float) m.get(2, 1), (float) m.get(2, 2), (float) m.get(2, 3),
    0, 0, 0, 1
  );
}

void dessinerBoite(CorpsRigide c) {
  pushMatrix();
  appliquerTransformation(c);

  float a = largeur / 2, b = hauteur / 2, p = profondeur / 2;
  stroke(255, 180);
  strokeWeight(1);
  // Une couleur par face, semi-transparente pour voir le centre de masse.
  face(color(230, 80, 80, 150), -a, -b, p, a, -b, p, a, b, p, -a, b, p);       // +z
  face(color(130, 40, 40, 150), -a, -b, -p, -a, b, -p, a, b, -p, a, -b, -p);   // -z
  face(color(80, 200, 90, 150), a, -b, -p, a, b, -p, a, b, p, a, -b, p);       // +x
  face(color(40, 110, 50, 150), -a, -b, -p, -a, -b, p, -a, b, p, -a, b, -p);   // -x
  face(color(80, 130, 240, 150), -a, b, -p, -a, b, p, a, b, p, a, b, -p);      // +y
  face(color(40, 70, 130, 150), -a, -b, -p, a, -b, -p, a, -b, p, -a, -b, p);   // -y

  // Axes locaux : x rouge, y vert, z bleu.
  strokeWeight(3);
  stroke(255, 60, 60);
  line(0, 0, 0, 110, 0, 0);
  stroke(60, 255, 60);
  line(0, 0, 0, 0, 110, 0);
  stroke(80, 140, 255);
  line(0, 0, 0, 0, 0, 110);
  strokeWeight(1);

  popMatrix();
}

void face(color c, float x1, float y1, float z1, float x2, float y2, float z2,
          float x3, float y3, float z3, float x4, float y4, float z4) {
  // La boîte de référence est grise, pour ne pas la confondre avec la boîte jouée.
  fill(dessinReference ? color(170, 170, 170, 110) : c);
  beginShape(QUADS);
  vertex(x1, y1, z1);
  vertex(x2, y2, z2);
  vertex(x3, y3, z3);
  vertex(x4, y4, z4);
  endShape();
}

// Point d'application de la force (qui tourne avec la boîte) et flèche de la force.
void dessinerPointEtFleche(CorpsRigide c) {
  Vecteur3D pointMonde = c.pointLocalVersMonde(pointForceLocal);
  float px = (float) pointMonde.getX();
  float py = (float) pointMonde.getY();
  float pz = (float) pointMonde.getZ();

  hint(DISABLE_DEPTH_TEST);
  noStroke();
  fill(255, 60, 60);
  pushMatrix();
  translate(px, py, pz);
  sphere(7);
  popMatrix();

  // La flèche n'est montrée qu'avant le lancer et pendant la poussée.
  if (!lancee || poussee > 0) {
    float echelle = 0.05;
    float fx = (float) forceLancement.getX() * echelle;
    float fy = (float) forceLancement.getY() * echelle;
    float fz = (float) forceLancement.getZ() * echelle;
    stroke(255, 60, 60);
    strokeWeight(4);
    line(px - fx, py - fy, pz - fz, px, py, pz);
    strokeWeight(1);
  }
  hint(ENABLE_DEPTH_TEST);
}

// Le centre de masse est dessiné par-dessus tout : toujours visible.
void dessinerCentreDeMasse(CorpsRigide c) {
  hint(DISABLE_DEPTH_TEST);
  noStroke();
  fill(255, 230, 0);
  pushMatrix();
  translate((float) c.getPosition().getX(), (float) c.getPosition().getY(),
            (float) c.getPosition().getZ());
  sphere(10);
  popMatrix();
  hint(ENABLE_DEPTH_TEST);
}

void dessinerHud() {
  camera();
  noLights();
  hint(DISABLE_DEPTH_TEST);
  fill(255);
  textSize(14);
  text("ESPACE : lancer   N : tir suivant   R : nouvelle partie   souris : orbite   molette : zoom", 20, 25);
  text("Flèches : direction / élévation   W-S : puissance   J-L, I-K, U-O : point d'application",
    20, height - 90);
  text("1 : cube   2 : planche   3 : barre   |   C : comparaison   G : gyroscopique   M : ralenti   P : maths",
    20, height - 70);
  text("Comparaison : " + (comparaison ? "OUI" : "non")
    + "   Gyroscopique : " + (gyroscopique ? "OUI" : "non")
    + "   Vitesse : " + (echelleTemps == 1.0 ? "normale" : "ralenti x0,25"), 20, 190);
  if (comparaison) {
    fill(190);
    text("Gris : référence, même force appliquée au centre de masse (pas de rotation)", 20, 210);
  }
  if (panneauMaths) {
    dessinerPanneauMaths();
  }
  text("Direction : " + nf(degrees(directionTir), 0, 0) + "°   élévation : "
    + nf(degrees(elevationTir), 0, 0) + "°   puissance : " + nf(puissance, 0, 0), 20, 50);
  text("Point d'application (repère de la boîte) : " + pointForceLocal, 20, 70);
  if (!lancee) {
    // Couple de la poussée : tau = r x F (r = point - centre de masse).
    text("Couple r x F = " + pointForceLocal.produitVectoriel(forceLancement), 20, 90);
  }
  text("Orientation q = " + boite.getOrientation(), 20, 110);
  text("omega = " + boite.getVitesseAngulaire(), 20, 130);
  // Objet courant : masse et moments d'inertie principaux (tenseur local, diagonal).
  Matrix3 j = boite.getTenseurInertieLocal();
  text("Objet : " + NOMS[objetCourant] + "   m = " + nf((float) masse, 0, 1)
    + "   Jxx = " + nf((float) j.get(0, 0), 0, 0) + "   Jyy = " + nf((float) j.get(1, 1), 0, 0)
    + "   Jzz = " + nf((float) j.get(2, 2), 0, 0), 20, 150);
  text("Énergie cinétique = " + nf((float) boite.energieCinetique(), 0, 0)
    + "   |L| = " + nf((float) boite.momentCinetique().norme(), 0, 0), 20, 170);
  // Jeu : score, essais, résultat du dernier tir.
  textSize(20);
  fill(255);
  text("Score : " + score + "   Essais restants : " + essaisRestants, width - 380, 30);
  textSize(14);
  text(message, width - 380, 55);
  if (essaisRestants == 0 && (atterri || !lancee)) {
    fill(255, 230, 0);
    textSize(24);
    text("Partie terminée : " + score + " points. R pour rejouer.", width - 480, 90);
    textSize(14);
  }
  // Légende des cibles : la couleur indique la face à présenter au sol.
  fill(255);
  text("Cibles : la couleur = face à présenter au sol pour le bonus (+" + BONUS_FACE + ")",
    width - 520, height - 30);
  fill(255, 230, 0);
  text("Jaune : centre de masse", 20, height - 50);
  fill(255, 60, 60);
  text("Rouge : point d'application de la force", 20, height - 30);
  hint(ENABLE_DEPTH_TEST);
}

// Panneau pour l'oral : le quaternion d'orientation, la matrice de rotation
// qui en est déduite (utilisée pour dessiner), et le tenseur d'inertie dans le monde.
void dessinerPanneauMaths() {
  Matrix3 r = boite.getOrientation().versMatrix3();
  Matrix3 jm = boite.getTenseurInertieMonde();
  float x = width - 360;
  float y = 130;
  fill(0, 0, 0, 150);
  noStroke();
  rect(x - 12, y - 22, 350, 270);
  fill(255);
  text("Quaternion q = [w, (x, y, z)]", x, y);
  text(nf((float) boite.getOrientation().getW(), 1, 3) + "  ("
    + nf((float) boite.getOrientation().getX(), 1, 3) + ", "
    + nf((float) boite.getOrientation().getY(), 1, 3) + ", "
    + nf((float) boite.getOrientation().getZ(), 1, 3) + ")", x, y + 20);
  text("|q| = " + nf((float) boite.getOrientation().norme(), 1, 4), x, y + 40);
  text("Matrice de rotation R(q)", x, y + 70);
  for (int i = 0; i < 3; i++) {
    text(ligneMatrice(r, i), x, y + 90 + 20 * i);
  }
  text("Tenseur d'inertie monde J = R Jloc R^T", x, y + 160);
  for (int i = 0; i < 3; i++) {
    text(ligneMatrice(jm, i), x, y + 180 + 20 * i);
  }
}

String ligneMatrice(Matrix3 m, int i) {
  return nf((float) m.get(i, 0), 1, 2) + "   " + nf((float) m.get(i, 1), 1, 2)
    + "   " + nf((float) m.get(i, 2), 1, 2);
}

PVector vecteurVersPVector(Vecteur3D v) {
  return new PVector((float) v.getX(), (float) v.getY(), (float) v.getZ());
}

void keyPressed() {
  if (key == 'r' || key == 'R') {
    nouvellePartie();
    return;
  }
  if (key == 'n' || key == 'N') {
    tirSuivant();
    return;
  }
  if (key == 'c' || key == 'C') {
    comparaison = !comparaison;
    return;
  }
  if (key == 'g' || key == 'G') {
    // Le terme gyroscopique se règle avant le tir, pour ne pas changer un vol en cours.
    if (!lancee) {
      gyroscopique = !gyroscopique;
      boite.setTermeGyroscopique(gyroscopique);
      boiteRef.setTermeGyroscopique(gyroscopique);
    }
    return;
  }
  if (key == 'm' || key == 'M') {
    echelleTemps = echelleTemps == 1.0 ? 0.25 : 1.0;
    return;
  }
  if (key == 'p' || key == 'P') {
    panneauMaths = !panneauMaths;
    return;
  }
  if (key == ' ') {
    lancer();
    return;
  }
  if (key >= '1' && key <= '3') {
    // Pas de changement d'objet pendant un vol.
    if (!lancee || atterri) {
      choisirObjet(key - '1');
    }
    return;
  }
  // Les réglages ne changent plus une fois la boîte lancée.
  if (lancee) {
    return;
  }
  if (key == CODED) {
    if (keyCode == LEFT) {
      directionTir -= 0.05;
    } else if (keyCode == RIGHT) {
      directionTir += 0.05;
    } else if (keyCode == UP) {
      elevationTir = constrain(elevationTir + 0.03, 0.1, 1.45);
    } else if (keyCode == DOWN) {
      elevationTir = constrain(elevationTir - 0.03, 0.1, 1.45);
    }
    return;
  }
  char k = Character.toLowerCase(key);
  if (k == 'w') {
    puissance = constrain(puissance + 200, 1000, 8000);
  } else if (k == 's') {
    puissance = constrain(puissance - 200, 1000, 8000);
  } else {
    deplacerPoint(k);
  }
}

// Déplace le point d'application dans la boîte (repère de l'objet), par pas
// de 5 pixels, sans sortir de la boîte.
void deplacerPoint(char k) {
  double x = pointForceLocal.getX();
  double y = pointForceLocal.getY();
  double z = pointForceLocal.getZ();
  if (k == 'j') x -= 5;
  if (k == 'l') x += 5;
  if (k == 'i') y -= 5;
  if (k == 'k') y += 5;
  if (k == 'u') z -= 5;
  if (k == 'o') z += 5;
  pointForceLocal = limiterAuxDimensions(x, y, z);
}
