package com.team.game.rigide;

import com.team.game.Vecteur3D;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.team.game.rigide.MathematiquesRigidesTest.vecteur;

class CorpsRigideTest {
    @Test void forceEtEulerSemiImplicite() {
        CorpsRigide c=new CorpsRigide(); c.setMasse(2); c.ajouterForce(new Vecteur3D(4,0,0)); c.integrer(0.5);
        vecteur(new Vecteur3D(1,0,0),c.getVitesse(),1e-12);
        vecteur(new Vecteur3D(0.5,0,0),c.getPosition(),1e-12);
        c.integrer(0.5); assertEquals(1,c.getVitesse().getX(),1e-12);
    }
    @Test void barreFrappeeLoinDuCentreResteStable() {
        // Régression : sans borne, omega atteignait 78 rad/s puis divergeait jusqu'à une valeur non finie.
        Box barre=Box.creer(new Vecteur3D(0,10,0),new Vecteur3D(0.9,0.15,0.15),3);
        barre.getCorps().appliquerImpulsion(new Vecteur3D(31,23,0),barre.getCorps().getPosition().additionner(new Vecteur3D(0,0.15,0.15)));
        assertTrue(barre.getCorps().getRotation().norme()<=barre.getCorps().getRotationMax()+1e-9);
        for (int i=0;i<720;i++) {
            barre.getCorps().ajouterForce(new Vecteur3D(0,-3*9.81,0)); barre.getCorps().integrer(1.0/240);
            assertTrue(Double.isFinite(barre.getCorps().getRotation().norme()));
            assertTrue(barre.getCorps().getRotation().norme()<=barre.getCorps().getRotationMax()+1e-9);
        }
    }
    @Test void forceDecentreeCreeUnCouple() {
        CorpsRigide c=new CorpsRigide();
        c.ajouterForceAuPoint(new Vecteur3D(0,2,0),new Vecteur3D(1,0,0)); c.integrer(0.5);
        assertEquals(1,c.getRotation().getZ(),1e-12);
        assertTrue(c.getOrientation().getZ()>0);
    }
    @Test void forceLocaleSuitOrientation() {
        CorpsRigide c=new CorpsRigide();
        c.setOrientation(Quaternion.axeAngle(new Vecteur3D(0,0,1),Math.PI/2));
        c.ajouterForceAuPointLocal(new Vecteur3D(2,0,0),new Vecteur3D(1,0,0)); c.integrer(0.5);
        assertEquals(-1,c.getRotation().getZ(),1e-12);
    }
    @Test void impulsionAuCentreEtHorsCentre() {
        CorpsRigide c=new CorpsRigide(); c.setMasse(2);
        c.appliquerImpulsion(new Vecteur3D(2,0,0),new Vecteur3D());
        assertEquals(1,c.getVitesse().getX(),1e-12); assertEquals(0,c.getRotation().norme());
        c.appliquerImpulsion(new Vecteur3D(0,2,0),new Vecteur3D(1,0,0));
        assertEquals(2,c.getRotation().getZ(),1e-12);
    }
    @Test void statiqueIgnoreForcesImpulsionsEtRotation() {
        CorpsRigide c=new CorpsRigide(); c.setInverseMasse(0);
        c.setVitesse(new Vecteur3D(1,2,3)); c.setRotation(new Vecteur3D(1,2,3));
        c.ajouterForceAuPoint(new Vecteur3D(0,10,0),new Vecteur3D(1,0,0));
        c.appliquerImpulsion(new Vecteur3D(1,0,0),new Vecteur3D()); c.integrer(1);
        assertEquals(0,c.getPosition().norme()); assertEquals(0,c.getOrientation().getX());
        assertEquals(0,c.vitesseAuPoint(new Vecteur3D(1,0,0)).norme());
    }
    @Test void tenseurBoiteEtRotationDansLeMonde() {
        Box b=Box.creer(new Vecteur3D(),new Vecteur3D(1,2,3),3);
        assertEquals(1.0/13,b.getCorps().getInverseInertieMonde().get(0,0),1e-12);
        b.getCorps().setOrientation(Quaternion.axeAngle(new Vecteur3D(0,0,1),Math.PI/2));
        assertEquals(1.0/10,b.getCorps().getInverseInertieMonde().get(0,0),1e-12);
    }
    @Test void amortissementEstIndependantDuNombreDePas() {
        CorpsRigide a=new CorpsRigide(), b=new CorpsRigide();
        for (CorpsRigide c : new CorpsRigide[]{a,b}) { c.setAmortissement(0.5,0.5); c.setVitesse(new Vecteur3D(4,0,0)); }
        a.integrer(1); for (int i=0;i<100;i++) b.integrer(0.01);
        vecteur(a.getVitesse(),b.getVitesse(),1e-12); assertEquals(2,a.getVitesse().getX(),1e-12);
    }
    @Test void etatNePeutPasEtreModifieParUnGetter() {
        CorpsRigide c=new CorpsRigide(); Vecteur3D p=new Vecteur3D(1,2,3); c.setPosition(p);
        p.negation(); c.getPosition().negation(); assertEquals(1,c.getPosition().getX());
    }
    @Test void parametresInvalidesRefuses() {
        CorpsRigide c=new CorpsRigide();
        assertThrows(IllegalArgumentException.class,() -> c.setMasse(-1));
        assertThrows(IllegalArgumentException.class,() -> c.integrer(-1));
        assertThrows(IllegalArgumentException.class,() -> c.setPosition(new Vecteur3D(Double.NaN,0,0)));
        assertThrows(IllegalArgumentException.class,() -> c.setTenseurInertie(Matrix3.diagonale(1,-1,1)));
        assertThrows(IllegalArgumentException.class,() -> c.setAmortissement(1.1,1));
    }
}
