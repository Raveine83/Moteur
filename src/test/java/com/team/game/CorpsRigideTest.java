package com.team.game;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class CorpsRigideTest
{
    private static final double EPSILON = 1e-6;

    private static final Vecteur3D X = new Vecteur3D(1, 0, 0);
    private static final Vecteur3D Z = new Vecteur3D(0, 0, 1);

    /** Boîte de 1 kg, 1 x 1 x 1 : J = (1/6) I. Sans amortissement. */
    private static CorpsRigide cube()
    {
        CorpsRigide c = new CorpsRigide(
            new Vecteur3D(), 1.0, TenseursInertie.boite(1, 1, 1, 1)
        );
        c.setDamping(1.0);
        c.setDampingAngulaire(1.0);
        return c;
    }

    /** Boîte de 3 kg, 1 x 2 x 3 : trois moments d'inertie différents. */
    private static CorpsRigide boiteIrreguliere()
    {
        CorpsRigide c = new CorpsRigide(
            new Vecteur3D(), 3.0, TenseursInertie.boite(3, 1, 2, 3)
        );
        c.setDamping(1.0);
        c.setDampingAngulaire(1.0);
        return c;
    }

    private static void assertVecteur(double x, double y, double z, Vecteur3D v, double eps)
    {
        assertEquals(x, v.getX(), eps);
        assertEquals(y, v.getY(), eps);
        assertEquals(z, v.getZ(), eps);
    }

    /* ---------- ÉTAT INITIAL ---------- */

    @Test
    public void testEtatInitial()
    {
        CorpsRigide c = cube();

        assertTrue(c.getOrientation().egale(Quaternion.identite(), EPSILON));
        assertTrue(c.getVitesseAngulaire().estNul());
        assertTrue(c.getCoupleAccumule().estNul());
        assertEquals(1.0, c.getMasse(), EPSILON);
    }

    @Test
    public void testLePointDeDepartEstCopie()
    {
        Vecteur3D depart = new Vecteur3D(1, 2, 3);
        CorpsRigide c = new CorpsRigide(depart, 1, Matrix3.identite());

        depart.additionner(new Vecteur3D(10, 0, 0));

        assertVecteur(1, 2, 3, c.getPosition(), EPSILON);
    }

    @Test
    public void testTenseurSinguliereRefuse()
    {
        assertThrows(ArithmeticException.class,
            () -> new CorpsRigide(new Vecteur3D(), 1, Matrix3.zero()));
    }

    /* ---------- FORCES ET COUPLES ---------- */

    @Test
    public void testForceAuCentreDeMasseNeFaitPasTourner()
    {
        CorpsRigide c = new CorpsRigide(
            new Vecteur3D(), 2.0, TenseursInertie.boite(2, 1, 1, 1)
        );
        c.setDamping(1.0);
        c.setDampingAngulaire(1.0);

        c.ajouterForce(new Vecteur3D(10, 0, 0));
        c.integrer(1.0);

        assertVecteur(5, 0, 0, c.getVitesse(), EPSILON);
        assertTrue(c.getVitesseAngulaire().estNul());
        assertTrue(c.getOrientation().egale(Quaternion.identite(), EPSILON));
    }

    @Test
    public void testForceAuCentreDeMasseSurUnPointDeLAxeDeLaForceNeFaitPasTourner()
    {
        CorpsRigide c = cube();

        // Le point (3, 0, 0) est sur la ligne d'action de la force (1, 0, 0).
        c.ajouterForceAuPoint(new Vecteur3D(4, 0, 0), new Vecteur3D(3, 0, 0));

        assertTrue(c.getCoupleAccumule().estNul());
        assertVecteur(4, 0, 0, c.getForceAccumulee(), EPSILON);
    }

    @Test
    public void testForceHorsDuCentreCreeUnCouple()
    {
        CorpsRigide c = cube();

        // (1, 0, 0) x (0, 10, 0) = (0, 0, 10)
        c.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(1, 0, 0));

        assertVecteur(0, 0, 10, c.getCoupleAccumule(), EPSILON);
        assertVecteur(0, 10, 0, c.getForceAccumulee(), EPSILON);
    }

    @Test
    public void testLeCoupleEstMesureParRapportAuCentreDeMasse()
    {
        CorpsRigide c = cube();
        c.setPosition(new Vecteur3D(5, 5, 5));

        c.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(6, 5, 5));

        assertVecteur(0, 0, 10, c.getCoupleAccumule(), EPSILON);
    }

    @Test
    public void testAccelerationAngulaireVautInverseTenseurFoisCouple()
    {
        CorpsRigide c = cube();

        c.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(1, 0, 0));
        c.integrer(0.01);

        // alpha = tau / J = 10 / (1/6) = 60 autour de z ; omega = 0.6.
        assertVecteur(0, 0, 60, c.getAccelerationAngulaireDerniereFrame(), 1e-9);
        assertVecteur(0, 0, 0.6, c.getVitesseAngulaire(), 1e-9);
        // Accélération linéaire : F / m = 10 sur y.
        assertVecteur(0, 0.1, 0, c.getVitesse(), 1e-9);
    }

    @Test
    public void testCouplePurFaitTournerSansDeplacerLeCentre()
    {
        CorpsRigide c = cube();

        c.ajouterCouple(new Vecteur3D(0, 0, 6));
        c.integrer(0.5);

        assertTrue(c.getVitesse().estNul());
        // alpha = 6 / (1/6) = 36 ; omega = 18.
        assertVecteur(0, 0, 18, c.getVitesseAngulaire(), EPSILON);
    }

    @Test
    public void testLeMemeCoupleTourneMoinsUnObjetPlusInerte()
    {
        CorpsRigide leger = new CorpsRigide(
            new Vecteur3D(), 1, TenseursInertie.boite(1, 1, 1, 1));
        CorpsRigide lourd = new CorpsRigide(
            new Vecteur3D(), 10, TenseursInertie.boite(10, 1, 1, 1));

        leger.ajouterCouple(new Vecteur3D(0, 0, 1));
        lourd.ajouterCouple(new Vecteur3D(0, 0, 1));
        leger.integrer(0.1);
        lourd.integrer(0.1);

        assertTrue(leger.getVitesseAngulaire().getZ()
            > 5 * lourd.getVitesseAngulaire().getZ());
    }

    @Test
    public void testAccumulateursVidesApresIntegration()
    {
        CorpsRigide c = cube();

        c.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(1, 0, 0));
        c.integrer(0.01);

        assertTrue(c.getForceAccumulee().estNul());
        assertTrue(c.getCoupleAccumule().estNul());

        double omega = c.getVitesseAngulaire().getZ();
        c.integrer(0.01);

        // Plus de couple : la vitesse angulaire ne change plus.
        assertEquals(omega, c.getVitesseAngulaire().getZ(), 1e-9);
    }

    @Test
    public void testViderAccumulateurVideLesDeux()
    {
        CorpsRigide c = cube();

        c.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(1, 0, 0));
        c.viderAccumulateur();

        assertTrue(c.getForceAccumulee().estNul());
        assertTrue(c.getCoupleAccumule().estNul());
    }

    @Test
    public void testTempsInvalideNeChangeRien()
    {
        CorpsRigide c = cube();

        c.ajouterCouple(new Vecteur3D(0, 0, 6));
        c.integrer(0);
        c.integrer(-1);

        assertTrue(c.getVitesseAngulaire().estNul());
        assertVecteur(0, 0, 6, c.getCoupleAccumule(), EPSILON);
    }

    @Test
    public void testCorpsDeMasseInfinieIgnoreForcesEtCouples()
    {
        CorpsRigide c = cube();
        c.setInverseMasse(0);

        c.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(1, 0, 0));
        c.integrer(1.0);

        assertTrue(c.getVitesse().estNul());
        assertTrue(c.getVitesseAngulaire().estNul());
        assertTrue(c.getCoupleAccumule().estNul());
        assertTrue(c.getForceAccumulee().estNul());
    }

    /* ---------- INTÉGRATION ROTATIONNELLE ---------- */

    @Test
    public void testVitesseAngulaireConstanteSansCouple()
    {
        CorpsRigide c = cube();
        c.setVitesseAngulaire(new Vecteur3D(0, 0, Math.PI / 2));

        for (int i = 0; i < 10000; i++)
        {
            c.integrer(1e-4);
        }

        // 1 s à pi/2 rad/s : 90 degrés autour de z.
        assertVecteur(0, 0, Math.PI / 2, c.getVitesseAngulaire(), 1e-9);
        assertTrue(c.getOrientation().memeOrientation(
            Quaternion.depuisAxeAngle(Z, Math.PI / 2), 1e-3));
    }

    @Test
    public void testUnTourCompletRamenePresqueALOrientationInitiale()
    {
        CorpsRigide c = cube();
        c.setVitesseAngulaire(new Vecteur3D(0, 0, 2 * Math.PI));

        for (int i = 0; i < 10000; i++)
        {
            c.integrer(1e-4);
        }

        assertTrue(c.getOrientation().memeOrientation(Quaternion.identite(), 1e-3));
    }

    @Test
    public void testLOrientationResteUnitaire()
    {
        CorpsRigide c = boiteIrreguliere();
        c.setVitesseAngulaire(new Vecteur3D(3, -2, 5));

        for (int i = 0; i < 5000; i++)
        {
            c.ajouterCouple(new Vecteur3D(0.3, 0.1, -0.2));
            c.integrer(0.005);
        }

        assertEquals(1.0, c.getOrientation().norme(), 1e-9);
        assertTrue(c.getOrientation().versMatrix3().estOrthogonale(1e-9));
    }

    @Test
    public void testAmortissementAngulaire()
    {
        CorpsRigide c = cube();
        c.setDampingAngulaire(0.5);
        c.setVitesseAngulaire(new Vecteur3D(0, 0, 4));

        c.integrer(1.0);

        assertVecteur(0, 0, 2, c.getVitesseAngulaire(), EPSILON);
    }

    @Test
    public void testDampingAngulaireInvalide()
    {
        CorpsRigide c = cube();

        assertThrows(IllegalArgumentException.class, () -> c.setDampingAngulaire(1.5));
        assertThrows(IllegalArgumentException.class, () -> c.setDampingAngulaire(-0.1));
    }

    @Test
    public void testSetVitesseAngulaireCopieLeVecteur()
    {
        CorpsRigide c = cube();
        Vecteur3D omega = new Vecteur3D(0, 0, 1);

        c.setVitesseAngulaire(omega);
        omega.additionner(new Vecteur3D(0, 0, 100));

        assertVecteur(0, 0, 1, c.getVitesseAngulaire(), EPSILON);
    }

    /* ---------- TENSEUR D'INERTIE DANS LE MONDE ---------- */

    @Test
    public void testTenseurMondeSuitLOrientation()
    {
        CorpsRigide c = boiteIrreguliere();
        Matrix3 local = c.getTenseurInertieLocal();

        // Sans rotation : tenseur monde = tenseur local.
        assertTrue(c.getTenseurInertieMonde().egale(local, EPSILON));

        // Rotation de 90 degrés autour de z : Jxx et Jyy sont échangés.
        c.setOrientation(Quaternion.depuisAxeAngle(Z, Math.PI / 2));

        assertEquals(local.get(1, 1), c.getTenseurInertieMonde().get(0, 0), EPSILON);
        assertEquals(local.get(0, 0), c.getTenseurInertieMonde().get(1, 1), EPSILON);
        assertEquals(local.get(2, 2), c.getTenseurInertieMonde().get(2, 2), EPSILON);
    }

    @Test
    public void testInverseDuTenseurMonde()
    {
        CorpsRigide c = boiteIrreguliere();
        c.setOrientation(Quaternion.depuisAxeAngle(new Vecteur3D(1, 2, 3), 0.9));

        Matrix3 produit = c.getTenseurInertieMonde().fois(c.getTenseurInverseMonde());

        assertTrue(produit.egale(Matrix3.identite(), 1e-9));
    }

    @Test
    public void testLeTenseurMondeResteSymetrique()
    {
        CorpsRigide c = boiteIrreguliere();
        c.setOrientation(Quaternion.depuisAxeAngle(new Vecteur3D(1, 2, 3), 0.9));

        assertTrue(c.getTenseurInertieMonde()
            .egale(c.getTenseurInertieMonde().transposee(), 1e-9));
    }

    @Test
    public void testTenseurMondeMisAJourPendantLIntegration()
    {
        CorpsRigide c = boiteIrreguliere();
        c.setVitesseAngulaire(new Vecteur3D(0, 0, Math.PI / 2));

        for (int i = 0; i < 1000; i++)
        {
            c.integrer(1e-3);
        }

        Matrix3 attendu = c.getTenseurInertieLocal()
            .conjuguer(c.getOrientation().versMatrix3());

        assertTrue(c.getTenseurInertieMonde().egale(attendu, 1e-9));
    }

    @Test
    public void testSetTenseurInertieLocalRecalculeLesDonnees()
    {
        CorpsRigide c = cube();

        c.setTenseurInertieLocal(Matrix3.diagonale(2, 2, 2));

        assertTrue(c.getTenseurInverseMonde()
            .egale(Matrix3.diagonale(0.5, 0.5, 0.5), 1e-9));
    }

    /* ---------- CHANGEMENTS DE REPÈRE ---------- */

    @Test
    public void testPointLocalVersMondeEtRetour()
    {
        CorpsRigide c = cube();
        c.setPosition(new Vecteur3D(1, 2, 3));
        c.setOrientation(Quaternion.depuisAxeAngle(new Vecteur3D(1, 1, 0), 0.8));
        Vecteur3D local = new Vecteur3D(0.5, -0.5, 1);

        Vecteur3D monde = c.pointLocalVersMonde(local);
        Vecteur3D retour = c.pointMondeVersLocal(monde);

        assertVecteur(0.5, -0.5, 1, retour, 1e-9);
    }

    @Test
    public void testPointLocalAvecRotationEtTranslation()
    {
        CorpsRigide c = cube();
        c.setPosition(new Vecteur3D(1, 2, 3));
        c.setOrientation(Quaternion.depuisAxeAngle(Z, Math.PI / 2));

        // (1, 0, 0) local -> (0, 1, 0) puis + (1, 2, 3).
        assertVecteur(1, 3, 3, c.pointLocalVersMonde(X), 1e-9);
        // Une direction n'est pas translatée.
        assertVecteur(0, 1, 0, c.directionLocalVersMonde(X), 1e-9);
        assertVecteur(1, 0, 0, c.directionMondeVersLocal(new Vecteur3D(0, 1, 0)), 1e-9);
    }

    @Test
    public void testTransformationMatricielleEstCoherente()
    {
        CorpsRigide c = boiteIrreguliere();
        c.setPosition(new Vecteur3D(4, -1, 2));
        c.setOrientation(Quaternion.depuisAxeAngle(new Vecteur3D(0, 1, 1), 1.4));
        Vecteur3D local = new Vecteur3D(0.3, 0.2, -0.4);

        Vecteur3D parMatrice = c.getTransformation().transformerPoint(local);
        Vecteur3D parMethode = c.pointLocalVersMonde(local);

        assertVecteur(parMethode.getX(), parMethode.getY(), parMethode.getZ(),
            parMatrice, 1e-9);
    }

    @Test
    public void testForceAuPointLocalSuitLOrientation()
    {
        CorpsRigide c = cube();
        c.setOrientation(Quaternion.depuisAxeAngle(Z, Math.PI / 2));

        // Le point local (1, 0, 0) est en (0, 1, 0) dans le monde.
        // (0, 1, 0) x (10, 0, 0) = (0, 0, -10)
        c.ajouterForceAuPointLocal(new Vecteur3D(10, 0, 0), X);

        assertVecteur(0, 0, -10, c.getCoupleAccumule(), 1e-9);
    }

    @Test
    public void testVitesseDUnPoint()
    {
        CorpsRigide c = cube();
        c.setVitesse(new Vecteur3D(1, 0, 0));
        c.setVitesseAngulaire(new Vecteur3D(0, 0, 2));

        // v + omega x r = (1, 0, 0) + (0, 0, 2) x (0, 3, 0) = (1 - 6, 0, 0)
        assertVecteur(-5, 0, 0, c.vitesseDuPoint(new Vecteur3D(0, 3, 0)), EPSILON);
        // Au centre de masse : la vitesse du corps.
        assertVecteur(1, 0, 0, c.vitesseDuPoint(c.getPosition().copie()), EPSILON);
    }

    /* ---------- GRANDEURS PHYSIQUES ---------- */

    @Test
    public void testEnergieCinetique()
    {
        CorpsRigide c = new CorpsRigide(
            new Vecteur3D(), 2.0, Matrix3.diagonale(3, 3, 3)
        );
        c.setVitesse(new Vecteur3D(3, 4, 0));
        c.setVitesseAngulaire(new Vecteur3D(0, 0, 2));

        // 1/2 * 2 * 25 + 1/2 * 3 * 4 = 25 + 6
        assertEquals(31.0, c.energieCinetique(), 1e-9);
    }

    @Test
    public void testMomentCinetique()
    {
        CorpsRigide c = new CorpsRigide(
            new Vecteur3D(), 1.0, Matrix3.diagonale(1, 2, 3)
        );
        c.setVitesseAngulaire(new Vecteur3D(1, 1, 1));

        assertVecteur(1, 2, 3, c.momentCinetique(), 1e-9);
    }

    /* ---------- GYROSCOPE ---------- */

    private static double variationRelativeDuMoment(boolean gyroscopique)
    {
        CorpsRigide c = boiteIrreguliere();
        c.setTermeGyroscopique(gyroscopique);
        c.setVitesseAngulaire(new Vecteur3D(4, 5, 6));
        Vecteur3D depart = c.momentCinetique();

        for (int i = 0; i < 10000; i++)
        {
            c.integrer(1e-4);
        }

        return c.momentCinetique().moins(depart).norme() / depart.norme();
    }

    @Test
    public void testAvecTermeGyroscopiqueLeMomentCinetiqueEstConserve()
    {
        assertTrue(variationRelativeDuMoment(true) < 0.02);
    }

    @Test
    public void testSansTermeGyroscopiqueLeMomentCinetiqueDeriveSurUnObjetIrregulier()
    {
        // Limite connue de alpha = J^-1 couple : voir CorpsRigide.
        assertTrue(variationRelativeDuMoment(false) > 0.2);
    }

    @Test
    public void testLeTermeGyroscopiqueNeChangePasUnObjetIsotrope()
    {
        CorpsRigide avec = new CorpsRigide(
            new Vecteur3D(), 1, TenseursInertie.spherePleine(1, 1));
        CorpsRigide sans = new CorpsRigide(
            new Vecteur3D(), 1, TenseursInertie.spherePleine(1, 1));
        avec.setDamping(1.0);
        sans.setDamping(1.0);
        avec.setDampingAngulaire(1.0);
        sans.setDampingAngulaire(1.0);
        avec.setTermeGyroscopique(true);
        avec.setVitesseAngulaire(new Vecteur3D(3, 4, 5));
        sans.setVitesseAngulaire(new Vecteur3D(3, 4, 5));

        for (int i = 0; i < 1000; i++)
        {
            avec.integrer(1e-3);
            sans.integrer(1e-3);
        }

        assertTrue(avec.getOrientation().egale(sans.getOrientation(), 1e-9));
        assertTrue(avec.isTermeGyroscopique());
        assertFalse(sans.isTermeGyroscopique());
    }

    /* ---------- INTÉGRATION AVEC LES GÉNÉRATEURS ---------- */

    @Test
    public void testGraviteNeFaitPasTournerUnCorps()
    {
        CorpsRigide c = boiteIrreguliere();
        RegistreForces registre = new RegistreForces();
        registre.ajouter(c, new Gravite(new Vecteur3D(0, -10, 0)));

        for (int i = 0; i < 1000; i++)
        {
            registre.mettreAJourForces(1e-3);
            c.integrer(1e-3);
        }

        assertVecteur(0, -10, 0, c.getVitesse(), 1e-6);
        assertTrue(c.getVitesseAngulaire().estNul());
    }

    @Test
    public void testForceAuPointViaLeRegistre()
    {
        CorpsRigide c = cube();
        RegistreForces registre = new RegistreForces();
        registre.ajouter(c, new ForceAuPoint(new Vecteur3D(0, 10, 0), X));

        registre.mettreAJourForces(0.01);

        assertVecteur(0, 0, 10, c.getCoupleAccumule(), EPSILON);
        assertVecteur(0, 10, 0, c.getForceAccumulee(), EPSILON);
    }

    @Test
    public void testForceAuPointSurUneParticuleSimple()
    {
        Particule p = new Particule();
        new ForceAuPoint(new Vecteur3D(1, 2, 3), X).mettreAJourForce(p, 0.01);

        assertVecteur(1, 2, 3, p.getForceAccumulee(), EPSILON);
    }

    @Test
    public void testLeCentreDeMasseSuitUneParaboleMemeEnTournant()
    {
        // Tir : poussée de 0,1 s hors du centre, puis vol libre sous gravité.
        double g = 10;
        double dt = 1e-4;
        CorpsRigide boite = new CorpsRigide(
            new Vecteur3D(0, 0, 0), 2.0, TenseursInertie.boite(2, 1, 1, 2));
        boite.setDamping(1.0);
        boite.setDampingAngulaire(1.0);
        Gravite gravite = new Gravite(new Vecteur3D(0, -g, 0));

        // Poussée : F = (20, 40, 0) sur le coin (0.5, 0.5, 1) pendant 0,1 s.
        for (int i = 0; i < 1000; i++)
        {
            gravite.mettreAJourForce(boite, dt);
            boite.ajouterForceAuPointLocal(
                new Vecteur3D(20, 40, 0), new Vecteur3D(0.5, 0.5, 1));
            boite.integrer(dt);
        }

        Vecteur3D v0 = boite.getVitesse().copie();
        Vecteur3D p0 = boite.getPosition().copie();
        Vecteur3D omega0 = boite.getVitesseAngulaire().copie();

        // La boîte tourne vraiment.
        assertTrue(omega0.norme() > 0.1);

        // Vol libre pendant 1 s.
        for (int i = 0; i < 10000; i++)
        {
            gravite.mettreAJourForce(boite, dt);
            boite.integrer(dt);
        }

        // Trajectoire du centre de masse : p0 + v0 t - 1/2 g t^2.
        assertEquals(p0.getX() + v0.getX(), boite.getPosition().getX(), 0.01);
        assertEquals(p0.getY() + v0.getY() - 0.5 * g, boite.getPosition().getY(), 0.01);
        // Vitesse angulaire constante (aucun couple, pas d'amortissement).
        assertVecteur(omega0.getX(), omega0.getY(), omega0.getZ(),
            boite.getVitesseAngulaire(), 1e-9);
    }

    @Test
    public void testLeDeplacementLineaireNeDependPasDuPointDApplication()
    {
        CorpsRigide centre = cube();
        CorpsRigide decale = cube();

        centre.ajouterForce(new Vecteur3D(0, 10, 0));
        decale.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(1, 0, 0));
        centre.integrer(0.1);
        decale.integrer(0.1);

        assertVecteur(
            centre.getVitesse().getX(), centre.getVitesse().getY(),
            centre.getVitesse().getZ(), decale.getVitesse(), 1e-9);
    }

    @Test
    public void testPlusLeBrasDeLevierEstGrandPlusOnTourne()
    {
        CorpsRigide proche = cube();
        CorpsRigide loin = cube();

        proche.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(0.1, 0, 0));
        loin.ajouterForceAuPoint(new Vecteur3D(0, 10, 0), new Vecteur3D(0.5, 0, 0));
        proche.integrer(0.1);
        loin.integrer(0.1);

        assertEquals(5 * proche.getVitesseAngulaire().getZ(),
            loin.getVitesseAngulaire().getZ(), 1e-9);
    }
}
