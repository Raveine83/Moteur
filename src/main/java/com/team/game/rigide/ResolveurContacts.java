package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.List;

/** Impulsions séquentielles avec rotation, restitution et friction de Coulomb. */
public final class ResolveurContacts {
    private final int iterations;
    private final double tolerancePenetration, seuilRebond;
    public ResolveurContacts() { this(40,1e-4,0.5); }
    public ResolveurContacts(int iterations, double tolerancePenetration, double seuilRebond) {
        if (iterations<1) throw new IllegalArgumentException("Au moins une itération");
        this.iterations=iterations; this.tolerancePenetration=Maths.positifOuNul(tolerancePenetration);
        this.seuilRebond=Maths.positifOuNul(seuilRebond);
    }
    public void resoudre(List<Contact> contacts) {
        // Fixer les cibles avant toute impulsion pour ne pas appliquer plusieurs rebonds.
        for (Contact c : contacts) {
            double vn=c.vitesseRelative().produitScalaire(c.getNormale());
            c.vitesseCible=vn < -seuilRebond ? -vn*c.getRestitution() : 0;
            c.impulsionNormale=0; c.impulsionTangente=new Vecteur3D();
        }
        for (int i=0;i<iterations;i++) for (Contact c : contacts) resoudreVitesse(c);
        // Correction géométrique indépendante des vitesses : aucune énergie de rebond ajoutée.
        // La profondeur tient compte des déplacements déjà appliqués aux autres contacts.
        for (int i=0;i<iterations;i++) for (Contact c : contacts) {
            double somme=c.getA().getInverseMasse()+(c.getB()==null?0:c.getB().getInverseMasse());
            double profondeur=c.penetrationRestante()-tolerancePenetration;
            if (somme==0 || profondeur<=0) continue;
            Vecteur3D correction=c.getNormale().fois(0.8*profondeur/somme);
            c.getA().setPosition(c.getA().getPosition().additionner(correction.fois(c.getA().getInverseMasse())));
            if (c.getB()!=null) c.getB().setPosition(c.getB().getPosition().soustraire(correction.fois(c.getB().getInverseMasse())));
        }
    }
    private double contribution(CorpsRigide corps, Vecteur3D point, Vecteur3D axe) {
        if (corps==null || corps.getInverseMasse()==0) return 0;
        Vecteur3D r=point.moins(corps.getPosition());
        Vecteur3D croix=r.produitVectoriel(axe);
        return corps.getInverseMasse()+croix.produitScalaire(corps.getInverseInertieMonde().transformer(croix));
    }
    private double masseEffectiveInverse(Contact c, Vecteur3D axe) {
        return contribution(c.getA(),c.getPoint(),axe)+contribution(c.getB(),c.getPoint(),axe);
    }
    private void appliquer(Contact c, Vecteur3D j) {
        c.getA().appliquerImpulsion(j,c.getPoint());
        if (c.getB()!=null) c.getB().appliquerImpulsion(j.fois(-1),c.getPoint());
    }
    private void resoudreVitesse(Contact c) {
        Vecteur3D n=c.getNormale();
        double k=masseEffectiveInverse(c,n);
        if (k<=1e-15) return;
        double ancienne=c.impulsionNormale;
        c.impulsionNormale=Math.max(0,ancienne+(c.vitesseCible-c.vitesseRelative().produitScalaire(n))/k);
        appliquer(c,n.fois(c.impulsionNormale-ancienne));
        if (c.getFriction()==0) return;
        Vecteur3D relative=c.vitesseRelative();
        Vecteur3D tangente=relative.moins(n.fois(relative.produitScalaire(n)));
        double vitesse=tangente.norme();
        Vecteur3D suivante=c.impulsionTangente.copie();
        if (vitesse>1e-12) {
            tangente.diviserParUnScalaire(vitesse);
            double kt=masseEffectiveInverse(c,tangente);
            suivante.soustraire(tangente.fois(vitesse/kt));
        }
        double limite=c.getFriction()*c.impulsionNormale;
        if (suivante.norme()>limite) suivante.normaliser().multiplierParUnScalaire(limite);
        appliquer(c,suivante.moins(c.impulsionTangente));
        c.impulsionTangente=suivante;
    }
}
