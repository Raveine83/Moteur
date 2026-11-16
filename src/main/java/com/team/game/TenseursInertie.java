package com.team.game;

/**
 * Tenseurs d'inertie de solides homogènes usuels, exprimés
 * dans le repère de l'objet, centré sur le centre de masse. Les valeurs
 * sont les primitives connues (intégrer un solide continu est trop
 * compliqué à chaque fois) ; pour un autre point de rotation, on utilise le
 * théorème des axes parallèles.
 *
 * Le tenseur d'une masse ponctuelle m à la position r est
 *   J = m (|r|^2 I - r r^T)
 * et celui d'un objet composé est la somme des tenseurs de ses éléments.
 */
public final class TenseursInertie
{
    private TenseursInertie()
    {
    }

    /**
     * Boîte pleine de dimensions largeur (x), hauteur (y), profondeur (z) :
     *   Jxx = m/12 (h^2 + d^2), Jyy = m/12 (w^2 + d^2), Jzz = m/12 (w^2 + h^2)
     */
    public static Matrix3 boite(
        double masse,
        double largeur,
        double hauteur,
        double profondeur)
    {
        verifierPositif(masse, "La masse");
        verifierPositif(largeur, "La largeur");
        verifierPositif(hauteur, "La hauteur");
        verifierPositif(profondeur, "La profondeur");

        double facteur = masse / 12.0;

        return Matrix3.diagonale(
            facteur * (hauteur * hauteur + profondeur * profondeur),
            facteur * (largeur * largeur + profondeur * profondeur),
            facteur * (largeur * largeur + hauteur * hauteur)
        );
    }

    /** Sphère pleine : J = (2/5) m r^2 sur chaque axe. */
    public static Matrix3 spherePleine(double masse, double rayon)
    {
        verifierPositif(masse, "La masse");
        verifierPositif(rayon, "Le rayon");

        double j = 0.4 * masse * rayon * rayon;

        return Matrix3.diagonale(j, j, j);
    }

    /** Sphère creuse : J = (2/3) m r^2 sur chaque axe. */
    public static Matrix3 sphereCreuse(double masse, double rayon)
    {
        verifierPositif(masse, "La masse");
        verifierPositif(rayon, "Le rayon");

        double j = (2.0 / 3.0) * masse * rayon * rayon;

        return Matrix3.diagonale(j, j, j);
    }

    /**
     * Cylindre plein d'axe y : Jyy = m r^2 / 2,
     * Jxx = Jzz = m (3 r^2 + h^2) / 12.
     */
    public static Matrix3 cylindre(double masse, double rayon, double hauteur)
    {
        verifierPositif(masse, "La masse");
        verifierPositif(rayon, "Le rayon");
        verifierPositif(hauteur, "La hauteur");

        double jAxe = 0.5 * masse * rayon * rayon;
        double jTransverse =
            masse * (3 * rayon * rayon + hauteur * hauteur) / 12.0;

        return Matrix3.diagonale(jTransverse, jAxe, jTransverse);
    }

    /**
     * Masse ponctuelle m située à la position r du point de rotation :
     * J = m (|r|^2 I - r r^T).
     */
    public static Matrix3 massePonctuelle(double masse, Vecteur3D r)
    {
        verifierPositif(masse, "La masse");

        return Matrix3.identite().fois(r.normeCarre())
            .moins(Matrix3.produitExterieur(r, r))
            .fois(masse);
    }

    /**
     * Théorème des axes parallèles : tenseur d'un objet de masse m dont le
     * tenseur au centre de masse est donné, pour un point de rotation
     * décalé de d par rapport au centre de masse :
     *   J' = J_cm + m (|d|^2 I - d d^T)
     */
    public static Matrix3 axesParalleles(
        Matrix3 tenseurCentreDeMasse,
        double masse,
        Vecteur3D decalage)
    {
        return tenseurCentreDeMasse.plus(massePonctuelle(masse, decalage));
    }

    private static void verifierPositif(double valeur, String nom)
    {
        if (!(valeur > 0))
        {
            throw new IllegalArgumentException(
                nom + " doit être strictement positif(ve)."
            );
        }
    }
}
