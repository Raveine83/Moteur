package com.team.game.rigide;

import com.team.game.Vecteur3D;

/** Transformation homogène rigide 4 x 4 (rotation et translation, sans échelle). */
public final class Matrix4 {
    private final Matrix3 rotation;
    private final Vecteur3D translation;
    public Matrix4() { this(new Quaternion(), new Vecteur3D()); }
    public Matrix4(Quaternion orientation, Vecteur3D position) { this(orientation.matrice(), position); }
    private Matrix4(Matrix3 rotation, Vecteur3D position) {
        this.rotation=rotation; translation=Maths.copie(position);
    }
    public Vecteur3D transformerPoint(Vecteur3D p) { return rotation.transformer(p).additionner(translation); }
    public Vecteur3D transformerDirection(Vecteur3D v) { return rotation.transformer(v); }
    public Matrix4 multiplier(Matrix4 b) {
        return new Matrix4(rotation.multiplier(b.rotation), transformerPoint(b.translation));
    }
    public Matrix4 inverse() {
        Matrix3 r=rotation.transposee();
        return new Matrix4(r, r.transformer(translation).negation());
    }
    public double get(int ligne, int colonne) {
        if (ligne < 0 || ligne > 3 || colonne < 0 || colonne > 3) throw new IndexOutOfBoundsException();
        if (ligne==3) return colonne==3 ? 1 : 0;
        return colonne==3 ? Maths.composante(translation,ligne) : rotation.get(ligne,colonne);
    }
}
