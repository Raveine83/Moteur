package com.team.game.rigide;

import com.team.game.Vecteur3D;
import processing.core.PApplet;

/** Banc de démonstration du moteur, sans règles de jeu. */
public final class DemoRigide extends PApplet {
    private MondeRigide monde;
    private VisualisationPhysique vue;
    private long precedent;
    private boolean pause, octree=true, spheres;
    private int scene=1;
    @Override public void settings() { size(1200,800); }
    @Override public void setup() {
        surface.setTitle("Phase 4 - Diagnostic du moteur physique");
        frameRate(60); vue=new VisualisationPhysique(this,48); reinitialiser();
    }
    private void reinitialiser() { monde=creerScene(scene); precedent=System.nanoTime(); }
    /** Scènes déterministes réutilisables dans un sketch ou un test sans fenêtre. */
    public static MondeRigide creerScene(int numero) {
        MondeRigide monde=new MondeRigide(); monde.ajouter(new Plane(new Vecteur3D(0,1,0),0));
        if (numero==2) {
            monde.setMateriau(0,0.6);
            for (int i=0;i<3;i++) monde.ajouter(Box.creer(new Vecteur3D(0,0.5+i,0),new Vecteur3D(0.5,0.5,0.5),1));
        } else {
            monde.setMateriau(0.45,0.45);
            for (int i=0;i<3;i++) {
                double z=(i-1)*2.2;
                // Des hauteurs espacées placent des sphères dans plusieurs enfants de l'octree.
                Box gauche=Box.creer(new Vecteur3D(-3,2.5+i*1.8,z),new Vecteur3D(0.55,0.45,0.4),2);
                Box droite=Box.creer(new Vecteur3D(3,2.5+i*1.8,z),new Vecteur3D(0.55,0.45,0.4),2);
                gauche.getCorps().appliquerImpulsion(new Vecteur3D(8,2,0),gauche.getCorps().getPosition().additionner(new Vecteur3D(0,0.12,0.08)));
                droite.getCorps().appliquerImpulsion(new Vecteur3D(-8,2,0),droite.getCorps().getPosition().additionner(new Vecteur3D(0,-0.1,0.04)));
                monde.ajouter(gauche); monde.ajouter(droite);
            }
        }
        monde.detecterCollisions(); return monde;
    }
    @Override public void draw() {
        long maintenant=System.nanoTime(); double dt=(maintenant-precedent)*1e-9; precedent=maintenant;
        if (!pause) monde.avancer(dt);
        vue.dessiner(monde,octree,spheres);
        noStroke(); fill(16,23,35,235); rect(0,0,width,126); rect(0,height-65,width,65);
        fill(236,243,249); textSize(23); text("PHASE 4  /  MOTEUR PHYSIQUE",26,36);
        textSize(14); fill(157,181,204);
        text(scene==1 ? "01  Chocs entre boîtes et impacts au sol" : "02  Contacts au repos et empilement",26,62);
        text(String.format(java.util.Locale.ROOT,"%d corps   |   %d paires candidates   |   %d contacts   |   %d cellules",
                monde.getBoites().size(),monde.getNombrePairesPotentielles(),monde.getContacts().size(),monde.getCellulesOctree().size()),26,87);
        text(String.format(java.util.Locale.ROOT,"Frame : %.2f ms   /   Physique : 240 Hz%s",dt*1000,pause?"   /   PAUSE":""),26,110);
        fill(224,234,242); text("1 / 2 : scène     P : pause     R : recommencer     O : octree     B : sphères englobantes",26,height-39);
        fill(157,181,204); text("Croix jaunes : centres de masse     Rouge : points et normales de contact     Cyan : partition de l'espace",26,height-16);
    }
    @Override public void keyPressed() {
        switch (Character.toLowerCase(key)) {
            case '1','2' -> { scene=key-'0'; reinitialiser(); }
            case 'r' -> reinitialiser();
            case 'p' -> pause=!pause;
            case 'o' -> octree=!octree;
            case 'b' -> spheres=!spheres;
            default -> { }
        }
    }
    public static void main(String[] args) { PApplet.main(DemoRigide.class.getName()); }
}
