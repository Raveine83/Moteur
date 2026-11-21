// Phase 3 - Tir de boîtes : corps rigides et rotation.
//
// Convention d'axes : celle de Processing. x vers la droite, y vers le BAS,
// z vers l'observateur. La gravité du moteur est donc en +y.
//
// Étape 1 : une boîte (CorpsRigide) qui tourne. Le dessin utilise la matrice
// de transformation calculée par le moteur (quaternion -> Matrix3 -> Matrix4).

import com.team.game.Vecteur3D;
import com.team.game.Quaternion;
import com.team.game.CorpsRigide;
import com.team.game.Matrix3;
import com.team.game.Matrix4;
import com.team.game.TenseursInertie;

// Pas de simulation fixe, indépendant du nombre d'images par seconde.
final double PAS = 1.0 / 240.0;
double accumulateur = 0;
int dernierTemps;

// Dimensions de la boîte (pixels) et masse conventionnelle.
final float LARGEUR = 160;
final float HAUTEUR = 70;
final float PROFONDEUR = 40;
final double MASSE = 1;

CorpsRigide boite;

void settings() {
  size(1100, 700, P3D);
}

void setup() {
  surface.setTitle("Phase 3 - Corps rigides");
  frameRate(60);
  reinitialiser();
  dernierTemps = millis();
}

void reinitialiser() {
  Matrix3 tenseur = TenseursInertie.boite(MASSE, LARGEUR, HAUTEUR, PROFONDEUR);
  boite = new CorpsRigide(new Vecteur3D(width / 2.0, height / 2.0, 0), MASSE, tenseur);
  // Vitesse angulaire initiale (rad/s) autour d'un axe oblique.
  boite.setVitesseAngulaire(new Vecteur3D(1.2, 2.0, 0.8));
  // Sans amortissement pour bien voir la rotation conservée.
  boite.setDampingAngulaire(1.0);
}

void draw() {
  avancerSimulation();

  background(24);
  lights();

  dessinerBoite(boite);

  fill(255);
  textSize(14);
  hint(DISABLE_DEPTH_TEST);
  text("Orientation q = " + boite.getOrientation(), 20, 30);
  text("omega = " + boite.getVitesseAngulaire(), 20, 50);
  text("R pour réinitialiser", 20, 70);
  hint(ENABLE_DEPTH_TEST);
}

// Temps réel accumulé, sous-pas fixes. Après une pause longue, 0,1 s simulée au plus.
void avancerSimulation() {
  int maintenant = millis();
  double dt = Math.min((maintenant - dernierTemps) / 1000.0, 0.1);
  dernierTemps = maintenant;
  accumulateur += dt;
  while (accumulateur >= PAS) {
    boite.integrer(PAS);
    accumulateur -= PAS;
  }
}

// Place le repère de Processing dans le repère objet du corps rigide, avec la
// matrice du moteur, puis dessine la boîte centrée à l'origine.
void dessinerBoite(CorpsRigide c) {
  Matrix4 m = c.getTransformation();
  pushMatrix();
  applyMatrix(
    (float) m.get(0, 0), (float) m.get(0, 1), (float) m.get(0, 2), (float) m.get(0, 3),
    (float) m.get(1, 0), (float) m.get(1, 1), (float) m.get(1, 2), (float) m.get(1, 3),
    (float) m.get(2, 0), (float) m.get(2, 1), (float) m.get(2, 2), (float) m.get(2, 3),
    0, 0, 0, 1
  );
  fill(80, 160, 230);
  stroke(255);
  box(LARGEUR, HAUTEUR, PROFONDEUR);
  popMatrix();
}

void keyPressed() {
  if (key == 'r' || key == 'R') {
    reinitialiser();
  }
}
