package com.team.game.rigide;

import com.team.game.Vecteur3D;

/** Matrice immuable 3 x 3, coefficients rangés par lignes. */
public final class Matrix3 {
    private final double[] m;
    public Matrix3(double... valeurs) {
        if (valeurs.length != 9) throw new IllegalArgumentException("9 coefficients requis");
        m = valeurs.clone();
        for (double v : m) Maths.fini(v);
    }
    public static Matrix3 identite() { return diagonale(1, 1, 1); }
    public static Matrix3 diagonale(double x, double y, double z) {
        return new Matrix3(x,0,0, 0,y,0, 0,0,z);
    }
    public double get(int ligne, int colonne) {
        if (ligne < 0 || ligne > 2 || colonne < 0 || colonne > 2) throw new IndexOutOfBoundsException();
        return m[ligne * 3 + colonne];
    }
    public Vecteur3D transformer(Vecteur3D v) {
        return new Vecteur3D(m[0]*v.getX()+m[1]*v.getY()+m[2]*v.getZ(),
                m[3]*v.getX()+m[4]*v.getY()+m[5]*v.getZ(), m[6]*v.getX()+m[7]*v.getY()+m[8]*v.getZ());
    }
    public Matrix3 multiplier(Matrix3 b) {
        double[] r = new double[9];
        for (int i=0;i<3;i++) for (int j=0;j<3;j++) for (int k=0;k<3;k++)
            r[i*3+j] += get(i,k)*b.get(k,j);
        return new Matrix3(r);
    }
    public Matrix3 transposee() { return new Matrix3(m[0],m[3],m[6], m[1],m[4],m[7], m[2],m[5],m[8]); }
    public double determinant() {
        return m[0]*(m[4]*m[8]-m[5]*m[7])-m[1]*(m[3]*m[8]-m[5]*m[6])+m[2]*(m[3]*m[7]-m[4]*m[6]);
    }
    public Matrix3 inverse() {
        double d = determinant();
        if (!Double.isFinite(d) || d == 0) throw new IllegalArgumentException("Matrice singulière");
        return new Matrix3((m[4]*m[8]-m[5]*m[7])/d, (m[2]*m[7]-m[1]*m[8])/d, (m[1]*m[5]-m[2]*m[4])/d,
            (m[5]*m[6]-m[3]*m[8])/d, (m[0]*m[8]-m[2]*m[6])/d, (m[2]*m[3]-m[0]*m[5])/d,
            (m[3]*m[7]-m[4]*m[6])/d, (m[1]*m[6]-m[0]*m[7])/d, (m[0]*m[4]-m[1]*m[3])/d);
    }
}
