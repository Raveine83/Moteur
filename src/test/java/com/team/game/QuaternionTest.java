package com.team.game;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class QuaternionTest
{
    private static final double EPSILON = 1e-9;

    private static final Vecteur3D X = new Vecteur3D(1, 0, 0);
    private static final Vecteur3D Y = new Vecteur3D(0, 1, 0);
    private static final Vecteur3D Z = new Vecteur3D(0, 0, 1);

    private static void assertVecteur(double x, double y, double z, Vecteur3D v)
    {
        assertEquals(x, v.getX(), 1e-9);
        assertEquals(y, v.getY(), 1e-9);
        assertEquals(z, v.getZ(), 1e-9);
    }

    @Test
    public void testIdentiteNeTournePas()
    {
        assertVecteur(1, 2, 3, Quaternion.identite().tourner(new Vecteur3D(1, 2, 3)));
    }

    @Test
    public void testRotationDe90DegresAutourDeZ()
    {
        Quaternion q = Quaternion.depuisAxeAngle(Z, Math.PI / 2);

        assertVecteur(0, 1, 0, q.tourner(X));
        assertVecteur(-1, 0, 0, q.tourner(Y));
        assertVecteur(0, 0, 1, q.tourner(Z));
    }

    @Test
    public void testRotationDe180DegresAutourDeX()
    {
        Quaternion q = Quaternion.depuisAxeAngle(X, Math.PI);

        assertVecteur(1, 0, 0, q.tourner(X));
        assertVecteur(0, -1, 0, q.tourner(Y));
        assertVecteur(0, 0, -1, q.tourner(Z));
    }

    @Test
    public void testFormeAxeAngle()
    {
        Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(0, 0, 5), Math.PI / 3);

        // [cos(theta/2), sin(theta/2) n] avec n normalisé.
        assertEquals(Math.cos(Math.PI / 6), q.getW(), EPSILON);
        assertEquals(Math.sin(Math.PI / 6), q.getZ(), EPSILON);
        assertEquals(1.0, q.norme(), EPSILON);
    }

    @Test
    public void testAxeNulRefuse()
    {
        assertThrows(IllegalArgumentException.class,
            () -> Quaternion.depuisAxeAngle(new Vecteur3D(), 1));
    }

    @Test
    public void testRotationConserveLaNorme()
    {
        Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(1, 2, 3), 1.3);
        Vecteur3D v = new Vecteur3D(4, -2, 7);

        assertEquals(v.norme(), q.tourner(v).norme(), 1e-9);
    }

    @Test
    public void testNormeEtNormalisation()
    {
        Quaternion q = new Quaternion(1, 2, 3, 4);

        assertEquals(30.0, q.normeCarre(), EPSILON);
        assertEquals(Math.sqrt(30), q.norme(), EPSILON);
        assertEquals(1.0, q.normaliser().norme(), EPSILON);
        assertTrue(new Quaternion(0, 0, 0, 0).normaliser().egale(Quaternion.identite(), EPSILON));
    }

    @Test
    public void testConjugueEtInverseDUnQuaternionUnitaire()
    {
        Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(1, 1, 1), 0.9);

        assertTrue(q.conjugue().egale(q.inverse(), EPSILON));
        assertTrue(q.multiplier(q.inverse()).egale(Quaternion.identite(), EPSILON));
        assertTrue(q.inverse().multiplier(q).egale(Quaternion.identite(), EPSILON));
    }

    @Test
    public void testInverseDUnQuaternionNonUnitaire()
    {
        Quaternion q = new Quaternion(2, 1, -1, 3);

        assertTrue(q.multiplier(q.inverse()).egale(Quaternion.identite(), EPSILON));
    }

    @Test
    public void testInverseDuQuaternionNulImpossible()
    {
        assertThrows(ArithmeticException.class,
            () -> new Quaternion(0, 0, 0, 0).inverse());
    }

    @Test
    public void testConjuguerInverseLaRotation()
    {
        Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(1, -1, 2), 1.1);
        Vecteur3D v = new Vecteur3D(1, 2, 3);

        Vecteur3D retour = q.conjugue().tourner(q.tourner(v));

        assertVecteur(1, 2, 3, retour);
    }

    @Test
    public void testProduitDeHamilton()
    {
        // i * j = k, j * k = i, k * i = j, i * i = -1.
        Quaternion i = new Quaternion(0, 1, 0, 0);
        Quaternion j = new Quaternion(0, 0, 1, 0);
        Quaternion k = new Quaternion(0, 0, 0, 1);

        assertTrue(i.multiplier(j).egale(k, EPSILON));
        assertTrue(j.multiplier(k).egale(i, EPSILON));
        assertTrue(k.multiplier(i).egale(j, EPSILON));
        assertTrue(j.multiplier(i).egale(k.negation(), EPSILON));
        assertTrue(i.multiplier(i).egale(new Quaternion(-1, 0, 0, 0), EPSILON));
    }

    @Test
    public void testProduitNonCommutatif()
    {
        Quaternion a = Quaternion.depuisAxeAngle(X, Math.PI / 2);
        Quaternion b = Quaternion.depuisAxeAngle(Y, Math.PI / 2);

        assertFalse(a.multiplier(b).egale(b.multiplier(a), EPSILON));
    }

    @Test
    public void testProduitAssociatif()
    {
        Quaternion a = Quaternion.depuisAxeAngle(X, 0.4);
        Quaternion b = Quaternion.depuisAxeAngle(Y, 1.0);
        Quaternion c = Quaternion.depuisAxeAngle(Z, -0.7);

        assertTrue(a.multiplier(b).multiplier(c)
            .egale(a.multiplier(b.multiplier(c)), EPSILON));
    }

    @Test
    public void testProduitDeDeuxRotationsEstUneRotation()
    {
        Quaternion a = Quaternion.depuisAxeAngle(X, 0.4);
        Quaternion b = Quaternion.depuisAxeAngle(Y, 1.0);

        assertEquals(1.0, a.multiplier(b).norme(), EPSILON);
    }

    @Test
    public void testCompositionDeRotations()
    {
        Quaternion autourDeX = Quaternion.depuisAxeAngle(X, Math.PI / 2);
        Quaternion autourDeZ = Quaternion.depuisAxeAngle(Z, Math.PI / 2);
        Vecteur3D v = new Vecteur3D(0, 1, 0);

        // this * q applique d'abord q puis this.
        Vecteur3D composee = autourDeZ.multiplier(autourDeX).tourner(v);
        Vecteur3D successive = autourDeZ.tourner(autourDeX.tourner(v));

        assertVecteur(successive.getX(), successive.getY(), successive.getZ(), composee);
        // Y -> (autour de X) Z -> (autour de Z) Z.
        assertVecteur(0, 0, 1, composee);
    }

    @Test
    public void testQuaternionEtOpposeRepresententLaMemeRotation()
    {
        Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(1, 2, 3), 1.0);
        Vecteur3D v = new Vecteur3D(1, -1, 2);

        Vecteur3D a = q.tourner(v);
        Vecteur3D b = q.negation().tourner(v);

        assertVecteur(a.getX(), a.getY(), a.getZ(), b);
        assertTrue(q.memeOrientation(q.negation(), EPSILON));
        assertFalse(q.egale(q.negation(), EPSILON));
    }

    @Test
    public void testMatriceEquivalenteALaRotation()
    {
        Quaternion[] quaternions = {
            Quaternion.depuisAxeAngle(X, 0.5),
            Quaternion.depuisAxeAngle(Y, -1.2),
            Quaternion.depuisAxeAngle(new Vecteur3D(1, 2, 3), 2.0),
            Quaternion.depuisAxeAngle(new Vecteur3D(-3, 0.5, 1), 4.0)
        };
        Vecteur3D v = new Vecteur3D(0.7, -1.3, 2.1);

        for (Quaternion q : quaternions)
        {
            Vecteur3D parMatrice = q.versMatrix3().fois(v);
            Vecteur3D parQuaternion = q.tourner(v);

            assertVecteur(
                parQuaternion.getX(), parQuaternion.getY(), parQuaternion.getZ(),
                parMatrice
            );
            assertTrue(q.versMatrix3().estOrthogonale(1e-9));
            assertEquals(1.0, q.versMatrix3().determinant(), 1e-9);
        }
    }

    @Test
    public void testMatriceDeLIdentite()
    {
        assertTrue(Quaternion.identite().versMatrix3().egale(Matrix3.identite(), EPSILON));
    }

    @Test
    public void testAngleEtAxe()
    {
        Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(0, 3, 0), 1.0);

        assertEquals(1.0, q.angle(), EPSILON);
        assertVecteur(0, 1, 0, q.axe());
        assertVecteur(1, 0, 0, Quaternion.identite().axe());
        assertEquals(0.0, Quaternion.identite().angle(), EPSILON);
    }

    @Test
    public void testDifferenceEntreDeuxOrientations()
    {
        Quaternion q1 = Quaternion.depuisAxeAngle(X, 0.3);
        Quaternion q2 = Quaternion.depuisAxeAngle(Y, 1.1);

        Quaternion d = q1.difference(q2);

        // d * q1 = q2
        assertTrue(d.multiplier(q1).egale(q2, EPSILON));
    }

    @Test
    public void testProduitScalaire()
    {
        Quaternion a = new Quaternion(1, 2, 3, 4);
        Quaternion b = new Quaternion(2, 0, -1, 1);

        assertEquals(3.0, a.produitScalaire(b), EPSILON);
        // Deux orientations identiques : produit scalaire 1.
        assertEquals(1.0, Quaternion.identite().produitScalaire(Quaternion.identite()), EPSILON);
    }

    @Test
    public void testExponentiationMoitieDeRotation()
    {
        Quaternion q = Quaternion.depuisAxeAngle(Z, Math.PI / 2);

        Quaternion moitie = q.puissance(0.5);

        assertEquals(Math.PI / 4, moitie.angle(), EPSILON);
        assertVecteur(0, 0, 1, moitie.axe());
        assertTrue(q.puissance(1).egale(q, EPSILON));
        assertTrue(q.puissance(0).egale(Quaternion.identite(), EPSILON));
        assertTrue(Quaternion.identite().puissance(3).egale(Quaternion.identite(), EPSILON));
    }

    @Test
    public void testSlerpAuxExtremites()
    {
        Quaternion q0 = Quaternion.depuisAxeAngle(X, 0.2);
        Quaternion q1 = Quaternion.depuisAxeAngle(Y, 1.4);

        assertTrue(Quaternion.slerp(q0, q1, 0).egale(q0, EPSILON));
        assertTrue(Quaternion.slerp(q0, q1, 1).egale(q1, EPSILON));
    }

    @Test
    public void testSlerpAuMilieuDUneRotationAutourDUnMemeAxe()
    {
        Quaternion q0 = Quaternion.depuisAxeAngle(Z, 0.0);
        Quaternion q1 = Quaternion.depuisAxeAngle(Z, Math.PI / 2);

        Quaternion milieu = Quaternion.slerp(q0, q1, 0.5);

        assertTrue(milieu.egale(Quaternion.depuisAxeAngle(Z, Math.PI / 4), EPSILON));
    }

    @Test
    public void testSlerpPrendLeCheminLePlusCourt()
    {
        Quaternion q0 = Quaternion.depuisAxeAngle(Z, 0.1);
        // 0,1 rad et 2 pi - 0,1 rad (= -0,1 rad) : même orientation à -0.1 près.
        Quaternion q1 = Quaternion.depuisAxeAngle(Z, 2 * Math.PI - 0.1);

        Quaternion milieu = Quaternion.slerp(q0, q1, 0.5);

        // Le chemin court passe par l'angle 0, pas par pi.
        assertTrue(milieu.memeOrientation(Quaternion.identite(), 1e-9));
    }

    @Test
    public void testIntegrationAvecVitesseAngulaireConstante()
    {
        // 1 s à pi/2 rad/s autour de z : rotation de 90 degrés.
        Quaternion q = Quaternion.identite();
        Vecteur3D omega = new Vecteur3D(0, 0, Math.PI / 2);
        double dt = 1e-4;

        for (int i = 0; i < 10000; i++)
        {
            q = q.integrer(omega, dt);
        }

        assertTrue(q.memeOrientation(Quaternion.depuisAxeAngle(Z, Math.PI / 2), 1e-3));
        assertEquals(1.0, q.norme(), 1e-12);
    }

    @Test
    public void testIntegrationRenormalise()
    {
        Quaternion q = Quaternion.identite();

        for (int i = 0; i < 1000; i++)
        {
            q = q.integrer(new Vecteur3D(5, -3, 8), 0.01);
        }

        assertEquals(1.0, q.norme(), 1e-12);
    }

    @Test
    public void testIntegrationSansRotationNeChangeRien()
    {
        Quaternion q = Quaternion.depuisAxeAngle(X, 0.8);

        assertTrue(q.integrer(new Vecteur3D(), 0.1).egale(q, EPSILON));
    }

    @Test
    public void testPremierOrdreDeLIntegration()
    {
        // q' = q + 1/2 [0, omega] q dt, avant renormalisation.
        Quaternion q = Quaternion.identite();
        Quaternion apres = q.integrer(new Vecteur3D(0, 0, 2), 0.1);

        // q + 1/2 [0, (0,0,2)] * 0.1 = [1, (0, 0, 0.1)] normalisé.
        assertTrue(apres.egale(new Quaternion(1, 0, 0, 0.1).normaliser(), EPSILON));
    }

    @Test
    public void testSommeDifferenceEtScalaire()
    {
        Quaternion a = new Quaternion(1, 2, 3, 4);
        Quaternion b = new Quaternion(4, 3, 2, 1);

        assertTrue(a.plus(b).egale(new Quaternion(5, 5, 5, 5), EPSILON));
        assertTrue(a.moins(b).egale(new Quaternion(-3, -1, 1, 3), EPSILON));
        assertTrue(a.fois(2).egale(new Quaternion(2, 4, 6, 8), EPSILON));
    }

    @Test
    public void testQuaternionPurDUnVecteur()
    {
        Quaternion q = Quaternion.depuisVecteur(new Vecteur3D(1, 2, 3));

        assertEquals(0.0, q.getW(), EPSILON);
        assertVecteur(1, 2, 3, q.partieVectorielle());
    }
}
