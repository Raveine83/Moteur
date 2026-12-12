package com.team.game.rigide;

import com.team.game.Vecteur3D;

/** Volume englobant immuable ; il ne représente pas la géométrie de contact. */
public final class Sphere {
    private final Vecteur3D centre;
    private final double rayon;
    public Sphere(Vecteur3D centre, double rayon) {
        this.centre=Maths.copie(centre); this.rayon=Maths.positif(rayon);
    }
    public Vecteur3D getCentre() { return centre.copie(); }
    public double getRayon() { return rayon; }
    public boolean chevauche(Sphere autre) {
        double somme=rayon+autre.rayon;
        return centre.moins(autre.centre).normeCarre()<=somme*somme;
    }
}
