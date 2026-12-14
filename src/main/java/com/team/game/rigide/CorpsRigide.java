package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.Objects;

/** État dynamique 3D indépendant du rendu. Masse inverse nulle = corps immobile. */
public final class CorpsRigide {
    private Vecteur3D position=new Vecteur3D(), vitesse=new Vecteur3D(), rotation=new Vecteur3D();
    private Vecteur3D force=new Vecteur3D(), couple=new Vecteur3D();
    private Quaternion orientation=new Quaternion();
    private double inverseMasse=1, amortissement=1, amortissementAngulaire=1;
    /**
     * Borne de la vitesse angulaire (rad/s). Au-delà, l'intégration explicite du terme
     * gyroscopique diverge (omega*dt trop grand) : une barre frappée loin de son centre
     * atteignait 78 rad/s puis des valeurs non finies.
     */
    private double rotationMax=30;
    private Matrix3 inertieLocale=Matrix3.identite(), inverseInertieLocale=Matrix3.identite();

    public Vecteur3D getPosition() { return position.copie(); }
    public void setPosition(Vecteur3D p) { position=Maths.copie(p); }
    public Vecteur3D getVitesse() { return vitesse.copie(); }
    public void setVitesse(Vecteur3D v) { vitesse=Maths.copie(v); }
    public Vecteur3D getRotation() { return rotation.copie(); }
    public void setRotation(Vecteur3D v) { rotation=Maths.copie(v); }
    public Quaternion getOrientation() { return orientation; }
    public void setOrientation(Quaternion q) { orientation=Objects.requireNonNull(q); }
    public double getInverseMasse() { return inverseMasse; }
    public void setInverseMasse(double valeur) {
        inverseMasse=Maths.positifOuNul(valeur);
        if (inverseMasse==0) { vitesse=new Vecteur3D(); rotation=new Vecteur3D(); viderAccumulateurs(); }
    }
    public void setMasse(double masse) { setInverseMasse(1/Maths.positif(masse)); }
    public void setAmortissement(double lineaire, double angulaire) {
        if (Maths.positif(lineaire)>1 || Maths.positif(angulaire)>1)
            throw new IllegalArgumentException("Amortissements dans ]0,1]");
        amortissement=lineaire; amortissementAngulaire=angulaire;
    }
    /** Le tenseur doit être symétrique défini positif (critère de Sylvester). */
    public void setTenseurInertie(Matrix3 tenseur) {
        for (int i=0;i<3;i++) for (int j=0;j<3;j++)
            if (Math.abs(tenseur.get(i,j)-tenseur.get(j,i))>1e-10)
                throw new IllegalArgumentException("Inertie non symétrique");
        if (tenseur.get(0,0)<=0 || tenseur.get(0,0)*tenseur.get(1,1)-tenseur.get(0,1)*tenseur.get(1,0)<=0
                || tenseur.determinant()<=0) throw new IllegalArgumentException("Inertie non positive");
        Matrix3 inverse=tenseur.inverse();
        inertieLocale=tenseur; inverseInertieLocale=inverse;
    }
    public Matrix3 getInverseInertieMonde() {
        if (inverseMasse==0) return Matrix3.diagonale(0,0,0);
        Matrix3 r=orientation.matrice();
        return r.multiplier(inverseInertieLocale).multiplier(r.transposee());
    }
    public Matrix4 getTransformation() { return new Matrix4(orientation,position); }
    public void ajouterForce(Vecteur3D f) { force.additionner(Maths.copie(f)); }
    public void ajouterCouple(Vecteur3D c) { couple.additionner(Maths.copie(c)); }
    public void ajouterForceAuPoint(Vecteur3D f, Vecteur3D pointMonde) {
        Maths.copie(pointMonde); ajouterForce(f);
        couple.additionner(pointMonde.moins(position).produitVectoriel(f));
    }
    public void ajouterForceAuPointLocal(Vecteur3D f, Vecteur3D pointLocal) {
        ajouterForceAuPoint(f,getTransformation().transformerPoint(pointLocal));
    }
    public Vecteur3D vitesseAuPoint(Vecteur3D point) {
        return inverseMasse==0 ? new Vecteur3D() : vitesse.copie().additionner(rotation.produitVectoriel(point.moins(position)));
    }
    public void appliquerImpulsion(Vecteur3D impulsion, Vecteur3D point) {
        Maths.copie(impulsion); Maths.copie(point);
        if (inverseMasse==0) return;
        vitesse.additionner(impulsion.fois(inverseMasse));
        rotation.additionner(getInverseInertieMonde().transformer(point.moins(position).produitVectoriel(impulsion)));
        limiterRotation();
    }
    public double getRotationMax() { return rotationMax; }
    public void setRotationMax(double valeur) { rotationMax=Maths.positif(valeur); limiterRotation(); }
    private void limiterRotation() {
        double n=rotation.norme();
        if (n>rotationMax) rotation=rotation.fois(rotationMax/n);
    }
    public void viderAccumulateurs() { force=new Vecteur3D(); couple=new Vecteur3D(); }
    /** Euler semi-implicite ; terme gyroscopique omega x (I omega) inclus. */
    public void integrer(double dt) {
        Maths.positifOuNul(dt);
        if (dt==0) return;
        if (inverseMasse==0) { viderAccumulateurs(); return; }
        Matrix3 r=orientation.matrice();
        Vecteur3D moment=r.multiplier(inertieLocale).multiplier(r.transposee()).transformer(rotation);
        Vecteur3D alpha=getInverseInertieMonde().transformer(couple.moins(rotation.produitVectoriel(moment)));
        vitesse.additionner(force.fois(inverseMasse*dt)).multiplierParUnScalaire(Math.pow(amortissement,dt));
        rotation.additionner(alpha.fois(dt)).multiplierParUnScalaire(Math.pow(amortissementAngulaire,dt));
        limiterRotation();
        position.additionner(vitesse.fois(dt));
        orientation=orientation.integrer(rotation,dt);
        viderAccumulateurs();
    }
}
