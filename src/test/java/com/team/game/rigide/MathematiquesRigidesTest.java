package com.team.game.rigide;

import com.team.game.Vecteur3D;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MathematiquesRigidesTest {
    static void vecteur(Vecteur3D attendu, Vecteur3D obtenu, double epsilon) {
        assertEquals(0,attendu.moins(obtenu).norme(),epsilon,"Attendu "+attendu+", obtenu "+obtenu);
    }
    @Test void inverseEtProduitMatriceGenerale() {
        Matrix3 m=new Matrix3(2,1,0, 1,3,1, 0,1,2);
        assertEquals(8,m.determinant(),1e-12);
        Matrix3 produit=m.multiplier(m.inverse());
        for (int i=0;i<3;i++) for (int j=0;j<3;j++) assertEquals(i==j?1:0,produit.get(i,j),1e-12);
        vecteur(new Vecteur3D(4,10,8),m.transformer(new Vecteur3D(1,2,3)),1e-12);
    }
    @Test void transposeeEtSingularite() {
        Matrix3 m=new Matrix3(1,2,3,4,5,6,7,8,9);
        assertEquals(4,m.transposee().get(0,1));
        assertThrows(IllegalArgumentException.class,m::inverse);
        assertThrows(IllegalArgumentException.class,() -> new Matrix3(1,2));
    }
    @Test void quaternionQuartDeTour() {
        Quaternion q=Quaternion.axeAngle(new Vecteur3D(0,0,4),Math.PI/2);
        vecteur(new Vecteur3D(0,1,0),q.matrice().transformer(new Vecteur3D(1,0,0)),1e-12);
        vecteur(new Vecteur3D(-1,0,0),q.multiplier(q).matrice().transformer(new Vecteur3D(1,0,0)),1e-12);
    }
    @Test void quaternionResteUnitaireApresIntegration() {
        Quaternion q=new Quaternion();
        for (int i=0;i<10000;i++) q=q.integrer(new Vecteur3D(1,2,3),0.001);
        assertEquals(1,q.getW()*q.getW()+q.getX()*q.getX()+q.getY()*q.getY()+q.getZ()*q.getZ(),1e-12);
        assertEquals(1,q.matrice().determinant(),1e-12);
    }
    @Test void transformationHomogeneEtInverse() {
        Matrix4 t=new Matrix4(Quaternion.axeAngle(new Vecteur3D(0,0,1),Math.PI/2),new Vecteur3D(3,4,5));
        Vecteur3D p=new Vecteur3D(1,0,0);
        vecteur(new Vecteur3D(3,5,5),t.transformerPoint(p),1e-12);
        vecteur(new Vecteur3D(0,1,0),t.transformerDirection(p),1e-12);
        vecteur(p,t.inverse().transformerPoint(t.transformerPoint(p)),1e-12);
        Matrix4 id=t.multiplier(t.inverse());
        for (int i=0;i<4;i++) for (int j=0;j<4;j++) assertEquals(i==j?1:0,id.get(i,j),1e-12);
    }
    @Test void argumentsNonFinisEtQuaternionNulRefuses() {
        assertThrows(IllegalArgumentException.class,() -> new Quaternion(0,0,0,0));
        assertThrows(IllegalArgumentException.class,() -> Quaternion.axeAngle(new Vecteur3D(),1));
        assertThrows(IllegalArgumentException.class,() -> Matrix3.diagonale(Double.NaN,1,1));
    }
}
