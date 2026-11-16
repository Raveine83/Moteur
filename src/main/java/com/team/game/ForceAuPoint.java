package com.team.game;

/**
 * Force constante (exprimée dans le monde) appliquée chaque frame en un
 * point fixe d'un corps rigide, donné dans le repère de l'objet : par
 * exemple une poussée sur un coin d'une boîte. Le point tourne avec
 * l'objet. Sur une particule simple, la force s'applique au centre.
 */
public class ForceAuPoint implements GenerateurForce
{
    private final Vecteur3D force;
    private final Vecteur3D pointLocal;

    public ForceAuPoint(Vecteur3D force, Vecteur3D pointLocal)
    {
        this.force = force.copie();
        this.pointLocal = pointLocal.copie();
    }

    @Override
    public void mettreAJourForce(Particule particule, double dt)
    {
        if (particule instanceof CorpsRigide)
        {
            ((CorpsRigide) particule).ajouterForceAuPointLocal(force, pointLocal);
        }
        else
        {
            particule.ajouterForce(force);
        }
    }
}
