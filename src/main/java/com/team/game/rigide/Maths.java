package com.team.game.rigide;

import com.team.game.Vecteur3D;

/** Validation commune aux objets physiques. */
final class Maths {
    private Maths() { }
    static double fini(double v) {
        if (!Double.isFinite(v)) throw new IllegalArgumentException("Valeur non finie");
        return v;
    }
    static double positif(double v) {
        if (fini(v) <= 0) throw new IllegalArgumentException("Valeur strictement positive requise");
        return v;
    }
    static double positifOuNul(double v) {
        if (fini(v) < 0) throw new IllegalArgumentException("Valeur positive ou nulle requise");
        return v;
    }
    static Vecteur3D copie(Vecteur3D v) {
        fini(v.getX()); fini(v.getY()); fini(v.getZ());
        return v.copie();
    }
    static double composante(Vecteur3D v, int i) {
        return switch (i) { case 0 -> v.getX(); case 1 -> v.getY(); case 2 -> v.getZ();
            default -> throw new IndexOutOfBoundsException(i); };
    }
}
