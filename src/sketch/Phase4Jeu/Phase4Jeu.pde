// Phase 4 - Tir de caisses : collisions entre corps rigides.
//
// Jeu de demonstration du moteur de phase 4 (package com.team.game.rigide) :
//   - phase elargie : octree a spheres englobantes, visible en temps reel
//     (touche O) et en vue de dessus dans la mini-carte ;
//   - phase restreinte : contacts boite-plan (sommets) et boite-boite (SAT a
//     15 axes, decoupage des faces) visibles avec la touche C ;
//   - resolution par impulsions (restitution, friction, rotation).
//
// BUT : renverser les caisses d'une structure avec un nombre limite de tirs.
// Chaque tir lance une boite avec une impulsion appliquee EN DEHORS du centre
// de masse : elle part donc en tournant, comme en phase 3. La rafale (F) lance
// trois boites a des vitesses differentes : la plus rapide rattrape les autres
// et les projectiles s'entrechoquent avant meme d'atteindre la cible.
//
// Convention : le moteur est en metres, Y vers le HAUT. Processing a Y vers le
// bas : on dessine donc (x, -y, z), et la matrice de rotation R devient F R F
// avec F = diag(1, -1, 1) (c'est toujours une rotation, aucun miroir de faces).

import com.team.game.Vecteur3D;
import com.team.game.rigide.Box;
import com.team.game.rigide.Contact;
import com.team.game.rigide.Matrix3;
import com.team.game.rigide.MondeRigide;
import com.team.game.rigide.Octree;
import com.team.game.rigide.Plane;
import java.util.ArrayList;
import java.util.IdentityHashMap;

// ---------- MONDE ----------
MondeRigide monde;
final Vecteur3D LANCEUR = new Vecteur3D(-7.0, 1.2, 0.0);
final int MAX_PROJECTILES = 14;

// Structures : nom, tirs autorises, proportion de caisses a renverser.
final String[] NOMS_NIVEAUX = { "Le mur", "La tour", "La pyramide derriere un rempart" };
final int[] TIRS_NIVEAU = { 5, 5, 6 };
final double SEUIL_REUSSITE = 0.7;
final double DEPLACEMENT_RENVERSE = 0.7; // metres

// Projectiles : nom, demi-dimensions (m), masse (kg).
final String[] NOMS_TYPES = { "Cube", "Planche", "Barre" };
final double[][] DEMI_TYPES = { { 0.35, 0.35, 0.35 }, { 0.7, 0.1, 0.4 }, { 0.9, 0.15, 0.15 } };
final double[] MASSE_TYPES = { 2.0, 2.0, 3.0 };

class Cible {
  Box boite;
  Vecteur3D depart;
  boolean renversee = false;
  boolean doree = false;
  int valeur = 100;
}

class Projectile {
  Box boite;
  int type;
}

class LancerEnAttente {
  double delai;
  double facteurVitesse;
  double decalageAzimut;
}

class Flash {
  Vecteur3D point;
  float age = 0;
  float force;
}

class Popup {
  String texte;
  float sx, sy;
  float age = 0;
  Vecteur3D point;
}

ArrayList<Cible> cibles = new ArrayList<Cible>();
ArrayList<Projectile> projectiles = new ArrayList<Projectile>();
ArrayList<LancerEnAttente> attente = new ArrayList<LancerEnAttente>();
ArrayList<Flash> flashs = new ArrayList<Flash>();
ArrayList<Popup> popups = new ArrayList<Popup>();
IdentityHashMap<Object, Object> paireVue = new IdentityHashMap<Object, Object>();
ArrayList<String> pairesProjectiles = new ArrayList<String>();

// ---------- ETAT DU JEU ----------
int niveau = 0;
int score = 0;
int scoreNiveau = 0;
int tirsRestants = 0;
int etat = 0;                // 0 jeu, 1 attente du resultat, 2 reussi, 3 echec, 4 fin du jeu
double chrono = 0;           // temps depuis le dernier tir (s)
String message = "";
int collisionsProjectiles = 0;

// Reglages du tir
float azimut = 0.0f;         // rad, 0 = vers +x
float elevation = 0.42f;     // rad
float puissance = 15.0f;     // m/s
int typeCourant = 0;
float decalageVertical = 0.20f;   // point d'application, repere de la boite (m)
float decalageLateral = 0.18f;

// ---------- AFFICHAGE ----------
boolean voirOctree = true;
boolean voirSpheres = false;
boolean voirContacts = true;
boolean voirAide = true;
boolean pause = false;
boolean ralenti = false;
float camAzimut = -0.80f;
float camElevation = 0.30f;
float camDistance = 15.0f;
final Vecteur3D CIBLE_CAMERA = new Vecteur3D(1.5, 1.4, 0.0);
boolean[] enfonce = new boolean[256];
long precedent;
float tempsAffichage = 0;
int contactsBoiteBoite = 0;
int contactsBoiteSol = 0;
int profondeurMax = 0;

// Mini-carte (vue de dessus) : zoom a la molette, deplacement en glissant.
final float TAILLE_CARTE = 380;
final float ETENDUE_CARTE = 16;      // metres visibles au zoom x1
boolean voirCarte = true;
boolean glisseCarte = false;
float carteZoom = 1;
float carteX = -0.5f, carteZ = 0;        // point du monde au centre de la carte (m)

void settings() {
  size(1280, 760, P3D);
  smooth(4);
}

void setup() {
  surface.setTitle("Phase 4 - Tir de caisses (collisions entre corps rigides)");
  frameRate(60);
  textFont(createFont("SansSerif", 15));
  precedent = System.nanoTime();
  chargerNiveau(0);
}

// ====================================================================
//  NIVEAUX
// ====================================================================

void chargerNiveau(int n) {
  niveau = n;
  monde = new MondeRigide();                       // pas fixe de 1/240 s
  monde.ajouter(new Plane(new Vecteur3D(0, 1, 0), 0));
  monde.setMateriau(0.2, 0.6);
  cibles.clear(); projectiles.clear(); attente.clear(); flashs.clear(); popups.clear();
  pairesProjectiles.clear();
  collisionsProjectiles = 0;
  scoreNiveau = 0;
  tirsRestants = TIRS_NIVEAU[n];
  etat = 0; chrono = 0;
  double h = 0.4;                                  // demi-arete d'une caisse
  if (n == 0) {
    for (int j = 0; j < 4; j++) for (int i = 0; i < 5; i++)
      ajouterCaisse(5.0, h + j * 2 * h, (i - 2) * 2 * h, j == 3 && i == 2);
  } else if (n == 1) {
    for (int j = 0; j < 5; j++) for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++)
      ajouterCaisse(5.0 + (a - 0.5) * 2 * h, h + j * 2 * h, (b - 0.5) * 2 * h, j == 4 && a == 0 && b == 0);
  } else {
    // Rempart statique (masse nulle) : il faut tirer en cloche.
    monde.ajouter(Box.creer(new Vecteur3D(0.5, 0.9, 0.0), new Vecteur3D(0.25, 0.9, 3.0), 0));
    for (int j = 0; j < 5; j++) for (int i = 0; i < 5 - j; i++)
      ajouterCaisse(6.0, h + j * 2 * h, (i - (4 - j) / 2.0) * 2 * h, j == 4);
  }
  if (n == 0) { azimut = 0; elevation = 0.30f; puissance = 15.0f; }
  if (n == 1) { azimut = 0; elevation = 0.30f; puissance = 15.0f; }
  if (n == 2) { azimut = 0; elevation = 0.80f; puissance = 11.0f; }
  message = "Niveau " + (n + 1) + " : " + NOMS_NIVEAUX[n] + ". Regle le tir puis ESPACE.";
  monde.detecterCollisions();
}

void ajouterCaisse(double x, double y, double z, boolean doree) {
  Cible c = new Cible();
  c.boite = Box.creer(new Vecteur3D(x, y, z), new Vecteur3D(0.4, 0.4, 0.4), 1.0);
  c.depart = c.boite.getCorps().getPosition();
  c.doree = doree;
  c.valeur = doree ? 300 : 100;
  monde.ajouter(c.boite);
  cibles.add(c);
}

// ====================================================================
//  TIR
// ====================================================================

Vecteur3D directionTir(double decalageAz) {
  double az = azimut + decalageAz;
  return new Vecteur3D(Math.cos(elevation) * Math.cos(az), Math.sin(elevation), Math.cos(elevation) * Math.sin(az));
}

Vecteur3D pointApplicationLocal() {
  double[] d = DEMI_TYPES[typeCourant];
  return new Vecteur3D(0, Math.max(-d[1], Math.min(d[1], decalageVertical)), Math.max(-d[2], Math.min(d[2], decalageLateral)));
}

void demanderTir(boolean rafale) {
  if (etat != 0 || tirsRestants <= 0 || !attente.isEmpty()) return;
  tirsRestants--;
  chrono = 0;
  double[] facteurs = rafale ? new double[] { 0.80, 1.0, 1.25 } : new double[] { 1.0 };
  double[] delais = rafale ? new double[] { 0.0, 0.22, 0.44 } : new double[] { 0.0 };
  double[] azimuts = rafale ? new double[] { 0.0, 0.0, 0.0 } : new double[] { 0.0 };
  for (int i = 0; i < facteurs.length; i++) {
    LancerEnAttente l = new LancerEnAttente();
    l.delai = delais[i]; l.facteurVitesse = facteurs[i]; l.decalageAzimut = azimuts[i];
    attente.add(l);
  }
  message = rafale ? "Rafale !" : "Tir !";
}

void lancerProjectile(double facteurVitesse, double decalageAz) {
  double[] d = DEMI_TYPES[typeCourant];
  Box b = Box.creer(LANCEUR.copie(), new Vecteur3D(d[0], d[1], d[2]), MASSE_TYPES[typeCourant]);
  // Impulsion J = m v0, appliquee au point decale : translation ET rotation.
  Vecteur3D impulsion = directionTir(decalageAz).fois(MASSE_TYPES[typeCourant] * puissance * facteurVitesse);
  Vecteur3D point = b.getCorps().getTransformation().transformerPoint(pointApplicationLocal());
  b.getCorps().appliquerImpulsion(impulsion, point);
  monde.ajouter(b);
  Projectile p = new Projectile();
  p.boite = b; p.type = typeCourant;
  projectiles.add(p);
  while (projectiles.size() > MAX_PROJECTILES) {
    monde.retirer(projectiles.get(0).boite);
    projectiles.remove(0);
  }
}

// ====================================================================
//  MISE A JOUR
// ====================================================================

void mettreAJour(double dt) {
  // Tirs differes (rafale)
  for (int i = attente.size() - 1; i >= 0; i--) {
    LancerEnAttente l = attente.get(i);
    l.delai -= dt;
    if (l.delai <= 0) { lancerProjectile(l.facteurVitesse, l.decalageAzimut); attente.remove(i); }
  }
  monde.avancer(dt);
  analyserContacts();
  verifierCibles();
  nettoyerProjectiles();
  chrono += dt;
  if (etat == 0 && tirsRestants == 0 && attente.isEmpty() && chrono > 0.5) etat = 1;
  if (etat == 1 && (chrono > 7.0 || tousRenverses())) conclure();
}

boolean tousRenverses() {
  for (Cible c : cibles) if (!c.renversee) return false;
  return true;
}

int nombreRenverses() {
  int n = 0;
  for (Cible c : cibles) if (c.renversee) n++;
  return n;
}

void conclure() {
  if (nombreRenverses() >= Math.ceil(SEUIL_REUSSITE * cibles.size())) {
    int bonus = tirsRestants * 100;
    score += bonus; scoreNiveau += bonus;
    etat = (niveau == TIRS_NIVEAU.length - 1) ? 4 : 2;
    message = "Reussi ! " + nombreRenverses() + "/" + cibles.size() + " caisses"
      + (bonus > 0 ? ", bonus de tirs : +" + bonus : "") + ".";
  } else {
    etat = 3;
    message = "Rate : " + nombreRenverses() + "/" + cibles.size() + " caisses (il en faut "
      + (int) Math.ceil(SEUIL_REUSSITE * cibles.size()) + ").";
  }
}

// Statistiques de collision et evenements (flashs, combos).
void analyserContacts() {
  contactsBoiteBoite = 0; contactsBoiteSol = 0;
  IdentityHashMap<Object, Projectile> parCorps = new IdentityHashMap<Object, Projectile>();
  for (Projectile p : projectiles) parCorps.put(p.boite.getCorps(), p);
  for (Contact c : monde.getContacts()) {
    if (c.getB() == null) { contactsBoiteSol++; continue; }
    contactsBoiteBoite++;
    if (c.getImpulsionNormale() > 2.0 && flashs.size() < 40) {
      Vecteur3D p = c.getPoint();
      boolean deja = false;
      for (Flash f : flashs) if (f.age < 0.25f && f.point.moins(p).norme() < 0.6) { deja = true; break; }
      if (!deja) {
        Flash f = new Flash();
        f.point = p; f.force = (float) Math.min(1.0, c.getImpulsionNormale() / 12.0);
        flashs.add(f);
      }
    }
    // Combo : deux projectiles qui se touchent pour la premiere fois.
    Projectile pa = parCorps.get(c.getA());
    Projectile pb = parCorps.get(c.getB());
    if (pa != null && pb != null && c.getImpulsionNormale() > 1.0) {
      int ia = System.identityHashCode(pa), ib = System.identityHashCode(pb);
      String cle = Math.min(ia, ib) + "-" + Math.max(ia, ib);
      if (!pairesProjectiles.contains(cle)) {
        pairesProjectiles.add(cle);
        collisionsProjectiles++;
        score += 25; scoreNiveau += 25;
        ajouterPopup("Choc entre projectiles +25", c.getPoint());
      }
    }
  }
  for (int i = flashs.size() - 1; i >= 0; i--) if (flashs.get(i).age > 0.5f) flashs.remove(i);
}

void verifierCibles() {
  for (Cible c : cibles) {
    if (c.renversee) continue;
    Vecteur3D pos = c.boite.getCorps().getPosition();
    if (pos.moins(c.depart).norme() > DEPLACEMENT_RENVERSE) {
      c.renversee = true;
      score += c.valeur; scoreNiveau += c.valeur;
      ajouterPopup("+" + c.valeur, pos);
    }
  }
}

void nettoyerProjectiles() {
  for (int i = projectiles.size() - 1; i >= 0; i--) {
    Vecteur3D p = projectiles.get(i).boite.getCorps().getPosition();
    if (p.getY() < -3 || Math.abs(p.getX()) > 60 || Math.abs(p.getZ()) > 60) {
      monde.retirer(projectiles.get(i).boite);
      projectiles.remove(i);
    }
  }
}

void ajouterPopup(String texte, Vecteur3D point) {
  Popup p = new Popup();
  p.texte = texte; p.point = point.copie();
  popups.add(p);
}

// ====================================================================
//  DESSIN
// ====================================================================

void draw() {
  long maintenant = System.nanoTime();
  double dtReel = Math.min(0.1, (maintenant - precedent) * 1e-9);
  precedent = maintenant;
  appliquerTouches((float) dtReel);
  if (!pause) mettreAJour(dtReel * (ralenti ? 0.25 : 1.0));
  tempsAffichage += (float) dtReel;

  background(24, 30, 42);
  placerCamera();
  ambientLight(105, 105, 115);
  directionalLight(205, 200, 190, 0.35f, 0.85f, -0.45f);
  directionalLight(70, 80, 100, -0.6f, 0.3f, 0.7f);

  dessinerSol();
  dessinerLanceur();
  for (Box b : monde.getBoites()) dessinerBoite(b);
  if (voirSpheres) dessinerSpheres();
  if (voirOctree) dessinerOctree();
  if (voirContacts) dessinerContacts();
  dessinerFlashs((float) dtReel);
  calculerPopups((float) dtReel);

  dessinerInterface();
}

void placerCamera() {
  float ex = (float) CIBLE_CAMERA.getX() + camDistance * cos(camElevation) * sin(camAzimut);
  float ey = (float) CIBLE_CAMERA.getY() + camDistance * sin(camElevation);
  float ez = (float) CIBLE_CAMERA.getZ() + camDistance * cos(camElevation) * cos(camAzimut);
  perspective(PI / 3.2f, (float) width / height, 0.2f, 300.0f);
  camera(ex, -ey, ez, (float) CIBLE_CAMERA.getX(), -(float) CIBLE_CAMERA.getY(), (float) CIBLE_CAMERA.getZ(), 0, 1, 0);
}

void dessinerSol() {
  noStroke();
  fill(46, 58, 74);
  beginShape(QUADS);
  normal(0, -1, 0);
  vertex(-40, 0, -40); vertex(40, 0, -40); vertex(40, 0, 40); vertex(-40, 0, 40);
  endShape();
  stroke(70, 88, 110); strokeWeight(1);
  for (int i = -20; i <= 20; i += 2) {
    line(i, 0.003f, -20, i, 0.003f, 20);
    line(-20, 0.003f, i, 20, 0.003f, i);
  }
}

// Applique la transformation d'une boite du moteur (repere Y haut) au repere Processing.
void appliquerTransformation(Box b) {
  Vecteur3D p = b.getCorps().getPosition();
  Matrix3 r = b.getCorps().getOrientation().matrice();
  translate((float) p.getX(), (float) -p.getY(), (float) p.getZ());
  float[] m = new float[9];
  for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
    double signe = ((i == 1) != (j == 1)) ? -1.0 : 1.0;
    m[i * 3 + j] = (float) (signe * r.get(i, j));
  }
  applyMatrix(m[0], m[1], m[2], 0,
              m[3], m[4], m[5], 0,
              m[6], m[7], m[8], 0,
              0, 0, 0, 1);
}

void dessinerBoite(Box b) {
  Vecteur3D d = b.getDemiDimensions();
  Cible cible = null;
  Projectile proj = null;
  for (Cible c : cibles) if (c.boite == b) { cible = c; break; }
  if (cible == null) for (Projectile p : projectiles) if (p.boite == b) { proj = p; break; }
  pushMatrix();
  appliquerTransformation(b);
  strokeWeight(1.2f);
  if (cible != null) {
    if (cible.doree) { fill(238, 196, 64); stroke(120, 84, 10); }
    else if (cible.renversee) { fill(150, 112, 70); stroke(70, 48, 24); }
    else { fill(196, 144, 84); stroke(88, 58, 28); }
  } else if (proj != null) {
    int[] couleurs = { 0xFF5E9BE8, 0xFF6BC98F, 0xFFE06E6E };
    fill(couleurs[proj.type]); stroke(20, 30, 50);
  } else {
    fill(120, 132, 150); stroke(40, 48, 60);   // rempart statique
  }
  box((float) (2 * d.getX()), (float) (2 * d.getY()), (float) (2 * d.getZ()));
  if (proj != null) {
    // Axes locaux : on voit la rotation du projectile.
    strokeWeight(2.5f);
    float l = 0.9f;
    stroke(235, 70, 70); line(0, 0, 0, l, 0, 0);
    stroke(80, 220, 110); line(0, 0, 0, 0, -l, 0);
    stroke(80, 130, 245); line(0, 0, 0, 0, 0, l);
  }
  popMatrix();
}

void dessinerLanceur() {
  // Socle du lanceur, trajectoire previsionnelle et boite fantome.
  double[] d = DEMI_TYPES[typeCourant];
  pushMatrix();
  translate((float) LANCEUR.getX(), (float) -LANCEUR.getY(), (float) LANCEUR.getZ());
  noFill(); stroke(255, 255, 255, 120); strokeWeight(1);
  box((float) (2 * d[0]), (float) (2 * d[1]), (float) (2 * d[2]));
  Vecteur3D pl = pointApplicationLocal();
  stroke(255, 70, 70); strokeWeight(9);
  point((float) pl.getX(), (float) -pl.getY(), (float) pl.getZ());
  popMatrix();
  // Pied du lanceur
  pushMatrix();
  translate((float) LANCEUR.getX(), (float) -(LANCEUR.getY() / 2 - 0.35), (float) LANCEUR.getZ());
  noStroke(); fill(90, 100, 120);
  box(1.2f, (float) (LANCEUR.getY() + 0.3), 1.2f);
  popMatrix();
  // Trajectoire du centre de masse (sans rotation, sans collision)
  Vecteur3D v0 = directionTir(0).fois(puissance);
  stroke(255, 240, 140, 220); strokeWeight(5);
  for (double t = 0.05; t < 5.0; t += 0.06) {
    double x = LANCEUR.getX() + v0.getX() * t;
    double y = LANCEUR.getY() + v0.getY() * t - 0.5 * 9.81 * t * t;
    double z = LANCEUR.getZ() + v0.getZ() * t;
    if (y < 0.05) break;
    point((float) x, (float) -y, (float) z);
  }
}

void dessinerSpheres() {
  sphereDetail(10);
  noFill(); stroke(240, 210, 130, 90); strokeWeight(1);
  for (Box b : monde.getBoites()) {
    Vecteur3D c = b.getCorps().getPosition();
    double r = b.getSphereEnglobante().getRayon();
    pushMatrix();
    translate((float) c.getX(), (float) -c.getY(), (float) c.getZ());
    sphere((float) r);
    popMatrix();
  }
}

// Couleur selon la profondeur de la cellule : racine bleue, feuilles profondes oranges.
void dessinerOctree() {
  noLights();
  noFill();
  profondeurMax = 0;
  for (Octree.Cellule c : monde.getCellulesOctree()) {
    profondeurMax = Math.max(profondeurMax, c.profondeur());
    color col = couleurProfondeur(c.profondeur());
    stroke(red(col), green(col), blue(col), c.objets() > 0 ? 190 : 70);
    strokeWeight(c.objets() > 0 ? 1.6f : 1.0f);
    Vecteur3D p = c.centre();
    pushMatrix();
    translate((float) p.getX(), (float) -p.getY(), (float) p.getZ());
    box((float) (2 * c.demiTaille()));
    popMatrix();
  }
  lights();
}

color couleurProfondeur(int profondeur) {
  float t = min(1.0f, profondeur / 5.0f);
  return lerpColor(color(70, 170, 255), color(255, 150, 60), t);
}

void dessinerContacts() {
  noLights();
  for (Contact c : monde.getContacts()) {
    Vecteur3D p = c.getPoint();
    Vecteur3D n = c.getNormale();
    boolean entreBoites = c.getB() != null;
    if (entreBoites) stroke(255, 90, 100); else stroke(255, 220, 90);
    strokeWeight(7);
    point((float) p.getX(), (float) -p.getY(), (float) p.getZ());
    strokeWeight(2);
    line((float) p.getX(), (float) -p.getY(), (float) p.getZ(),
         (float) (p.getX() + n.getX() * 0.4), (float) -(p.getY() + n.getY() * 0.4), (float) (p.getZ() + n.getZ() * 0.4));
  }
  lights();
}

void dessinerFlashs(float dt) {
  noLights(); noFill();
  for (Flash f : flashs) {
    f.age += dt;
    float t = f.age / 0.5f;
    stroke(255, 240, 160, 255 * (1 - t)); strokeWeight(3);
    pushMatrix();
    translate((float) f.point.getX(), (float) -f.point.getY(), (float) f.point.getZ());
    sphereDetail(12);
    sphere(0.2f + (0.4f + 0.6f * f.force) * t);
    popMatrix();
  }
  lights();
}

// Position ecran des textes flottants, calculee avec la camera 3D active.
void calculerPopups(float dt) {
  for (int i = popups.size() - 1; i >= 0; i--) {
    Popup p = popups.get(i);
    p.age += dt;
    p.sx = screenX((float) p.point.getX(), (float) -(p.point.getY() + 0.6 + p.age * 0.8), (float) p.point.getZ());
    p.sy = screenY((float) p.point.getX(), (float) -(p.point.getY() + 0.6 + p.age * 0.8), (float) p.point.getZ());
    if (p.age > 1.6f) popups.remove(i);
  }
}

// ====================================================================
//  INTERFACE 2D
// ====================================================================

void dessinerInterface() {
  hint(DISABLE_DEPTH_TEST);
  camera();
  perspective();
  noLights();
  textAlign(LEFT, BASELINE);

  // Textes flottants
  textSize(20);
  for (Popup p : popups) {
    float a = 255 * (1 - p.age / 1.6f);
    fill(0, 0, 0, a * 0.6f); text(p.texte, p.sx + 2, p.sy + 2);
    fill(255, 236, 140, a); text(p.texte, p.sx, p.sy);
  }

  // Bandeau haut gauche
  noStroke(); fill(12, 18, 28, 225); rect(0, 0, 440, 132, 0, 0, 12, 0);
  fill(236, 243, 249); textSize(22);
  text("PHASE 4  -  TIR DE CAISSES", 20, 32);
  textSize(15); fill(160, 184, 208);
  text("Niveau " + (niveau + 1) + "/3 : " + NOMS_NIVEAUX[niveau], 20, 56);
  fill(236, 243, 249);
  text("Score : " + score + "     Tirs restants : " + tirsRestants, 20, 80);
  text("Caisses renversees : " + nombreRenverses() + "/" + cibles.size()
    + "   (objectif " + (int) Math.ceil(SEUIL_REUSSITE * cibles.size()) + ")", 20, 102);
  fill(160, 184, 208);
  text("Chocs entre projectiles : " + collisionsProjectiles, 20, 123);

  // Panneau moteur (droite)
  int n = monde.getBoites().size();
  int dynamiques = 0;
  for (Box b : monde.getBoites()) if (b.getCorps().getInverseMasse() > 0) dynamiques++;
  long naif = (long) n * (n - 1) / 2;
  int paires = monde.getNombrePairesPotentielles();
  float x0 = width - 330;
  fill(12, 18, 28, 225); rect(x0, 0, 330, 190, 0, 0, 0, 12);
  fill(236, 243, 249); textSize(18); text("MOTEUR PHYSIQUE", x0 + 18, 28);
  textSize(14); fill(190, 208, 226);
  text("Corps : " + n + "  (" + dynamiques + " dynamiques)", x0 + 18, 52);
  text("Phase elargie (octree, spheres)", x0 + 18, 74);
  fill(255, 214, 140);
  text("   paires candidates : " + paires + "   (sur " + naif + " possibles)", x0 + 18, 94);
  fill(190, 208, 226);
  text("Cellules : " + monde.getCellulesOctree().size() + "   profondeur max : " + profondeurMax, x0 + 18, 114);
  text("Phase restreinte : " + contactsBoiteBoite + " contacts boite-boite", x0 + 18, 138);
  text("                   " + contactsBoiteSol + " contacts boite-sol", x0 + 18, 158);
  text("Physique 240 Hz   |   " + nf(frameRate, 0, 0) + " i/s" + (ralenti ? "   RALENTI" : "") + (pause ? "   PAUSE" : ""), x0 + 18, 180);

  if (voirCarte) dessinerMiniCarte();

  // Message central
  if (message.length() > 0) {
    textSize(20); textAlign(CENTER, BASELINE);
    float w = textWidth(message) + 40;
    fill(12, 18, 28, 215); rect(width / 2 - w / 2, height - 118, w, 38, 10);
    fill(255, 236, 160); text(message, width / 2, height - 92);
    textAlign(LEFT, BASELINE);
  }
  if (etat == 2 || etat == 3 || etat == 4) {
    textAlign(CENTER, BASELINE); textSize(16); fill(255, 255, 255);
    String suite = etat == 2 ? "ENTREE : niveau suivant     R : recommencer"
      : etat == 3 ? "R : recommencer le niveau" : "Fin du jeu. Score total : " + score + "     ENTREE : rejouer";
    text(suite, width / 2, height - 130);
    textAlign(LEFT, BASELINE);
  }

  // Reglages du tir (bas)
  fill(12, 18, 28, 225); rect(0, height - 66, width - (int) TAILLE_CARTE - 40, 66, 0, 12, 0, 0);
  fill(236, 243, 249); textSize(15);
  text("Direction " + nf(degrees(azimut), 0, 1) + " deg     Elevation " + nf(degrees(elevation), 0, 1)
    + " deg     Puissance " + nf(puissance, 0, 1) + " m/s     Projectile : " + NOMS_TYPES[typeCourant]
    + " (" + nf((float) MASSE_TYPES[typeCourant], 0, 0) + " kg)", 18, height - 42);
  fill(255, 120, 120);
  text("Point d'application : decalage vertical " + nf(decalageVertical, 0, 2) + " m, lateral " + nf(decalageLateral, 0, 2)
    + " m  (decale du centre de masse = la boite tourne)", 18, height - 20);

  if (voirAide) {
    fill(12, 18, 28, 225); rect(0, 150, 330, 272, 0, 12, 12, 0);
    fill(236, 243, 249); textSize(15); text("COMMANDES  (H : masquer)", 16, 176);
    fill(190, 208, 226); textSize(14);
    String[] aide = {
      "Fleches : direction / elevation", "W / S : puissance", "A / D : point d'application lateral",
      "Q / E : point d'application vertical", "1 / 2 / 3 : cube, planche, barre",
      "ESPACE : tir     F : rafale (3 boites)", "O : octree   B : spheres   C : contacts",
      "P : pause   M : ralenti   R : recommencer", "Souris : orbite   molette : zoom",
      "Carte : molette = zoom, glisser = bouger", "V : recentrer la carte   N : la masquer"
    };
    for (int i = 0; i < aide.length; i++) text(aide[i], 16, 200 + i * 20);
  }
  hint(ENABLE_DEPTH_TEST);
}

// Vue de dessus de l'octree (axe x vers la droite, axe z vers le bas).
float carteGauche() { return width - TAILLE_CARTE - 16; }
float carteHaut() { return height - TAILLE_CARTE - 16; }

boolean sourisSurCarte() {
  return voirCarte && mouseX >= carteGauche() && mouseX <= carteGauche() + TAILLE_CARTE
    && mouseY >= carteHaut() && mouseY <= carteHaut() + TAILLE_CARTE;
}

float echelleCarte() { return TAILLE_CARTE / ETENDUE_CARTE * carteZoom; }

void recentrerCarte() { carteZoom = 1; carteX = -0.5f; carteZ = 0; }

// Zoom en gardant fixe le point du monde situe sous la souris.
void zoomerCarte(float crans) {
  float ex = mouseX - (carteGauche() + TAILLE_CARTE / 2);
  float ey = mouseY - (carteHaut() + TAILLE_CARTE / 2);
  float mx = carteX + ex / echelleCarte(), mz = carteZ + ey / echelleCarte();
  carteZoom = constrain(carteZoom * pow(1.2f, -crans), 0.5f, 12.0f);
  carteX = mx - ex / echelleCarte();
  carteZ = mz - ey / echelleCarte();
}

void dessinerMiniCarte() {
  float t = TAILLE_CARTE;
  float x0 = carteGauche(), y0 = carteHaut();
  noStroke(); fill(12, 18, 28, 235);
  rect(x0 - 8, y0 - 30, t + 16, t + 38, 10);
  fill(236, 243, 249); textSize(15);
  text("Octree vu de dessus   (zoom x" + nf(carteZoom, 0, 1) + ")", x0, y0 - 10);

  float e = echelleCarte();
  float cx = x0 + t / 2 - carteX * e, cy = y0 + t / 2 - carteZ * e;   // origine du monde
  clip(x0, y0, t, t);

  // Cellules : les vides d'abord, discretes, puis les occupees par-dessus.
  for (int passe = 0; passe < 2; passe++) {
    for (Octree.Cellule c : monde.getCellulesOctree()) {
      boolean occupee = c.objets() > 0;
      if (occupee != (passe == 1)) continue;
      Vecteur3D p = c.centre();
      color col = couleurProfondeur(c.profondeur());
      noFill();
      stroke(red(col), green(col), blue(col), occupee ? 230 : 70);
      strokeWeight(occupee ? 1.8f : 1.0f);
      float demi = (float) c.demiTaille() * e;
      rect(cx + (float) p.getX() * e - demi, cy + (float) p.getZ() * e - demi, 2 * demi, 2 * demi);
    }
  }

  // Boites : contour oriente (les 12 aretes projetees sur le sol).
  for (Box b : monde.getBoites()) {
    if (b.getCorps().getInverseMasse() == 0) stroke(160, 170, 185, 200);
    else stroke(255, 230, 140, 200);
    strokeWeight(1.2f);
    java.util.List<Vecteur3D> s = b.sommets();
    for (int i = 0; i < 8; i++) for (int bit = 1; bit < 8; bit *= 2) {
      if ((i & bit) != 0) continue;
      Vecteur3D a = s.get(i), z = s.get(i | bit);
      line(cx + (float) a.getX() * e, cy + (float) a.getZ() * e, cx + (float) z.getX() * e, cy + (float) z.getZ() * e);
    }
  }

  // Lanceur
  noStroke(); fill(120, 220, 255);
  ellipse(cx + (float) LANCEUR.getX() * e, cy + (float) LANCEUR.getZ() * e, 8, 8);
  noClip();

  // Legende : couleur = profondeur de la cellule.
  textSize(12);
  for (int p = 0; p <= 5; p++) {
    fill(couleurProfondeur(p)); noStroke();
    rect(x0 + 8 + p * 26, y0 + t - 18, 10, 10);
    fill(190, 208, 226); text(p, x0 + 21 + p * 26, y0 + t - 9);
  }
}

// ====================================================================
//  ENTREES
// ====================================================================

void appliquerTouches(float dt) {
  if (enfonce[LEFT]) azimut = constrain(azimut - 0.5f * dt, -0.7f, 0.7f);
  if (enfonce[RIGHT]) azimut = constrain(azimut + 0.5f * dt, -0.7f, 0.7f);
  if (enfonce[UP]) elevation = constrain(elevation + 0.5f * dt, 0.05f, 1.35f);
  if (enfonce[DOWN]) elevation = constrain(elevation - 0.5f * dt, 0.05f, 1.35f);
  if (enfonce['W']) puissance = constrain(puissance + 6.0f * dt, 6.0f, 26.0f);
  if (enfonce['S']) puissance = constrain(puissance - 6.0f * dt, 6.0f, 26.0f);
  double[] d = DEMI_TYPES[typeCourant];
  if (enfonce['A']) decalageLateral = constrain(decalageLateral - 0.4f * dt, (float) -d[2], (float) d[2]);
  if (enfonce['D']) decalageLateral = constrain(decalageLateral + 0.4f * dt, (float) -d[2], (float) d[2]);
  if (enfonce['Q']) decalageVertical = constrain(decalageVertical + 0.4f * dt, (float) -d[1], (float) d[1]);
  if (enfonce['E']) decalageVertical = constrain(decalageVertical - 0.4f * dt, (float) -d[1], (float) d[1]);
}

void keyPressed() {
  if (keyCode < 256) enfonce[keyCode] = true;
  if (key == ' ') demanderTir(false);
  if (key == 'f' || key == 'F') demanderTir(true);
  if (key == '1' || key == '2' || key == '3') {
    typeCourant = key - '1';
    double[] d = DEMI_TYPES[typeCourant];
    decalageVertical = constrain(decalageVertical, (float) -d[1], (float) d[1]);
    decalageLateral = constrain(decalageLateral, (float) -d[2], (float) d[2]);
  }
  if (key == 'o' || key == 'O') voirOctree = !voirOctree;
  if (key == 'b' || key == 'B') voirSpheres = !voirSpheres;
  if (key == 'c' || key == 'C') voirContacts = !voirContacts;
  if (key == 'h' || key == 'H') voirAide = !voirAide;
  if (key == 'n' || key == 'N') voirCarte = !voirCarte;
  if (key == 'v' || key == 'V') recentrerCarte();
  if (key == 'p' || key == 'P') pause = !pause;
  if (key == 'm' || key == 'M') ralenti = !ralenti;
  if (key == 'r' || key == 'R') { if (etat == 4) score = 0; chargerNiveau(etat == 4 ? 0 : niveau); }
  if (key == ENTER || key == RETURN) {
    if (etat == 2) chargerNiveau(niveau + 1);
    else if (etat == 4) { score = 0; chargerNiveau(0); }
  }
}

void keyReleased() {
  if (keyCode < 256) enfonce[keyCode] = false;
}

void mousePressed() {
  glisseCarte = sourisSurCarte();
}

void mouseDragged() {
  if (glisseCarte) {
    carteX -= (mouseX - pmouseX) / echelleCarte();
    carteZ -= (mouseY - pmouseY) / echelleCarte();
    return;
  }
  camAzimut -= (mouseX - pmouseX) * 0.008f;
  camElevation = constrain(camElevation + (mouseY - pmouseY) * 0.006f, 0.02f, 1.4f);
}

void mouseWheel(processing.event.MouseEvent e) {
  if (sourisSurCarte()) zoomerCarte(e.getCount());
  else camDistance = constrain(camDistance + e.getCount() * 0.8f, 6.0f, 45.0f);
}
