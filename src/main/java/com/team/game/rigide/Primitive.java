package com.team.game.rigide;

import java.util.Objects;

/** Géométrie attachée au centre de masse d'un corps. */
public abstract class Primitive {
    private final CorpsRigide corps;
    protected Primitive(CorpsRigide corps) { this.corps=Objects.requireNonNull(corps); }
    public CorpsRigide getCorps() { return corps; }
    public abstract Sphere getSphereEnglobante();
}
