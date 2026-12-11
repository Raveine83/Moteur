import com.team.game.rigide.*;

// Banc de diagnostic uniquement. Le gameplay peut réutiliser MondeRigide.
MondeRigide monde;
VisualisationPhysique vue;
long precedent;
boolean pause = false, octree = true, spheres = false;
int scene = 1;

void settings() { size(1200, 800); }

void setup() {
  surface.setTitle("Phase 4 - Diagnostic du moteur physique");
  frameRate(60);
  vue = new VisualisationPhysique(this, 48);
  reinitialiser();
}

void reinitialiser() {
  monde = DemoRigide.creerScene(scene);
  precedent = System.nanoTime();
}

void draw() {
  long maintenant = System.nanoTime();
  double dt = (maintenant - precedent) * 1e-9;
  precedent = maintenant;
  if (!pause) monde.avancer(dt);
  vue.dessiner(monde, octree, spheres);
  noStroke(); fill(16, 23, 35, 235); rect(0, 0, width, 100);
  fill(236, 243, 249); textSize(22); text("PHASE 4 / DIAGNOSTIC PHYSIQUE", 24, 32);
  textSize(14);
  text("1 / 2 : scene   P : pause   R : recommencer   O : octree   B : spheres", 24, 58);
  text("Contacts : " + monde.getContacts().size() + "   Paires : " + monde.getNombrePairesPotentielles()
       + "   Frame : " + nf((float)(dt * 1000), 1, 2) + " ms" + (pause ? "   PAUSE" : ""), 24, 82);
}

void keyPressed() {
  char touche = Character.toLowerCase(key);
  if (touche == '1' || touche == '2') { scene = touche - '0'; reinitialiser(); }
  if (touche == 'r') reinitialiser();
  if (touche == 'p') pause = !pause;
  if (touche == 'o') octree = !octree;
  if (touche == 'b') spheres = !spheres;
}
