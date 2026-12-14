package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OctreeTest {
    private Box boite(double x,double y,double z,double taille) {
        return Box.creer(new Vecteur3D(x,y,z),new Vecteur3D(taille,taille,taille),1);
    }
    @Test void pairesEgalesARechercheExhaustiveSurNuagesAleatoires() {
        Random random=new Random(935);
        for (int scene=0;scene<12;scene++) {
            List<Box> boites=new ArrayList<>();
            for (int i=0;i<90;i++) boites.add(boite(random.nextDouble()*20-10,random.nextDouble()*20-10,
                    random.nextDouble()*20-10,0.1+random.nextDouble()*1.7));
            verifierPaires(boites);
        }
    }
    private void verifierPaires(List<Box> boites) {
        Octree arbre=new Octree(2,7); arbre.reconstruire(boites);
        Set<String> attendu=new HashSet<>(), obtenu=new HashSet<>();
        for (int i=0;i<boites.size();i++) for (int j=i+1;j<boites.size();j++)
            if (boites.get(i).getSphereEnglobante().chevauche(boites.get(j).getSphereEnglobante())) attendu.add(i+":"+j);
        for (Octree.Paire p : arbre.pairesPotentielles())
            assertTrue(obtenu.add(boites.indexOf(p.a())+":"+boites.indexOf(p.b())),"Paire dupliquée");
        assertEquals(attendu,obtenu);
    }
    @Test void frontieresParentsEtSpheresTangentes() {
        verifierPaires(List.of(boite(0,0,0,4),boite(3,3,3,0.2),boite(-3,-3,-3,0.2),
                boite(-1,0,0,1/Math.sqrt(3)),boite(1,0,0,1/Math.sqrt(3)),boite(20,20,20,0.1)));
    }
    @Test void racineSadapteAuxObjetsSortantDeLaScene() {
        Box a=boite(0,0,0,1), b=boite(1000,0,0,1); Octree arbre=new Octree(1,4);
        arbre.reconstruire(List.of(a,b)); assertTrue(arbre.pairesPotentielles().isEmpty());
        a.getCorps().setPosition(new Vecteur3D(1001,0,0)); arbre.reconstruire(List.of(a,b));
        assertEquals(1,arbre.pairesPotentielles().size());
    }
    @Test void subdivisionEtDonneesDeVisualisation() {
        List<Box> boites=new ArrayList<>();
        for (int x : new int[]{-5,5}) for (int y : new int[]{-5,5}) for (int z : new int[]{-5,5}) boites.add(boite(x,y,z,0.1));
        Octree arbre=new Octree(1,4); arbre.reconstruire(boites);
        assertTrue(arbre.getCellules().size()>1);
        assertEquals(8,arbre.getCellules().stream().mapToInt(Octree.Cellule::objets).sum());
        Vecteur3D c=arbre.getCellules().get(0).centre(); c.additionner(new Vecteur3D(10,0,0));
        assertEquals(0,arbre.getCellules().get(0).centre().getX(),1e-12);
    }
    @Test void sphereCoupeeParUnPlanNEmpechePasLaSubdivision() {
        // Des caisses au sol : le plan de découpe en hauteur les traverse toutes.
        List<Box> boites=new ArrayList<>();
        for (int x : new int[]{-8,8}) for (int z : new int[]{-8,8})
            for (int i=0;i<3;i++) for (int j=0;j<2;j++) boites.add(boite(x+i*0.8,0,z+j*0.8,0.4));
        Octree arbre=new Octree(); arbre.reconstruire(boites);
        assertTrue(arbre.getCellules().stream().anyMatch(c -> c.profondeur()>1 && c.objets()>0));
        assertEquals(0,arbre.getCellules().get(0).objets());
        verifierPaires(boites);
    }
    @Test void videEtCouplesStatiques() {
        Octree arbre=new Octree(); arbre.reconstruire(List.of()); assertTrue(arbre.getCellules().isEmpty());
        Box a=boite(0,0,0,1), b=boite(0,0,0,1);
        a.getCorps().setInverseMasse(0); b.getCorps().setInverseMasse(0);
        arbre.reconstruire(List.of(a,b)); assertTrue(arbre.pairesPotentielles().isEmpty());
    }
}
