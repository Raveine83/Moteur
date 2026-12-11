package com.team.game.rigide;

import com.team.game.Vecteur3D;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.team.game.rigide.MathematiquesRigidesTest.vecteur;

class MondeRigideTest {
    private Box boite(double y) { return Box.creer(new Vecteur3D(0,y,0),new Vecteur3D(0.5,0.5,0.5),1); }
    @Test void chuteEtReposPendantDixSecondes() {
        MondeRigide m=new MondeRigide(); Box b=boite(4); m.ajouter(b); m.ajouter(new Plane(new Vecteur3D(0,1,0),0));
        for (int i=0;i<2400;i++) m.simulerPas(m.getPasFixe());
        assertEquals(0.5,b.getCorps().getPosition().getY(),0.002);
        assertTrue(b.getCorps().getVitesse().norme()<0.002); assertTrue(b.getCorps().getRotation().norme()<0.002);
    }
    @Test void pileDeTroisBoitesResteStable() {
        MondeRigide m=new MondeRigide(); m.setMateriau(0,0.6); m.ajouter(new Plane(new Vecteur3D(0,1,0),0));
        Box[] pile={boite(0.5),boite(1.5),boite(2.5)};
        for (Box b : pile) m.ajouter(b);
        for (int i=0;i<1200;i++) m.simulerPas(m.getPasFixe());
        for (int i=0;i<3;i++) {
            assertEquals(i+0.5,pile[i].getCorps().getPosition().getY(),0.025);
            assertTrue(pile[i].getCorps().getVitesse().norme()<0.03);
        }
    }
    @Test void trajectoireIdentiqueA30Et60ImagesParSeconde() {
        MondeRigide a=new MondeRigide(), b=new MondeRigide(); Box ba=boite(100), bb=boite(100); a.ajouter(ba); b.ajouter(bb);
        for (int i=0;i<30;i++) a.avancer(1.0/30);
        for (int i=0;i<60;i++) b.avancer(1.0/60);
        vecteur(ba.getCorps().getPosition(),bb.getCorps().getPosition(),1e-10);
    }
    @Test void forceContinueEstAppliqueeDansChaqueSousPas() {
        MondeRigide m=new MondeRigide(); m.setGravite(new Vecteur3D()); Box b=boite(0); m.ajouter(b);
        int[] appels={0};
        for (int i=0;i<60;i++) m.avancer(1.0/60,dt -> { appels[0]++; b.getCorps().ajouterForce(new Vecteur3D(2,0,0)); });
        assertEquals(240,appels[0]); assertEquals(2,b.getCorps().getVitesse().getX(),1e-10);
    }
    @Test void mondeGereAjoutRetraitEtTempsInvalides() {
        MondeRigide m=new MondeRigide(); Box b=boite(0); m.ajouter(b);
        assertThrows(IllegalArgumentException.class,() -> m.ajouter(b));
        assertThrows(IllegalArgumentException.class,() -> m.avancer(Double.NaN));
        assertThrows(UnsupportedOperationException.class,() -> m.getBoites().clear());
        assertEquals(0,m.avancer(0)); assertEquals(24,m.avancer(10));
        m.retirer(b); m.detecterCollisions(); assertTrue(m.getCellulesOctree().isEmpty());
    }
    @Test void planInclineSansFrictionProduitUnGlissement() {
        MondeRigide m=new MondeRigide(); m.setMateriau(0,0);
        Vecteur3D normale=new Vecteur3D(0.3,1,0).normaliser();
        Plane p=new Plane(normale,0); m.ajouter(p);
        Box b=boite(2); m.ajouter(b);
        for (int i=0;i<480;i++) m.simulerPas(m.getPasFixe());
        assertTrue(b.getCorps().getPosition().getX()>1);
        for (Vecteur3D sommet : b.sommets()) assertTrue(p.distance(sommet)>-0.002);
    }
    @Test void graviteNeDependPasDeLaMasse() {
        MondeRigide m=new MondeRigide(); Box a=boite(10), b=Box.creer(new Vecteur3D(10,10,0),new Vecteur3D(0.5,0.5,0.5),100);
        m.ajouter(a); m.ajouter(b); m.simulerPas(0.1);
        assertEquals(a.getCorps().getVitesse().getY(),b.getCorps().getVitesse().getY(),1e-12);
    }
}
