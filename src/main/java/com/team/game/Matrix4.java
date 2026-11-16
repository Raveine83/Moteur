package com.team.game;

/**
 * Matrice 3x4 (transformation affine) : une matrice 3x3 de rotation ou de
 * mise à l'échelle plus une colonne de translation. La dernière ligne
 * (0, 0, 0, 1) d'une vraie matrice 4x4 est omise (chapitre 8) :
 *
 *   | m00 m01 m02 tx |
 *   | m10 m11 m12 ty |
 *   | m20 m21 m22 tz |
 *   |  0   0   0   1 |   (implicite)
 *
 * Un point est transformé avec sa translation (w = 1), une direction sans
 * (w = 0) : une translation ne doit pas modifier une direction.
 *
 * La classe est immuable : chaque opération retourne une nouvelle matrice.
 */
public final class Matrix4
{
    private final Matrix3 lineaire;
    private final Vecteur3D translation;

    /** Transformation identité. */
    public Matrix4()
    {
        this(Matrix3.identite(), new Vecteur3D());
    }

    public Matrix4(Matrix3 lineaire, Vecteur3D translation)
    {
        this.lineaire = lineaire;
        this.translation = translation.copie();
    }

    /* ---------- FABRIQUES ---------- */

    public static Matrix4 identite()
    {
        return new Matrix4();
    }

    public static Matrix4 translation(Vecteur3D t)
    {
        return new Matrix4(Matrix3.identite(), t);
    }

    public static Matrix4 rotation(Quaternion orientation)
    {
        return new Matrix4(orientation.versMatrix3(), new Vecteur3D());
    }

    /**
     * Transformation objet -> monde d'un corps : on tourne d'abord par
     * l'orientation, puis on translate à la position.
     */
    public static Matrix4 depuisOrientationEtPosition(
        Quaternion orientation,
        Vecteur3D position)
    {
        return new Matrix4(orientation.versMatrix3(), position);
    }

    /* ---------- ACCÈS ---------- */

    /** Partie linéaire 3x3 (rotation / échelle). */
    public Matrix3 getLineaire()
    {
        return lineaire;
    }

    public Vecteur3D getTranslation()
    {
        return translation.copie();
    }

    /** Coefficient (ligne, colonne) avec colonne 3 = translation. */
    public double get(int ligne, int colonne)
    {
        if (colonne == 3)
        {
            if (ligne < 0 || ligne > 2)
            {
                throw new IndexOutOfBoundsException("Ligne invalide : " + ligne);
            }

            return ligne == 0 ? translation.getX()
                : ligne == 1 ? translation.getY() : translation.getZ();
        }

        return lineaire.get(ligne, colonne);
    }

    /* ---------- TRANSFORMATIONS ---------- */

    /** Transforme un point : M p + t. */
    public Vecteur3D transformerPoint(Vecteur3D p)
    {
        return lineaire.fois(p).additionner(translation);
    }

    /** Transforme une direction : M d (la translation est ignorée). */
    public Vecteur3D transformerDirection(Vecteur3D d)
    {
        return lineaire.fois(d);
    }

    /**
     * Inverse de la transformation affine : M^-1 (p - t), soit une partie
     * linéaire M^-1 et une translation -M^-1 t.
     *
     * @throws ArithmeticException si la partie linéaire n'est pas inversible
     */
    public Matrix4 inverse()
    {
        Matrix3 inverseLineaire = lineaire.inverse();

        return new Matrix4(
            inverseLineaire,
            inverseLineaire.fois(translation).negation()
        );
    }

    /**
     * Composition this * autre : on applique d'abord autre, puis this.
     */
    public Matrix4 fois(Matrix4 autre)
    {
        return new Matrix4(
            lineaire.fois(autre.lineaire),
            lineaire.fois(autre.translation).additionner(translation)
        );
    }

    /** Somme terme à terme des 12 coefficients (ligne implicite ignorée). */
    public Matrix4 plus(Matrix4 autre)
    {
        return new Matrix4(
            lineaire.plus(autre.lineaire),
            translation.copie().additionner(autre.translation)
        );
    }

    /**
     * Déterminant de la matrice 4x4 complète. Comme la dernière ligne est
     * (0, 0, 0, 1), il est égal à celui de la partie linéaire.
     */
    public double determinant()
    {
        return lineaire.determinant();
    }

    /**
     * Transposée de la partie linéaire, avec une translation nulle (la
     * transposée d'une matrice 3x4 n'est pas une matrice 3x4).
     */
    public Matrix4 transposeeLineaire()
    {
        return new Matrix4(lineaire.transposee(), new Vecteur3D());
    }

    /* ---------- TESTS ---------- */

    public boolean egale(Matrix4 autre, double epsilon)
    {
        return lineaire.egale(autre.lineaire, epsilon)
            && translation.moins(autre.translation).norme() <= epsilon;
    }

    @Override
    public boolean equals(Object o)
    {
        return o instanceof Matrix4
            && lineaire.equals(((Matrix4) o).lineaire)
            && translation.equals(((Matrix4) o).translation);
    }

    @Override
    public int hashCode()
    {
        return java.util.Objects.hash(lineaire, translation.getX(),
            translation.getY(), translation.getZ());
    }

    @Override
    public String toString()
    {
        return lineaire + " + t" + translation;
    }
}
