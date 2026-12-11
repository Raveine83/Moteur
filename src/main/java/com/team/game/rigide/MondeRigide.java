package com.team.game.rigide;

import com.team.game.Vecteur3D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleConsumer;

/** Pipeline physique : forces, intégration, octree, contacts, impulsions. Unités SI. */
public final class MondeRigide {
    private final List<Box> boites=new ArrayList<>();
    private final List<Plane> plans=new ArrayList<>();
    private final Octree octree=new Octree();
    private final DetecteurCollisions detecteur=new DetecteurCollisions();
    private final ResolveurContacts resolveur=new ResolveurContacts();
    private Vecteur3D gravite=new Vecteur3D(0,-9.81,0);
    private List<Contact> contacts=List.of();
    private double restitution=0.25, friction=0.5, accumulateur;
    private final double pasFixe;
    private int pairesPotentielles;
    public MondeRigide() { this(1.0/240); }
    public MondeRigide(double pasFixe) { this.pasFixe=Maths.positif(pasFixe); }
    public void ajouter(Box boite) {
        Objects.requireNonNull(boite);
        if (boites.stream().anyMatch(b -> b.getCorps()==boite.getCorps()))
            throw new IllegalArgumentException("Une boîte par corps dans ce monde");
        boites.add(boite);
    }
    public void retirer(Box boite) { boites.remove(boite); }
    public void ajouter(Plane plan) { plans.add(Objects.requireNonNull(plan)); }
    public void retirer(Plane plan) { plans.remove(plan); }
    public List<Box> getBoites() { return List.copyOf(boites); }
    public List<Plane> getPlans() { return List.copyOf(plans); }
    public List<Contact> getContacts() { return contacts; }
    public List<Octree.Cellule> getCellulesOctree() { return octree.getCellules(); }
    public int getNombrePairesPotentielles() { return pairesPotentielles; }
    public double getPasFixe() { return pasFixe; }
    public void setGravite(Vecteur3D g) { gravite=Maths.copie(g); }
    public void setMateriau(double restitution, double friction) {
        CollisionData validation=new CollisionData(restitution,friction);
        this.restitution=validation.getRestitution(); this.friction=validation.getFriction();
    }
    /** Recalcule les contacts sans déplacer les corps (utile au débogage). */
    public void detecterCollisions() {
        octree.reconstruire(boites);
        List<Octree.Paire> paires=octree.pairesPotentielles(); pairesPotentielles=paires.size();
        CollisionData data=new CollisionData(restitution,friction);
        for (Octree.Paire paire : paires) detecteur.boiteBoite(paire.a(),paire.b(),data);
        for (Box boite : boites) for (Plane plan : plans) detecteur.boitePlan(boite,plan,data);
        contacts=data.getContacts();
    }
    /** Un sous-pas. Les forces déposées sur les corps sont consommées une fois. */
    public void simulerPas(double dt) {
        Maths.positifOuNul(dt);
        if (dt==0) return;
        for (Box boite : boites) {
            CorpsRigide c=boite.getCorps();
            if (c.getInverseMasse()>0) c.ajouterForce(gravite.fois(1/c.getInverseMasse()));
            c.integrer(dt);
        }
        detecterCollisions(); resolveur.resoudre(contacts);
        octree.reconstruire(boites); // Visualisation cohérente avec les positions corrigées.
    }
    public int avancer(double tempsFrame) { return avancer(tempsFrame,dt -> { }); }
    /**
     * Le callback est appelé AVANT chaque sous-pas pour les forces continues.
     * Au maximum 0,1 s de simulation par frame ; le surplus est abandonné.
     */
    public int avancer(double tempsFrame, DoubleConsumer avantSousPas) {
        Maths.positifOuNul(tempsFrame); Objects.requireNonNull(avantSousPas);
        accumulateur+=Math.min(tempsFrame,0.1); int nombre=0;
        while (accumulateur+1e-12>=pasFixe) {
            avantSousPas.accept(pasFixe); simulerPas(pasFixe);
            accumulateur=Math.max(0,accumulateur-pasFixe); nombre++;
        }
        return nombre;
    }
}
