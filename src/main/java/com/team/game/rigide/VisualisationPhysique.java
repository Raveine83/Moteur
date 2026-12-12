package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import processing.core.PApplet;

/** Rendu de diagnostic en projection orthographique 3D, compatible Processing JAVA2D. */
public final class VisualisationPhysique {
    private record Face(List<Vecteur3D> points, int couleur, double profondeur) { }
    private final PApplet app;
    private final double echelle;
    public VisualisationPhysique(PApplet app, double pixelsParMetre) {
        this.app=app; echelle=Maths.positif(pixelsParMetre);
    }
    private float x(Vecteur3D p) { return (float)(app.width*0.5+echelle*(p.getX()-p.getZ())/Math.sqrt(2)); }
    private float y(Vecteur3D p) { return (float)(app.height*0.67+echelle*((p.getX()+p.getZ())/Math.sqrt(6)-p.getY()*Math.sqrt(2.0/3))); }
    private double profondeur(Vecteur3D p) { return p.getX()+p.getY()+p.getZ(); }
    private void ligne(Vecteur3D a, Vecteur3D b) { app.line(x(a),y(a),x(b),y(b)); }
    private void croix(Vecteur3D p, float taille) {
        app.line(x(p)-taille,y(p),x(p)+taille,y(p)); app.line(x(p),y(p)-taille,x(p),y(p)+taille);
    }
    public void dessiner(MondeRigide monde, boolean afficherOctree, boolean afficherSpheres) {
        app.pushStyle(); app.background(16,23,35);
        app.strokeWeight(1); app.stroke(43,60,77);
        // Grille du plan y=0, repère de la démonstration.
        for (int i=-7;i<=7;i++) {
            ligne(new Vecteur3D(i,0,-7),new Vecteur3D(i,0,7));
            ligne(new Vecteur3D(-7,0,i),new Vecteur3D(7,0,i));
        }
        if (afficherOctree) {
            app.noFill();
            for (Octree.Cellule cellule : monde.getCellulesOctree()) {
                app.stroke(cellule.objets()>0 ? app.color(68,153,173,160) : app.color(64,100,124,75));
                filaire(cellule.centre(),cellule.demiTaille());
            }
        }
        List<Face> faces=new ArrayList<>();
        int index=0;
        for (Box boite : monde.getBoites()) {
            int couleur=boite.getCorps().getInverseMasse()==0 ? app.color(114,130,151)
                    : new int[]{app.color(69,190,182),app.color(245,170,85),app.color(112,142,232),app.color(202,130,204)}[index++%4];
            for (int axe=0;axe<3;axe++) for (int signe : new int[]{-1,1}) {
                Vecteur3D normale=boite.axe(axe).fois(signe);
                if (profondeur(normale)<=0) continue;
                Vecteur3D c=boite.getCorps().getPosition().additionner(normale.fois(boite.demiDimension(axe)));
                int u=(axe+1)%3,v=(axe+2)%3;
                Vecteur3D du=boite.axe(u).fois(boite.demiDimension(u)),dv=boite.axe(v).fois(boite.demiDimension(v));
                List<Vecteur3D> points=List.of(c.copie().additionner(du).additionner(dv),c.moins(du).additionner(dv),
                        c.moins(du).soustraire(dv),c.copie().additionner(du).soustraire(dv));
                int teinte=app.lerpColor(app.color(25,32,44),couleur,(float)(0.55+0.25*Math.abs(normale.getY())));
                faces.add(new Face(points,teinte,profondeur(c)));
            }
        }
        faces.sort(Comparator.comparingDouble(Face::profondeur));
        for (Face face : faces) {
            app.fill(face.couleur); app.stroke(192,216,229,200); app.beginShape();
            for (Vecteur3D p : face.points) app.vertex(x(p),y(p));
            app.endShape(PApplet.CLOSE);
        }
        for (Box boite : monde.getBoites()) {
            Vecteur3D centre=boite.getCorps().getPosition();
            app.stroke(255,240,190); app.strokeWeight(2); croix(centre,4);
            app.strokeWeight(1);
            if (afficherSpheres) {
                app.stroke(238,209,132,110); app.noFill();
                float diametre=(float)(2*echelle*boite.getSphereEnglobante().getRayon());
                app.ellipse(x(centre),y(centre),diametre,diametre);
            }
        }
        app.strokeWeight(2); app.stroke(255,106,110);
        for (Contact contact : monde.getContacts()) {
            Vecteur3D p=contact.getPoint(); croix(p,3);
            ligne(p,p.copie().additionner(contact.getNormale().fois(0.35)));
        }
        app.strokeWeight(2);
        Vecteur3D origine=new Vecteur3D(-5,0,-5);
        app.stroke(240,105,105); ligne(origine,origine.copie().additionner(new Vecteur3D(1,0,0)));
        app.stroke(105,220,150); ligne(origine,origine.copie().additionner(new Vecteur3D(0,1,0)));
        app.stroke(100,155,255); ligne(origine,origine.copie().additionner(new Vecteur3D(0,0,1)));
        app.popStyle();
    }
    private void filaire(Vecteur3D centre, double demiTaille) {
        Vecteur3D[] points=new Vecteur3D[8];
        for (int i=0;i<8;i++) points[i]=centre.copie().additionner(new Vecteur3D(
                (i&1)==0?-demiTaille:demiTaille,(i&2)==0?-demiTaille:demiTaille,(i&4)==0?-demiTaille:demiTaille));
        for (int i=0;i<8;i++) for (int bit=1;bit<=4;bit*=2) if ((i&bit)==0) ligne(points[i],points[i|bit]);
    }
}
