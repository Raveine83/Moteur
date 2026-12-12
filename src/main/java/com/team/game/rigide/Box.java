package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.ArrayList;
import java.util.List;

/** Boîte orientée (OBB), dimensions exprimées en demi-longueurs. */
public final class Box extends Primitive {
    private final Vecteur3D demiDimensions;
    public Box(CorpsRigide corps, Vecteur3D demiDimensions) {
        super(corps); this.demiDimensions=Maths.copie(demiDimensions);
        for (int i=0;i<3;i++) Maths.positif(Maths.composante(demiDimensions,i));
    }
    /** Fabrique un corps homogène ; masse nulle = obstacle statique. */
    public static Box creer(Vecteur3D position, Vecteur3D demiDimensions, double masse) {
        Maths.positifOuNul(masse);
        CorpsRigide c=new CorpsRigide(); c.setPosition(position);
        Box boite=new Box(c,demiDimensions);
        if (masse==0) c.setInverseMasse(0);
        else {
            c.setMasse(masse);
            double x=demiDimensions.getX(), y=demiDimensions.getY(), z=demiDimensions.getZ();
            c.setTenseurInertie(Matrix3.diagonale(masse*(y*y+z*z)/3,masse*(x*x+z*z)/3,masse*(x*x+y*y)/3));
        }
        return boite;
    }
    public Vecteur3D getDemiDimensions() { return demiDimensions.copie(); }
    public double demiDimension(int i) { return Maths.composante(demiDimensions,i); }
    public Vecteur3D axe(int i) {
        return getCorps().getTransformation().transformerDirection(switch (i) {
            case 0 -> new Vecteur3D(1,0,0); case 1 -> new Vecteur3D(0,1,0); case 2 -> new Vecteur3D(0,0,1);
            default -> throw new IndexOutOfBoundsException(i);
        });
    }
    public List<Vecteur3D> sommets() {
        List<Vecteur3D> resultat=new ArrayList<>(8);
        Matrix4 t=getCorps().getTransformation();
        for (int x : new int[]{-1,1}) for (int y : new int[]{-1,1}) for (int z : new int[]{-1,1})
            resultat.add(t.transformerPoint(new Vecteur3D(x*demiDimensions.getX(),y*demiDimensions.getY(),z*demiDimensions.getZ())));
        return List.copyOf(resultat);
    }
    public double rayonProjete(Vecteur3D axe) {
        double r=0;
        for (int i=0;i<3;i++) r+=demiDimension(i)*Math.abs(axe(i).produitScalaire(axe));
        return r;
    }
    @Override public Sphere getSphereEnglobante() { return new Sphere(getCorps().getPosition(),demiDimensions.norme()); }
}
