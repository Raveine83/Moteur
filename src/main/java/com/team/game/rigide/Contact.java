package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.Objects;

/** Contact rigide : normale de B vers A, B nul pour un plan immobile. */
public final class Contact {
    private final CorpsRigide a, b;
    private final Vecteur3D point, normale, positionA, positionB;
    private final double penetration, restitution, friction;
    double impulsionNormale, vitesseCible;
    Vecteur3D impulsionTangente=new Vecteur3D();

    public Contact(CorpsRigide a, CorpsRigide b, Vecteur3D point, Vecteur3D normale,
                   double penetration, double restitution, double friction) {
        this.a=Objects.requireNonNull(a); this.b=b;
        if (a==b) throw new IllegalArgumentException("Deux corps distincts requis");
        this.point=Maths.copie(point); this.normale=Maths.copie(normale);
        Maths.positif(this.normale.norme()); this.normale.normaliser();
        this.penetration=Maths.positifOuNul(penetration);
        if (Maths.positifOuNul(restitution)>1) throw new IllegalArgumentException("Restitution dans [0,1]");
        this.restitution=restitution; this.friction=Maths.positifOuNul(friction);
        positionA=a.getPosition(); positionB=b==null ? new Vecteur3D() : b.getPosition();
    }
    public CorpsRigide getA() { return a; }
    public CorpsRigide getB() { return b; }
    public Vecteur3D getPoint() { return point.copie(); }
    public Vecteur3D getNormale() { return normale.copie(); }
    public double getPenetration() { return penetration; }
    public double getRestitution() { return restitution; }
    public double getFriction() { return friction; }
    public double getImpulsionNormale() { return impulsionNormale; }
    Vecteur3D vitesseRelative() {
        return a.vitesseAuPoint(point).soustraire(b==null ? new Vecteur3D() : b.vitesseAuPoint(point));
    }
    double penetrationRestante() {
        Vecteur3D deplacement=a.getPosition().moins(positionA);
        if (b!=null) deplacement.soustraire(b.getPosition().moins(positionB));
        return penetration-deplacement.produitScalaire(normale);
    }
}
