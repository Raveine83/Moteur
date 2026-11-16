package com.team.game;

/**
 * Corps rigide : une particule (position, vitesse, masse) à laquelle on
 * ajoute une orientation et une vitesse angulaire.
 *
 * Comme CorpsRigide hérite de Particule, il fonctionne avec les générateurs
 * de forces existants (Gravite, ressorts...) : ces forces s'appliquent au
 * centre de masse et ne créent donc aucun couple. Pour appliquer une force
 * ailleurs que sur le centre de masse, on utilise ajouterForceAuPoint, qui
 * ajoute la force ET le couple correspondant :
 *
 *   couple = (point - centre de masse) x force
 *
 * Le principe de d'Alembert vaut pour le couple comme pour la force : on
 * additionne les couples de chaque force pendant la frame (accumulateur),
 * puis integrer(dt) les consomme.
 *
 * Intégrateur de chaque frame (Euler explicite, comme Particule) :
 *
 *   position      += vitesse * dt
 *   orientation    = orientation + 1/2 [0, omega] orientation dt  (normalisée)
 *   vitesse       += (acceleration + F / m) * dt
 *   omega         += J_monde^-1 * couple * dt
 *   vitesse       *= damping ^ dt          omega *= dampingAngulaire ^ dt
 *
 * Le tenseur d'inertie dans le monde est mis à jour avec la matrice
 * d'orientation R : J_monde^-1 = R J_local^-1 R^T.
 *
 * Unités : SI ou pixels. Les angles sont
 * en radians, les vitesses angulaires en rad/s.
 */
public class CorpsRigide extends Particule
{
    private Quaternion orientation = Quaternion.identite();
    private Vecteur3D vitesseAngulaire = new Vecteur3D();
    private Vecteur3D coupleAccumule = new Vecteur3D();
    private Vecteur3D accelerationAngulaireDerniereFrame = new Vecteur3D();

    private Matrix3 tenseurLocal;
    private Matrix3 tenseurInverseLocal;
    private Matrix3 tenseurMonde;
    private Matrix3 tenseurInverseMonde;

    private double dampingAngulaire = 0.999;
    private boolean termeGyroscopique = false;

    /**
     * @param position position du centre de masse
     * @param masse masse strictement positive
     * @param tenseurInertie tenseur d'inertie dans le repère de l'objet
     *                       (voir TenseursInertie), inversible
     */
    public CorpsRigide(Vecteur3D position, double masse, Matrix3 tenseurInertie)
    {
        super(position.copie(), new Vecteur3D(), new Vecteur3D(), masse, 0.999);
        setTenseurInertieLocal(tenseurInertie);
    }

    /* ---------- FORCES ET COUPLES ---------- */

    /**
     * Applique une force en un point donné en coordonnées monde. Ajoute la
     * force (effet linéaire) et le couple (point - centre de masse) x force
     * (effet de rotation).
     */
    public void ajouterForceAuPoint(Vecteur3D force, Vecteur3D pointMonde)
    {
        ajouterForce(force);
        ajouterCouple(pointMonde.moins(getPosition()).produitVectoriel(force));
    }

    /**
     * Applique une force (exprimée dans le monde) en un point exprimé dans
     * le repère de l'objet, par exemple un coin d'une boîte.
     */
    public void ajouterForceAuPointLocal(Vecteur3D force, Vecteur3D pointLocal)
    {
        ajouterForceAuPoint(force, pointLocalVersMonde(pointLocal));
    }

    /** Ajoute un couple pur (sans force) à l'accumulateur. */
    public void ajouterCouple(Vecteur3D couple)
    {
        coupleAccumule.additionner(couple);
    }

    /** Vide l'accumulateur de forces ET celui de couples. */
    @Override
    public void viderAccumulateur()
    {
        super.viderAccumulateur();
        coupleAccumule = new Vecteur3D();
    }

    /* ---------- INTÉGRATION ---------- */

    /**
     * Met à jour la position, l'orientation, la vitesse et la vitesse
     * angulaire, puis vide les accumulateurs.
     *
     * @param temps durée de la frame en secondes
     */
    @Override
    public void integrer(double temps)
    {
        if (temps <= 0)
        {
            return;
        }

        // Corps de masse infinie : immobile, on ignore forces et couples.
        if (getInverseMasse() <= 0)
        {
            viderAccumulateur();
            return;
        }

        // Accélération linéaire : a = a_constante + F / m.
        Vecteur3D accelerationLineaire = getAcceleration().copie().additionner(
            getForceAccumulee().fois(getInverseMasse())
        );
        setAccelerationDerniereFrame(accelerationLineaire.copie());

        // Accélération angulaire : alpha = J^-1 (couple [- omega x J omega]).
        Vecteur3D couple = coupleAccumule.copie();

        if (termeGyroscopique)
        {
            couple.soustraire(
                vitesseAngulaire.produitVectoriel(tenseurMonde.fois(vitesseAngulaire))
            );
        }

        accelerationAngulaireDerniereFrame = tenseurInverseMonde.fois(couple);

        // Position et orientation avec les vitesses du début de frame.
        getPosition().additionner(getVitesse().fois(temps));
        orientation = orientation.integrer(vitesseAngulaire, temps);

        // Vitesses.
        getVitesse().additionner(accelerationLineaire.fois(temps));
        vitesseAngulaire.additionner(accelerationAngulaireDerniereFrame.fois(temps));

        // Amortissements (indépendants du nombre d'images par seconde).
        getVitesse().multiplierParUnScalaire(Math.pow(getDamping(), temps));
        vitesseAngulaire.multiplierParUnScalaire(Math.pow(dampingAngulaire, temps));

        mettreAJourDonneesDerivees();
        viderAccumulateur();
    }

    /* ---------- CHANGEMENTS DE REPÈRE ---------- */

    /**
     * Transformation objet -> monde : tourne par l'orientation puis
     * translate au centre de masse. Recalculée à chaque appel pour rester
     * cohérente avec la position courante.
     */
    public Matrix4 getTransformation()
    {
        return Matrix4.depuisOrientationEtPosition(orientation, getPosition());
    }

    /** Point exprimé dans le repère de l'objet -> coordonnées monde. */
    public Vecteur3D pointLocalVersMonde(Vecteur3D pointLocal)
    {
        return orientation.tourner(pointLocal).additionner(getPosition());
    }

    /** Point exprimé dans le monde -> repère de l'objet. */
    public Vecteur3D pointMondeVersLocal(Vecteur3D pointMonde)
    {
        return orientation.conjugue().tourner(pointMonde.moins(getPosition()));
    }

    /** Direction (sans translation) de l'objet vers le monde. */
    public Vecteur3D directionLocalVersMonde(Vecteur3D direction)
    {
        return orientation.tourner(direction);
    }

    /** Direction du monde vers le repère de l'objet. */
    public Vecteur3D directionMondeVersLocal(Vecteur3D direction)
    {
        return orientation.conjugue().tourner(direction);
    }

    /**
     * Vitesse linéaire d'un point du corps, donné en coordonnées monde :
     * v_point = v + omega x (point - centre de masse).
     */
    public Vecteur3D vitesseDuPoint(Vecteur3D pointMonde)
    {
        return getVitesse().copie().additionner(
            vitesseAngulaire.produitVectoriel(pointMonde.moins(getPosition()))
        );
    }

    /* ---------- GRANDEURS PHYSIQUES ---------- */

    /** Moment cinétique L = J_monde omega. */
    public Vecteur3D momentCinetique()
    {
        return tenseurMonde.fois(vitesseAngulaire);
    }

    /** Énergie cinétique : 1/2 m v^2 + 1/2 omega . (J_monde omega). */
    public double energieCinetique()
    {
        double lineaire = 0.5 * getMasse() * getVitesse().normeCarre();
        double rotation = 0.5 * vitesseAngulaire.produitScalaire(momentCinetique());

        return lineaire + rotation;
    }

    /* ---------- ACCESSEURS ---------- */

    public Quaternion getOrientation()
    {
        return orientation;
    }

    /** L'orientation est normalisée. */
    public void setOrientation(Quaternion orientation)
    {
        this.orientation = orientation.normaliser();
        mettreAJourDonneesDerivees();
    }

    /** Vecteur vitesse angulaire (rad/s), modifiable comme getVitesse(). */
    public Vecteur3D getVitesseAngulaire()
    {
        return vitesseAngulaire;
    }

    public void setVitesseAngulaire(Vecteur3D omega)
    {
        this.vitesseAngulaire = omega.copie();
    }

    public Vecteur3D getAccelerationAngulaireDerniereFrame()
    {
        return accelerationAngulaireDerniereFrame;
    }

    public Vecteur3D getCoupleAccumule()
    {
        return coupleAccumule;
    }

    public Matrix3 getTenseurInertieLocal()
    {
        return tenseurLocal;
    }

    public Matrix3 getTenseurInertieMonde()
    {
        return tenseurMonde;
    }

    public Matrix3 getTenseurInverseMonde()
    {
        return tenseurInverseMonde;
    }

    /**
     * @throws ArithmeticException si le tenseur n'est pas inversible
     */
    public void setTenseurInertieLocal(Matrix3 tenseurInertie)
    {
        this.tenseurInverseLocal = tenseurInertie.inverse();
        this.tenseurLocal = tenseurInertie;
        mettreAJourDonneesDerivees();
    }

    public double getDampingAngulaire()
    {
        return dampingAngulaire;
    }

    public void setDampingAngulaire(double damping)
    {
        if (damping < 0 || damping > 1)
        {
            throw new IllegalArgumentException(
                "Le damping angulaire doit être compris entre 0 et 1."
            );
        }

        this.dampingAngulaire = damping;
    }

    public boolean isTermeGyroscopique()
    {
        return termeGyroscopique;
    }

    /**
     * Active le terme gyroscopique -omega x (J omega) dans l'équation de
     * rotation. Désactivé par défaut : alpha = J^-1 couple, comme dans le
     * cours. Sans ce terme, un objet non sphérique sans couple garde une
     * vitesse angulaire constante au lieu d'un moment cinétique constant
     * (voir les tests). Activé, c'est l'équation d'Euler des corps rigides.
     */
    public void setTermeGyroscopique(boolean actif)
    {
        this.termeGyroscopique = actif;
    }

    /* ---------- DONNÉES DÉRIVÉES ---------- */

    /**
     * Tenseurs d'inertie dans le monde : J = R J_local R^T et
     * J^-1 = R J_local^-1 R^T, avec R la matrice de l'orientation.
     */
    private void mettreAJourDonneesDerivees()
    {
        Matrix3 rotation = orientation.versMatrix3();

        tenseurMonde = tenseurLocal.conjuguer(rotation);
        tenseurInverseMonde = tenseurInverseLocal.conjuguer(rotation);
    }
}
