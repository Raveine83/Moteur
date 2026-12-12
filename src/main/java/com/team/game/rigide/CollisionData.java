package com.team.game.rigide;

import java.util.ArrayList;
import java.util.List;

/** Contacts et matériau commun d'une passe de détection, sans troncature silencieuse. */
public final class CollisionData {
    private final List<Contact> contacts=new ArrayList<>();
    private final double restitution, friction;
    public CollisionData() { this(0.25,0.5); }
    public CollisionData(double restitution, double friction) {
        if (Maths.positifOuNul(restitution)>1) throw new IllegalArgumentException("Restitution dans [0,1]");
        this.restitution=restitution; this.friction=Maths.positifOuNul(friction);
    }
    public double getRestitution() { return restitution; }
    public double getFriction() { return friction; }
    public List<Contact> getContacts() { return List.copyOf(contacts); }
    public void ajouter(Contact contact) { contacts.add(java.util.Objects.requireNonNull(contact)); }
    public void vider() { contacts.clear(); }
}
