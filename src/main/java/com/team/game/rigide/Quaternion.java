package com.team.game.rigide;

import com.team.game.Vecteur3D;

/** Quaternion unitaire immuable (w, x, y, z), rotation du repère local vers le monde. */
public final class Quaternion {
    private final double w, x, y, z;
    public Quaternion() { this(1,0,0,0); }
    public Quaternion(double w, double x, double y, double z) {
        double n = Math.hypot(Math.hypot(w,x), Math.hypot(y,z));
        Maths.positif(n);
        this.w=w/n; this.x=x/n; this.y=y/n; this.z=z/n;
    }
    public static Quaternion axeAngle(Vecteur3D axe, double angle) {
        Maths.fini(angle);
        Vecteur3D n = Maths.copie(axe);
        Maths.positif(n.norme()); n.normaliser();
        double s = Math.sin(angle/2);
        return new Quaternion(Math.cos(angle/2), n.getX()*s, n.getY()*s, n.getZ()*s);
    }
    public Quaternion multiplier(Quaternion b) {
        return new Quaternion(w*b.w-x*b.x-y*b.y-z*b.z, w*b.x+x*b.w+y*b.z-z*b.y,
                w*b.y-x*b.z+y*b.w+z*b.x, w*b.z+x*b.y-y*b.x+z*b.w);
    }
    /** Vitesse angulaire exprimée dans le monde, en radians/seconde. */
    public Quaternion integrer(Vecteur3D omega, double dt) {
        Maths.positifOuNul(dt); Maths.copie(omega);
        double angle = omega.norme()*dt;
        return angle == 0 ? this : axeAngle(omega, angle).multiplier(this);
    }
    public Matrix3 matrice() {
        return new Matrix3(1-2*(y*y+z*z), 2*(x*y-z*w), 2*(x*z+y*w),
                2*(x*y+z*w), 1-2*(x*x+z*z), 2*(y*z-x*w),
                2*(x*z-y*w), 2*(y*z+x*w), 1-2*(x*x+y*y));
    }
    public double getW() { return w; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
}
