package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.team.game.rigide.MathematiquesRigidesTest.vecteur;

class CollisionsRigidesTest {
    private final DetecteurCollisions detecteur=new DetecteurCollisions();
    private Box cube(double x,double y,double z) { return Box.creer(new Vecteur3D(x,y,z),new Vecteur3D(1,1,1),1); }
    @Test void boitePlanGenereQuatreContactsEtProfondeurs() {
        Box b=cube(0,0.8,0); CollisionData d=new CollisionData();
        detecteur.boitePlan(b,new Plane(new Vecteur3D(0,2,0),0),d);
        assertEquals(4,d.getContacts().size());
        for (Contact c : d.getContacts()) {
            assertEquals(0.2,c.getPenetration(),1e-12); assertEquals(0,c.getPoint().getY(),1e-12);
            vecteur(new Vecteur3D(0,1,0),c.getNormale(),1e-12);
        }
    }
    @Test void planNormaliseAussiSonOffset() {
        Plane p=new Plane(new Vecteur3D(0,2,0),4);
        assertEquals(0,p.distance(new Vecteur3D(0,2,0)),1e-12);
        assertThrows(IllegalArgumentException.class,() -> new Plane(new Vecteur3D(),0));
    }
    @Test void boitePlanInclineEtContactExactAuRepos() {
        CollisionData d=new CollisionData(); Box b=cube(0,1,0);
        detecteur.boitePlan(b,new Plane(new Vecteur3D(0,1,0),0),d); assertEquals(4,d.getContacts().size());
        d.vider(); b.getCorps().setPosition(new Vecteur3D(0,3,0));
        detecteur.boitePlan(b,new Plane(new Vecteur3D(0,1,0),0),d); assertTrue(d.getContacts().isEmpty());
        b.getCorps().setPosition(new Vecteur3D(0,0.5,0));
        b.getCorps().setOrientation(Quaternion.axeAngle(new Vecteur3D(0,0,1),0.4));
        Plane p=new Plane(new Vecteur3D(1,2,1),0); detecteur.boitePlan(b,p,d);
        assertFalse(d.getContacts().isEmpty());
        for (Contact c : d.getContacts()) assertEquals(0,p.distance(c.getPoint()),1e-10);
    }
    @Test void spheresEnglobantesNeSontPasDesContactsBoiteBoite() {
        Box a=cube(0,0,0), b=cube(2.5,0,0); assertTrue(a.getSphereEnglobante().chevauche(b.getSphereEnglobante()));
        CollisionData d=new CollisionData(); detecteur.boiteBoite(a,b,d); assertTrue(d.getContacts().isEmpty());
    }
    @Test void faceFaceProduitQuatreContactsEtBonneNormale() {
        Box a=cube(0,0,0), b=cube(1.5,0,0); CollisionData d=new CollisionData();
        detecteur.boiteBoite(a,b,d); assertEquals(4,d.getContacts().size());
        for (Contact c : d.getContacts()) {
            assertEquals(0.5,c.getPenetration(),1e-12); assertEquals(-1,c.getNormale().getX(),1e-12);
            assertEquals(0.75,c.getPoint().getX(),1e-12);
        }
    }
    @Test void collisionsTourneesEtSymetrie() {
        Random r=new Random(2026); int avecContact=0;
        for (int i=0;i<150;i++) {
            Box a=cube(0,0,0), b=cube(r.nextDouble()*4-2,r.nextDouble()*4-2,r.nextDouble()*4-2);
            a.getCorps().setOrientation(Quaternion.axeAngle(new Vecteur3D(1,2,3),r.nextDouble()*3));
            b.getCorps().setOrientation(Quaternion.axeAngle(new Vecteur3D(3,1,2),r.nextDouble()*3));
            CollisionData ab=new CollisionData(), ba=new CollisionData();
            detecteur.boiteBoite(a,b,ab); detecteur.boiteBoite(b,a,ba);
            assertEquals(ab.getContacts().isEmpty(),ba.getContacts().isEmpty());
            if (!ab.getContacts().isEmpty()) {
                avecContact++;
                vecteur(ab.getContacts().get(0).getNormale().fois(-1),ba.getContacts().get(0).getNormale(),1e-8);
                for (Contact c : ab.getContacts()) assertTrue(Double.isFinite(c.getPoint().norme()));
            }
        }
        assertTrue(avecContact>50);
    }
    @Test void impulsionElastiqueConserveQuantiteDeMouvementEtEnergie() {
        Box a=cube(-1,0,0), b=cube(1,0,0); a.getCorps().setVitesse(new Vecteur3D(2,0,0));
        CollisionData d=new CollisionData(1,0); detecteur.boiteBoite(a,b,d); new ResolveurContacts().resoudre(d.getContacts());
        assertEquals(0,a.getCorps().getVitesse().getX(),1e-7);
        assertEquals(2,b.getCorps().getVitesse().getX(),1e-7);
        assertEquals(2,0.5*(a.getCorps().getVitesse().normeCarre()+b.getCorps().getVitesse().normeCarre()),1e-7);
        assertEquals(0,a.getCorps().getRotation().norme(),1e-7);
    }
    @Test void chocDecentreProduitRotation() {
        CorpsRigide a=new CorpsRigide(); a.setVitesse(new Vecteur3D(0,-2,0));
        Contact c=new Contact(a,null,new Vecteur3D(1,-1,0),new Vecteur3D(0,1,0),0,1,0);
        new ResolveurContacts().resoudre(List.of(c));
        assertTrue(a.getRotation().getZ()>0.5); assertEquals(2,a.vitesseAuPoint(c.getPoint()).getY(),1e-10);
    }
    @Test void pasDImpulsionAttractivePourCorpsQuiSeloignent() {
        CorpsRigide a=new CorpsRigide(); a.setVitesse(new Vecteur3D(0,2,0));
        Contact c=new Contact(a,null,new Vecteur3D(),new Vecteur3D(0,1,0),0,1,0);
        new ResolveurContacts().resoudre(List.of(c)); assertEquals(2,a.getVitesse().getY(),1e-12);
    }
    @Test void correctionPenetrationNAdditionnePasQuatreFoisLaProfondeur() {
        Box b=cube(0,0.5,0); CollisionData d=new CollisionData(0,0);
        detecteur.boitePlan(b,new Plane(new Vecteur3D(0,1,0),0),d);
        new ResolveurContacts().resoudre(d.getContacts());
        assertEquals(0.9999,b.getCorps().getPosition().getY(),1e-8);
        assertEquals(0,b.getCorps().getVitesse().norme());
    }
    @Test void correctionRespecteLesMassesEtCorpsStatique() {
        Box a=cube(0,0,0), b=cube(1.5,0,0); b.getCorps().setInverseMasse(0);
        CollisionData d=new CollisionData(); detecteur.boiteBoite(a,b,d); new ResolveurContacts().resoudre(d.getContacts());
        assertEquals(1.5,b.getCorps().getPosition().getX()); assertEquals(-0.4999,a.getCorps().getPosition().getX(),1e-8);
    }
    @Test void frictionReduitLaVitesseTangente() {
        Box b=cube(0,1,0); b.getCorps().setVitesse(new Vecteur3D(2,-1,0));
        CollisionData d=new CollisionData(0,0.8); detecteur.boitePlan(b,new Plane(new Vecteur3D(0,1,0),0),d);
        new ResolveurContacts().resoudre(d.getContacts());
        assertTrue(b.getCorps().getVitesse().getX()<1.5);
        assertTrue(b.getCorps().getVitesse().getX()>=0);
        assertEquals(0,b.getCorps().getVitesse().getY(),1e-6);
    }

    @Test void axesAreteAreteEliminentLesFauxPositifsDesSixAxesDeFace() {
        // Oracle indépendant : projeter les huit sommets, sans rayonProjete().
        Random r=new Random(1147); int separesSeulementParAretes=0, contactsAretes=0;
        for (int essai=0;essai<1000;essai++) {
            Box a=Box.creer(new Vecteur3D(),new Vecteur3D(1.5,0.3,0.4),1);
            Box b=Box.creer(new Vecteur3D(r.nextDouble()*4-2,r.nextDouble()*4-2,r.nextDouble()*4-2),new Vecteur3D(1.3,0.4,0.3),1);
            a.getCorps().setOrientation(Quaternion.axeAngle(new Vecteur3D(1,2,3),r.nextDouble()*4));
            b.getCorps().setOrientation(Quaternion.axeAngle(new Vecteur3D(3,1,2),r.nextDouble()*4));
            boolean separationFaces=false, separationAretes=false;
            for (int i=0;i<3;i++) {
                separationFaces |= separesSur(a,b,a.axe(i)) || separesSur(a,b,b.axe(i));
                for (int j=0;j<3;j++) separationAretes |= separesSur(a,b,a.axe(i).produitVectoriel(b.axe(j)));
            }
            CollisionData d=new CollisionData(); detecteur.boiteBoite(a,b,d);
            assertEquals(separationFaces || separationAretes,d.getContacts().isEmpty());
            if (!separationFaces && separationAretes) separesSeulementParAretes++;
            if (d.getContacts().size()==1) contactsAretes++;
        }
        assertTrue(separesSeulementParAretes>10,"Exercer les neuf axes croisés");
        assertTrue(contactsAretes>10,"Exercer les points de contact entre arêtes");
    }
    private boolean separesSur(Box a, Box b, Vecteur3D axe) {
        if (axe.normeCarre()<1e-14) return false;
        axe.normaliser();
        double minA=Double.POSITIVE_INFINITY,maxA=Double.NEGATIVE_INFINITY;
        double minB=Double.POSITIVE_INFINITY,maxB=Double.NEGATIVE_INFINITY;
        for (Vecteur3D p : a.sommets()) { double v=p.produitScalaire(axe); minA=Math.min(minA,v); maxA=Math.max(maxA,v); }
        for (Vecteur3D p : b.sommets()) { double v=p.produitScalaire(axe); minB=Math.min(minB,v); maxB=Math.max(maxB,v); }
        return maxA<minB-1e-9 || maxB<minA-1e-9;
    }
    @Test void chocDeMassesDifferentesSuitSolutionAnalytique() {
        Box a=cube(-1,0,0), b=Box.creer(new Vecteur3D(1,0,0),new Vecteur3D(1,1,1),3);
        a.getCorps().setVitesse(new Vecteur3D(4,0,0));
        CollisionData d=new CollisionData(1,0); detecteur.boiteBoite(a,b,d); new ResolveurContacts().resoudre(d.getContacts());
        assertEquals(-2,a.getCorps().getVitesse().getX(),1e-6);
        assertEquals(2,b.getCorps().getVitesse().getX(),1e-6);
    }
    @Test void collisionObliqueConserveMomentCinetiqueTotal() {
        CorpsRigide a=new CorpsRigide(), b=new CorpsRigide();
        a.setPosition(new Vecteur3D(-1,0,0)); b.setPosition(new Vecteur3D(1,0,0));
        a.setVitesse(new Vecteur3D(3,0,0));
        Contact c=new Contact(a,b,new Vecteur3D(0,0.5,0),new Vecteur3D(-1,0,0),0,0.5,0);
        new ResolveurContacts().resoudre(List.of(c));
        vecteur(new Vecteur3D(3,0,0),a.getVitesse().additionner(b.getVitesse()),1e-10);
        Vecteur3D moment=a.getPosition().produitVectoriel(a.getVitesse()).additionner(a.getRotation())
                .additionner(b.getPosition().produitVectoriel(b.getVitesse())).additionner(b.getRotation());
        assertEquals(0,moment.norme(),1e-10);
        assertTrue(a.getRotation().norme()>0.1);
    }
}
