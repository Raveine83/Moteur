package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.ArrayList;
import java.util.List;

/** Phase restreinte : sommets/plan et SAT à 15 axes pour deux boîtes orientées. */
public final class DetecteurCollisions {
    private static final double EPS=1e-9;
    public void boitePlan(Box boite, Plane plan, CollisionData data) {
        if (boite.getCorps().getInverseMasse()==0) return;
        if (plan.distance(boite.getCorps().getPosition())>boite.rayonProjete(plan.getNormale())+EPS) return;
        for (Vecteur3D sommet : boite.sommets()) {
            double distance=plan.distance(sommet);
            if (distance<=EPS) {
                Vecteur3D point=sommet.moins(plan.getNormale().fois(distance));
                ajouter(data,boite,null,point,plan.getNormale(),Math.max(0,-distance));
            }
        }
    }
    private void ajouter(CollisionData d, Box a, Box b, Vecteur3D p, Vecteur3D n, double profondeur) {
        d.ajouter(new Contact(a.getCorps(),b==null?null:b.getCorps(),p,n,profondeur,d.getRestitution(),d.getFriction()));
    }
    public void boiteBoite(Box a, Box b, CollisionData data) {
        if (a.getCorps()==b.getCorps()) return;
        if (a.getCorps().getInverseMasse()==0 && b.getCorps().getInverseMasse()==0) return;
        Vecteur3D delta=a.getCorps().getPosition().moins(b.getCorps().getPosition());
        List<Vecteur3D> axes=new ArrayList<>(15);
        for (int i=0;i<3;i++) axes.add(a.axe(i));
        for (int i=0;i<3;i++) axes.add(b.axe(i));
        for (int i=0;i<3;i++) for (int j=0;j<3;j++) axes.add(a.axe(i).produitVectoriel(b.axe(j)));
        double minimum=Double.POSITIVE_INFINITY; int meilleur=-1; Vecteur3D normale=null;
        for (int i=0;i<axes.size();i++) {
            Vecteur3D axe=axes.get(i);
            if (axe.normeCarre()<1e-14) continue; // Arêtes parallèles : axe dégénéré.
            axe.normaliser();
            double profondeur=a.rayonProjete(axe)+b.rayonProjete(axe)-Math.abs(delta.produitScalaire(axe));
            if (profondeur < -EPS) return;
            // Une égalité privilégie les faces, plus stables pour les contacts au repos.
            if (profondeur<minimum-1e-8) {
                minimum=Math.max(0,profondeur); meilleur=i;
                normale=delta.produitScalaire(axe)<0 ? axe.fois(-1) : axe.copie();
            }
        }
        if (meilleur<6) {
            Box reference=meilleur<3 ? a : b;
            Box incidente=meilleur<3 ? b : a;
            int face=meilleur<3 ? meilleur : meilleur-3;
            Vecteur3D exterieure=meilleur<3 ? normale.fois(-1) : normale;
            contactsFaces(a,b,reference,incidente,face,exterieure,normale,data);
        } else {
            int i=(meilleur-6)/3, j=(meilleur-6)%3;
            Vecteur3D[] areteA=arete(a,i,normale.fois(-1));
            Vecteur3D[] areteB=arete(b,j,normale);
            ajouter(data,a,b,milieuProche(areteA[0],areteA[1],areteB[0],areteB[1]),normale,minimum);
        }
    }
    private void contactsFaces(Box a, Box b, Box ref, Box inc, int axeRef,
                               Vecteur3D exterieure, Vecteur3D normale, CollisionData data) {
        Vecteur3D centre=ref.getCorps().getPosition();
        Vecteur3D faceCentre=centre.copie().additionner(exterieure.fois(ref.demiDimension(axeRef)));
        int axeInc=0;
        for (int i=1;i<3;i++) if (Math.abs(inc.axe(i).produitScalaire(exterieure))>
                Math.abs(inc.axe(axeInc).produitScalaire(exterieure))) axeInc=i;
        double signe=inc.axe(axeInc).produitScalaire(exterieure)>0 ? -1 : 1;
        Vecteur3D c=inc.getCorps().getPosition().additionner(inc.axe(axeInc).fois(signe*inc.demiDimension(axeInc)));
        int u=(axeInc+1)%3, v=(axeInc+2)%3;
        Vecteur3D du=inc.axe(u).fois(inc.demiDimension(u)), dv=inc.axe(v).fois(inc.demiDimension(v));
        List<Vecteur3D> polygone=new ArrayList<>(List.of(c.copie().additionner(du).additionner(dv),
                c.moins(du).additionner(dv), c.moins(du).soustraire(dv), c.copie().additionner(du).soustraire(dv)));
        // Sutherland-Hodgman : découper la face incidente contre les quatre côtés de la référence.
        for (int i=0;i<3;i++) if (i!=axeRef) {
            Vecteur3D axe=ref.axe(i);
            polygone=decouper(polygone,axe,axe.produitScalaire(centre)+ref.demiDimension(i));
            axe=axe.fois(-1);
            polygone=decouper(polygone,axe,axe.produitScalaire(centre)+ref.demiDimension(i));
        }
        List<Vecteur3D> retenus=new ArrayList<>();
        for (Vecteur3D p : polygone) {
            double distance=exterieure.produitScalaire(p.moins(faceCentre));
            if (distance>EPS) continue;
            Vecteur3D point=p.moins(exterieure.fois(distance/2));
            if (retenus.stream().anyMatch(ancien -> ancien.moins(point).normeCarre()<1e-14)) continue;
            retenus.add(point);
            ajouter(data,a,b,point,normale,Math.max(0,-distance));
        }
    }
    private List<Vecteur3D> decouper(List<Vecteur3D> points, Vecteur3D n, double limite) {
        List<Vecteur3D> sortie=new ArrayList<>();
        if (points.isEmpty()) return sortie;
        Vecteur3D precedent=points.get(points.size()-1); double dp=n.produitScalaire(precedent)-limite;
        for (Vecteur3D courant : points) {
            double dc=n.produitScalaire(courant)-limite;
            if ((dc<=0)!=(dp<=0)) {
                double t=dp/(dp-dc);
                sortie.add(precedent.copie().additionner(courant.moins(precedent).fois(t)));
            }
            if (dc<=0) sortie.add(courant);
            precedent=courant; dp=dc;
        }
        return sortie;
    }
    private Vecteur3D[] arete(Box boite, int direction, Vecteur3D vers) {
        Vecteur3D centre=boite.getCorps().getPosition();
        for (int i=0;i<3;i++) if (i!=direction) {
            double signe=boite.axe(i).produitScalaire(vers)>=0 ? 1 : -1;
            centre.additionner(boite.axe(i).fois(signe*boite.demiDimension(i)));
        }
        Vecteur3D rayon=boite.axe(direction).fois(boite.demiDimension(direction));
        return new Vecteur3D[]{centre.moins(rayon),centre.copie().additionner(rayon)};
    }
    /** Points les plus proches de deux segments, avec bornage aux extrémités. */
    private Vecteur3D milieuProche(Vecteur3D p, Vecteur3D q, Vecteur3D r, Vecteur3D s) {
        Vecteur3D d1=q.moins(p), d2=s.moins(r), delta=p.moins(r);
        double a=d1.normeCarre(), e=d2.normeCarre(), b=d1.produitScalaire(d2);
        double c=d1.produitScalaire(delta), f=d2.produitScalaire(delta), denom=a*e-b*b;
        double u=denom>1e-14 ? borner((b*f-c*e)/denom) : 0;
        double v=(b*u+f)/e;
        if (v<0) { v=0; u=borner(-c/a); }
        else if (v>1) { v=1; u=borner((b-c)/a); }
        return p.copie().additionner(d1.fois(u)).additionner(r).additionner(d2.fois(v)).fois(0.5);
    }
    private double borner(double v) { return Math.max(0,Math.min(1,v)); }
}
