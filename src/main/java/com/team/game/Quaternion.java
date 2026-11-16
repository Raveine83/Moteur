package com.team.game;

/**
 * Quaternion q = [w, (x, y, z)] = w + xi + yj + zk, utilisé pour représenter
 * l'orientation d'un objet dans l'espace.
 *
 * Un quaternion unitaire de rotation d'angle theta autour de l'axe unitaire n
 * vaut [cos(theta/2), sin(theta/2) n]. Un vecteur p est tourné par
 * p' = q p q*.
 *
 * La classe est immuable : chaque opération retourne un nouveau quaternion.
 */
public final class Quaternion
{
    private static final double EPSILON = 1e-12;

    private final double w;
    private final double x;
    private final double y;
    private final double z;

    /** Quaternion identité [1, (0, 0, 0)] : aucune rotation. */
    public Quaternion()
    {
        this(1, 0, 0, 0);
    }

    public Quaternion(double w, double x, double y, double z)
    {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /* ---------- FABRIQUES ---------- */

    public static Quaternion identite()
    {
        return new Quaternion();
    }

    /**
     * Rotation d'angle donné (radians) autour d'un axe. L'axe est normalisé.
     *
     * @throws IllegalArgumentException si l'axe est nul
     */
    public static Quaternion depuisAxeAngle(Vecteur3D axe, double angle)
    {
        if (axe.normeCarre() < EPSILON)
        {
            throw new IllegalArgumentException("L'axe de rotation est nul.");
        }

        Vecteur3D n = axe.copie().normaliser();
        double demi = angle / 2;
        double s = Math.sin(demi);

        return new Quaternion(
            Math.cos(demi), n.getX() * s, n.getY() * s, n.getZ() * s
        );
    }

    /** Quaternion pur [0, v] associé à un vecteur (position, vitesse...). */
    public static Quaternion depuisVecteur(Vecteur3D v)
    {
        return new Quaternion(0, v.getX(), v.getY(), v.getZ());
    }

    /* ---------- ACCÈS ---------- */

    public double getW()
    {
        return w;
    }

    public double getX()
    {
        return x;
    }

    public double getY()
    {
        return y;
    }

    public double getZ()
    {
        return z;
    }

    /** Partie vectorielle (x, y, z). */
    public Vecteur3D partieVectorielle()
    {
        return new Vecteur3D(x, y, z);
    }

    /* ---------- NORME ---------- */

    public double normeCarre()
    {
        return w * w + x * x + y * y + z * z;
    }

    public double norme()
    {
        return Math.sqrt(normeCarre());
    }

    /**
     * Quaternion de norme 1 de même direction. Un quaternion nul retourne
     * l'identité.
     */
    public Quaternion normaliser()
    {
        double n = norme();

        if (n < EPSILON)
        {
            return identite();
        }

        return new Quaternion(w / n, x / n, y / n, z / n);
    }

    /* ---------- OPÉRATIONS ---------- */

    public Quaternion plus(Quaternion q)
    {
        return new Quaternion(w + q.w, x + q.x, y + q.y, z + q.z);
    }

    public Quaternion moins(Quaternion q)
    {
        return new Quaternion(w - q.w, x - q.x, y - q.y, z - q.z);
    }

    public Quaternion fois(double s)
    {
        return new Quaternion(w * s, x * s, y * s, z * s);
    }

    /** -q : représente le même déplacement angulaire que q. */
    public Quaternion negation()
    {
        return new Quaternion(-w, -x, -y, -z);
    }

    /**
     * Conjugué q* = [w, -(x, y, z)]. Pour un quaternion unitaire, c'est
     * aussi l'inverse : la même rotation en sens opposé.
     */
    public Quaternion conjugue()
    {
        return new Quaternion(w, -x, -y, -z);
    }

    /**
     * Inverse q^-1 = q* / |q|^2.
     *
     * @throws ArithmeticException si le quaternion est nul
     */
    public Quaternion inverse()
    {
        double n2 = normeCarre();

        if (n2 < EPSILON)
        {
            throw new ArithmeticException("Quaternion nul non inversible.");
        }

        return conjugue().fois(1.0 / n2);
    }

    /**
     * Produit de Hamilton this * q. Composer deux rotations : this * q
     * applique d'abord q puis this. Non commutatif.
     *
     *   [w1, v1] [w2, v2] = [w1 w2 - v1.v2,  w1 v2 + w2 v1 + v1 x v2]
     */
    public Quaternion multiplier(Quaternion q)
    {
        return new Quaternion(
            w * q.w - x * q.x - y * q.y - z * q.z,
            w * q.x + x * q.w + y * q.z - z * q.y,
            w * q.y - x * q.z + y * q.w + z * q.x,
            w * q.z + x * q.y - y * q.x + z * q.w
        );
    }

    public double produitScalaire(Quaternion q)
    {
        return w * q.w + x * q.x + y * q.y + z * q.z;
    }

    /* ---------- ROTATION ---------- */

    /**
     * Tourne un vecteur : p' = q p q* (q doit être unitaire). Le résultat
     * est la partie vectorielle du quaternion obtenu.
     */
    public Vecteur3D tourner(Vecteur3D v)
    {
        Quaternion resultat =
            multiplier(depuisVecteur(v)).multiplier(conjugue());

        return resultat.partieVectorielle();
    }

    /**
     * Angle de rotation en radians, dans [0, 2 pi] : theta = 2 acos(w).
     */
    public double angle()
    {
        double wBorne = Math.max(-1, Math.min(1, w));

        return 2 * Math.acos(wBorne);
    }

    /**
     * Axe de rotation unitaire. Pour une rotation nulle, l'axe est
     * indéterminé : on retourne (1, 0, 0).
     */
    public Vecteur3D axe()
    {
        Vecteur3D v = partieVectorielle();

        if (v.normeCarre() < EPSILON)
        {
            return new Vecteur3D(1, 0, 0);
        }

        return v.normaliser();
    }

    /**
     * Matrice de rotation 3x3 équivalente (q doit être unitaire) : pour
     * tout vecteur v, versMatrix3().fois(v) = tourner(v).
     */
    public Matrix3 versMatrix3()
    {
        return new Matrix3(
            1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w),
            2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w),
            2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)
        );
    }

    /* ---------- DÉPLACEMENT ANGULAIRE ET INTERPOLATION ---------- */

    /**
     * Déplacement angulaire d tel que d * this = autre, soit
     * d = autre * this^-1.
     */
    public Quaternion difference(Quaternion autre)
    {
        return autre.multiplier(inverse());
    }

    /**
     * Exponentiation : fraction t du déplacement angulaire représenté par
     * ce quaternion (q^t = [cos(t alpha), sin(t alpha) n] avec
     * alpha = acos(w)). Le plus court chemin est toujours utilisé.
     */
    public Quaternion puissance(double t)
    {
        // Quaternion identité (ou presque) : aucune rotation à fractionner.
        if (Math.abs(w) > 1 - EPSILON)
        {
            return identite();
        }

        double alpha = Math.acos(Math.max(-1, Math.min(1, w)));
        double nouvelAlpha = alpha * t;
        double facteur = Math.sin(nouvelAlpha) / Math.sin(alpha);

        return new Quaternion(
            Math.cos(nouvelAlpha), x * facteur, y * facteur, z * facteur
        );
    }

    /**
     * Interpolation sphérique (SLERP) entre deux orientations :
     * slerp(q0, q1, t) = (q1 q0^-1)^t q0. t = 0 donne q0, t = 1 donne q1.
     * On prend le chemin le plus court (q1 est remplacé par -q1 si besoin,
     * car -q représente la même orientation).
     */
    public static Quaternion slerp(Quaternion q0, Quaternion q1, double t)
    {
        Quaternion cible = q0.produitScalaire(q1) < 0 ? q1.negation() : q1;

        return q0.difference(cible).puissance(t).multiplier(q0);
    }

    /**
     * Mise à jour de l'orientation avec une vitesse angulaire constante
     * omega pendant dt (chapitre 8) :
     *
     *   q(t + dt) = q(t) + (1/2) [0, omega] q(t) dt
     *
     * Le résultat est renormalisé pour éviter la dérive due à
     * l'approximation d'Euler.
     */
    public Quaternion integrer(Vecteur3D omega, double dt)
    {
        Quaternion derivee = depuisVecteur(omega).multiplier(this).fois(0.5 * dt);

        return plus(derivee).normaliser();
    }

    /* ---------- TESTS ---------- */

    public boolean egale(Quaternion autre, double epsilon)
    {
        return Math.abs(w - autre.w) <= epsilon
            && Math.abs(x - autre.x) <= epsilon
            && Math.abs(y - autre.y) <= epsilon
            && Math.abs(z - autre.z) <= epsilon;
    }

    /**
     * Vrai si les deux quaternions représentent la même orientation (q et
     * -q sont équivalents).
     */
    public boolean memeOrientation(Quaternion autre, double epsilon)
    {
        return egale(autre, epsilon) || egale(autre.negation(), epsilon);
    }

    @Override
    public boolean equals(Object o)
    {
        if (!(o instanceof Quaternion))
        {
            return false;
        }

        Quaternion q = (Quaternion) o;

        return w == q.w && x == q.x && y == q.y && z == q.z;
    }

    @Override
    public int hashCode()
    {
        return java.util.Objects.hash(w, x, y, z);
    }

    @Override
    public String toString()
    {
        return "[" + w + ", (" + x + ", " + y + ", " + z + ")]";
    }
}
