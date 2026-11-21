// Phase 3 - Tir de boîtes : corps rigides et rotation.
//
// Convention d'axes : celle de Processing. x vers la droite, y vers le BAS,
// z vers l'observateur. La gravité du moteur est donc en +y.
//
// Étape 0 : vérifie que le renderer P3D démarre et que le moteur est
// accessible depuis le sketch.

import com.team.game.Vecteur3D;
import com.team.game.Quaternion;
import com.team.game.CorpsRigide;

void settings() {
  size(1100, 700, P3D);
}

void setup() {
  surface.setTitle("Phase 3 - Corps rigides");
  frameRate(60);
}

void draw() {
  background(24);
  lights();

  // Appel du moteur : rotation de 90 degrés autour de z appliquée à (1, 0, 0).
  Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(0, 0, 1), HALF_PI);
  Vecteur3D v = q.tourner(new Vecteur3D(1, 0, 0));

  fill(255);
  textSize(16);
  text("Moteur chargé, P3D actif", 20, 30);
  text("q = " + q, 20, 55);
  text("q tourne (1,0,0) en " + v, 20, 80);
}
