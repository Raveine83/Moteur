package com.team.game;

/**
 * Matrice 3x3 (rotations, tenseurs d'inertie). Les valeurs sont rangées par
 * lignes : m[ligne][colonne]. Un vecteur est une colonne : M * v.
 *
 * La classe est immuable : chaque opération retourne une nouvelle matrice.
 */
public final class Matrix3
{
    private static final double EPSILON_SINGULIERE = 1e-12;

    private final double[] m = new double[9];

    /** Matrice identité. */
    public Matrix3()
    {
        m[0] = 1;
        m[4] = 1;
        m[8] = 1;
    }

    /** Valeurs données ligne par ligne. */
    public Matrix3(
        double m00, double m01, double m02,
        double m10, double m11, double m12,
        double m20, double m21, double m22)
    {
        m[0] = m00; m[1] = m01; m[2] = m02;
        m[3] = m10; m[4] = m11; m[5] = m12;
        m[6] = m20; m[7] = m21; m[8] = m22;
    }

    /* ---------- FABRIQUES ---------- */

    public static Matrix3 identite()
    {
        return new Matrix3();
    }

    public static Matrix3 zero()
    {
        return new Matrix3(0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    public static Matrix3 diagonale(double a, double b, double c)
    {
        return new Matrix3(a, 0, 0, 0, b, 0, 0, 0, c);
    }

    /** Matrice dont les colonnes sont les trois vecteurs donnés. */
    public static Matrix3 depuisColonnes(Vecteur3D c0, Vecteur3D c1, Vecteur3D c2)
    {
        return new Matrix3(
            c0.getX(), c1.getX(), c2.getX(),
            c0.getY(), c1.getY(), c2.getY(),
            c0.getZ(), c1.getZ(), c2.getZ()
        );
    }

    /**
     * Produit extérieur a * b^T : la matrice de coefficient (i, j) = a_i * b_j.
     */
    public static Matrix3 produitExterieur(Vecteur3D a, Vecteur3D b)
    {
        return new Matrix3(
            a.getX() * b.getX(), a.getX() * b.getY(), a.getX() * b.getZ(),
            a.getY() * b.getX(), a.getY() * b.getY(), a.getY() * b.getZ(),
            a.getZ() * b.getX(), a.getZ() * b.getY(), a.getZ() * b.getZ()
        );
    }

    /**
     * Matrice antisymétrique [v]x telle que [v]x * u = v x u (produit
     * vectoriel).
     */
    public static Matrix3 antisymetrique(Vecteur3D v)
    {
        return new Matrix3(
            0, -v.getZ(), v.getY(),
            v.getZ(), 0, -v.getX(),
            -v.getY(), v.getX(), 0
        );
    }

    /* ---------- ACCÈS ---------- */

    public double get(int ligne, int colonne)
    {
        if (ligne < 0 || ligne > 2 || colonne < 0 || colonne > 2)
        {
            throw new IndexOutOfBoundsException(
                "Indices de matrice invalides : " + ligne + ", " + colonne
            );
        }

        return m[3 * ligne + colonne];
    }

    public Vecteur3D ligne(int i)
    {
        return new Vecteur3D(get(i, 0), get(i, 1), get(i, 2));
    }

    public Vecteur3D colonne(int j)
    {
        return new Vecteur3D(get(0, j), get(1, j), get(2, j));
    }

    /* ---------- OPÉRATIONS ---------- */

    public Matrix3 plus(Matrix3 autre)
    {
        double[] r = new double[9];

        for (int i = 0; i < 9; i++)
        {
            r[i] = m[i] + autre.m[i];
        }

        return depuisTableau(r);
    }

    public Matrix3 moins(Matrix3 autre)
    {
        double[] r = new double[9];

        for (int i = 0; i < 9; i++)
        {
            r[i] = m[i] - autre.m[i];
        }

        return depuisTableau(r);
    }

    public Matrix3 fois(double s)
    {
        double[] r = new double[9];

        for (int i = 0; i < 9; i++)
        {
            r[i] = m[i] * s;
        }

        return depuisTableau(r);
    }

    /** Produit matriciel this * autre (on applique d'abord autre). */
    public Matrix3 fois(Matrix3 autre)
    {
        double[] r = new double[9];

        for (int i = 0; i < 3; i++)
        {
            for (int j = 0; j < 3; j++)
            {
                double somme = 0;

                for (int k = 0; k < 3; k++)
                {
                    somme += m[3 * i + k] * autre.m[3 * k + j];
                }

                r[3 * i + j] = somme;
            }
        }

        return depuisTableau(r);
    }

    /** Transformation d'un vecteur : this * v. */
    public Vecteur3D fois(Vecteur3D v)
    {
        return new Vecteur3D(
            m[0] * v.getX() + m[1] * v.getY() + m[2] * v.getZ(),
            m[3] * v.getX() + m[4] * v.getY() + m[5] * v.getZ(),
            m[6] * v.getX() + m[7] * v.getY() + m[8] * v.getZ()
        );
    }

    public Matrix3 transposee()
    {
        return new Matrix3(
            m[0], m[3], m[6],
            m[1], m[4], m[7],
            m[2], m[5], m[8]
        );
    }

    public double trace()
    {
        return m[0] + m[4] + m[8];
    }

    public double determinant()
    {
        return m[0] * (m[4] * m[8] - m[5] * m[7])
            - m[1] * (m[3] * m[8] - m[5] * m[6])
            + m[2] * (m[3] * m[7] - m[4] * m[6]);
    }

    /**
     * Inverse par la matrice adjointe : A^-1 = adj(A) / det(A).
     *
     * @throws ArithmeticException si la matrice n'est pas inversible
     */
    public Matrix3 inverse()
    {
        double det = determinant();

        if (Math.abs(det) < EPSILON_SINGULIERE)
        {
            throw new ArithmeticException("Matrice non inversible.");
        }

        double inv = 1.0 / det;

        return new Matrix3(
            (m[4] * m[8] - m[5] * m[7]) * inv,
            (m[2] * m[7] - m[1] * m[8]) * inv,
            (m[1] * m[5] - m[2] * m[4]) * inv,

            (m[5] * m[6] - m[3] * m[8]) * inv,
            (m[0] * m[8] - m[2] * m[6]) * inv,
            (m[2] * m[3] - m[0] * m[5]) * inv,

            (m[3] * m[7] - m[4] * m[6]) * inv,
            (m[1] * m[6] - m[0] * m[7]) * inv,
            (m[0] * m[4] - m[1] * m[3]) * inv
        );
    }

    /**
     * Conjugaison R * this * R^T : exprime dans un autre repère un tenseur
     * donné dans le repère courant (tenseur d'inertie monde = R J R^T).
     */
    public Matrix3 conjuguer(Matrix3 rotation)
    {
        return rotation.fois(this).fois(rotation.transposee());
    }

    /* ---------- TESTS ---------- */

    /** Vrai si M * M^T = I (à epsilon près) : une rotation ou une réflexion. */
    public boolean estOrthogonale(double epsilon)
    {
        return fois(transposee()).egale(identite(), epsilon);
    }

    public boolean egale(Matrix3 autre, double epsilon)
    {
        for (int i = 0; i < 9; i++)
        {
            if (Math.abs(m[i] - autre.m[i]) > epsilon)
            {
                return false;
            }
        }

        return true;
    }

    @Override
    public boolean equals(Object o)
    {
        return o instanceof Matrix3 && java.util.Arrays.equals(m, ((Matrix3) o).m);
    }

    @Override
    public int hashCode()
    {
        return java.util.Arrays.hashCode(m);
    }

    @Override
    public String toString()
    {
        return String.format(
            "[[%s, %s, %s], [%s, %s, %s], [%s, %s, %s]]",
            m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7], m[8]
        );
    }

    private static Matrix3 depuisTableau(double[] r)
    {
        return new Matrix3(
            r[0], r[1], r[2],
            r[3], r[4], r[5],
            r[6], r[7], r[8]
        );
    }
}
