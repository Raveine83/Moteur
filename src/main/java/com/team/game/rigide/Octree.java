package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.ArrayList;
import java.util.List;

/**
 * Octree reconstruit à chaque détection. Une sphère n'appartient qu'à un nœud :
 * si elle coupe une frontière, elle reste dans le parent. Une requête parcourt
 * tous les nœuds intersectés, ce qui préserve les contacts aux frontières.
 */
public final class Octree {
    public record Paire(Box a, Box b) { }
    public record Cellule(Vecteur3D centre, double demiTaille, int profondeur, int objets) {
        public Cellule { centre=centre.copie(); }
        @Override public Vecteur3D centre() { return centre.copie(); }
    }
    private record Entree(int index, Box boite, Sphere sphere) { }
    private static final class Noeud {
        final Vecteur3D centre;
        final double demiTaille;
        final int profondeur;
        final List<Entree> entrees=new ArrayList<>();
        Noeud[] enfants;
        Noeud(Vecteur3D c, double h, int p) { centre=c; demiTaille=h; profondeur=p; }
    }
    private final int capacite, profondeurMax;
    private Noeud racine;
    private List<Entree> entrees=List.of();
    public Octree() { this(4,8); }
    public Octree(int capacite, int profondeurMax) {
        if (capacite<1 || profondeurMax<0 || profondeurMax>20) throw new IllegalArgumentException("Paramètres octree invalides");
        this.capacite=capacite; this.profondeurMax=profondeurMax;
    }
    public void reconstruire(List<Box> boites) {
        List<Entree> nouvelles=new ArrayList<>();
        Vecteur3D min=new Vecteur3D(Double.MAX_VALUE,Double.MAX_VALUE,Double.MAX_VALUE);
        Vecteur3D max=new Vecteur3D(-Double.MAX_VALUE,-Double.MAX_VALUE,-Double.MAX_VALUE);
        for (Box boite : boites) {
            Sphere s=boite.getSphereEnglobante(); Vecteur3D c=s.getCentre(); double r=s.getRayon();
            nouvelles.add(new Entree(nouvelles.size(),boite,s));
            min=new Vecteur3D(Math.min(min.getX(),c.getX()-r),Math.min(min.getY(),c.getY()-r),Math.min(min.getZ(),c.getZ()-r));
            max=new Vecteur3D(Math.max(max.getX(),c.getX()+r),Math.max(max.getY(),c.getY()+r),Math.max(max.getZ(),c.getZ()+r));
        }
        entrees=List.copyOf(nouvelles);
        if (entrees.isEmpty()) { racine=null; return; }
        Vecteur3D centre=min.fois(0.5).additionner(max.fois(0.5));
        Vecteur3D taille=max.moins(min);
        double h=Math.max(taille.getX(),Math.max(taille.getY(),taille.getZ()))/2+1e-7;
        racine=new Noeud(centre,h,0);
        for (Entree e : entrees) inserer(racine,e);
    }
    private int enfantContenant(Noeud n, Sphere s) {
        int indice=0; Vecteur3D d=s.getCentre().moins(n.centre); double r=s.getRayon();
        for (int i=0;i<3;i++) {
            double v=Maths.composante(d,i);
            if (v-r>=0) indice|=1<<i;
            else if (v+r>0) return -1;
        }
        return indice;
    }
    private void subdiviser(Noeud n) {
        n.enfants=new Noeud[8]; double h=n.demiTaille/2;
        for (int i=0;i<8;i++) n.enfants[i]=new Noeud(n.centre.copie().additionner(
                new Vecteur3D((i&1)==0?-h:h,(i&2)==0?-h:h,(i&4)==0?-h:h)),h,n.profondeur+1);
        List<Entree> anciennes=new ArrayList<>(n.entrees); n.entrees.clear();
        for (Entree e : anciennes) inserer(n,e);
    }
    private void inserer(Noeud n, Entree e) {
        if (n.enfants!=null) {
            int i=enfantContenant(n,e.sphere);
            if (i>=0) { inserer(n.enfants[i],e); return; }
        }
        n.entrees.add(e);
        if (n.enfants==null && n.entrees.size()>capacite && n.profondeur<profondeurMax) subdiviser(n);
    }
    private boolean intersecte(Noeud n, Sphere s) {
        Vecteur3D d=s.getCentre().moins(n.centre); double distance2=0;
        for (int i=0;i<3;i++) {
            double ecart=Math.max(0,Math.abs(Maths.composante(d,i))-n.demiTaille);
            distance2+=ecart*ecart;
        }
        return distance2<=s.getRayon()*s.getRayon()+1e-12;
    }
    private void chercher(Noeud n, Entree e, List<Paire> resultat) {
        if (!intersecte(n,e.sphere)) return;
        for (Entree autre : n.entrees) {
            if (autre.index<=e.index || autre.boite.getCorps()==e.boite.getCorps()) continue;
            if (autre.boite.getCorps().getInverseMasse()==0 && e.boite.getCorps().getInverseMasse()==0) continue;
            if (e.sphere.chevauche(autre.sphere)) resultat.add(new Paire(e.boite,autre.boite));
        }
        if (n.enfants!=null) for (Noeud enfant : n.enfants) chercher(enfant,e,resultat);
    }
    public List<Paire> pairesPotentielles() {
        List<Paire> resultat=new ArrayList<>();
        if (racine!=null) for (Entree e : entrees) chercher(racine,e,resultat);
        return List.copyOf(resultat);
    }
    public List<Cellule> getCellules() {
        List<Cellule> resultat=new ArrayList<>();
        if (racine!=null) cellules(racine,resultat);
        return List.copyOf(resultat);
    }
    private void cellules(Noeud n, List<Cellule> resultat) {
        resultat.add(new Cellule(n.centre,n.demiTaille,n.profondeur,n.entrees.size()));
        if (n.enfants!=null) for (Noeud enfant : n.enfants) cellules(enfant,resultat);
    }
}
