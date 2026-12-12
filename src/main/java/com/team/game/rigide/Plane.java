package com.team.game.rigide;

import com.team.game.Vecteur3D;

/** Demi-espace solide n.p < offset ; la normale pointe vers l'espace libre. */
public final class Plane {
    private final Vecteur3D normale;
    private final double offset;
    public Plane(Vecteur3D normale, double offset) {
        Vecteur3D n=Maths.copie(normale);
        double longueur=Maths.positif(n.norme());
        this.normale=n.diviserParUnScalaire(longueur); this.offset=Maths.fini(offset)/longueur;
    }
    public Vecteur3D getNormale() { return normale.copie(); }
    public double getOffset() { return offset; }
    public double distance(Vecteur3D point) { return normale.produitScalaire(point)-offset; }
}
