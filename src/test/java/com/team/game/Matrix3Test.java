package com.team.game;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class Matrix3Test
{
    private static final double EPSILON = 1e-9;

    private static final Matrix3 A = new Matrix3(
        1, 2, 3,
        0, 1, 4,
        5, 6, 0
    );

    @Test
    public void testIdentiteParDefaut()
    {
        Matrix3 m = new Matrix3();

        assertEquals(1.0, m.get(0, 0), EPSILON);
        assertEquals(1.0, m.get(1, 1), EPSILON);
        assertEquals(1.0, m.get(2, 2), EPSILON);
        assertEquals(0.0, m.get(0, 1), EPSILON);
        assertEquals(3.0, m.trace(), EPSILON);
    }

    @Test
    public void testIdentiteEstNeutreDuProduit()
    {
        assertTrue(A.fois(Matrix3.identite()).egale(A, EPSILON));
        assertTrue(Matrix3.identite().fois(A).egale(A, EPSILON));
    }

    @Test
    public void testProduitMatriciel()
    {
        Matrix3 b = new Matrix3(
            1, 0, 2,
            0, 1, 0,
            3, 0, 1
        );

        Matrix3 attendu = new Matrix3(
            10, 2, 5,
            12, 1, 4,
            5, 6, 10
        );

        assertTrue(A.fois(b).egale(attendu, EPSILON));
    }

    @Test
    public void testProduitNonCommutatif()
    {
        Matrix3 b = new Matrix3(
            0, 1, 0,
            0, 0, 1,
            1, 0, 0
        );

        assertFalse(A.fois(b).egale(b.fois(A), EPSILON));
    }

    @Test
    public void testTransformationDUnVecteur()
    {
        Vecteur3D v = A.fois(new Vecteur3D(1, 2, 3));

        assertEquals(14.0, v.getX(), EPSILON);
        assertEquals(14.0, v.getY(), EPSILON);
        assertEquals(17.0, v.getZ(), EPSILON);
    }

    @Test
    public void testSommeDifferenceEtScalaire()
    {
        Matrix3 somme = A.plus(A);
        Matrix3 doublee = A.fois(2);

        assertTrue(somme.egale(doublee, EPSILON));
        assertTrue(A.moins(A).egale(Matrix3.zero(), EPSILON));
    }

    @Test
    public void testTransposee()
    {
        Matrix3 t = A.transposee();

        assertEquals(A.get(0, 1), t.get(1, 0), EPSILON);
        assertEquals(A.get(2, 0), t.get(0, 2), EPSILON);
        assertTrue(t.transposee().egale(A, EPSILON));
    }

    @Test
    public void testTransposeeDUnProduit()
    {
        Matrix3 b = new Matrix3(2, 0, 1, 1, 3, 0, 0, 1, 4);

        assertTrue(A.fois(b).transposee()
            .egale(b.transposee().fois(A.transposee()), EPSILON));
    }

    @Test
    public void testDeterminant()
    {
        assertEquals(1.0, A.determinant(), EPSILON);
        assertEquals(24.0, Matrix3.diagonale(2, 3, 4).determinant(), EPSILON);
    }

    @Test
    public void testInverseConnue()
    {
        Matrix3 attendu = new Matrix3(
            -24, 18, 5,
            20, -15, -4,
            -5, 4, 1
        );

        assertTrue(A.inverse().egale(attendu, EPSILON));
    }

    @Test
    public void testProduitParLInverseDonneLIdentite()
    {
        Matrix3 m = new Matrix3(2, -1, 0, 1, 3, 2, 0, 5, -4);

        assertTrue(m.fois(m.inverse()).egale(Matrix3.identite(), 1e-9));
        assertTrue(m.inverse().fois(m).egale(Matrix3.identite(), 1e-9));
    }

    @Test
    public void testMatriceSinguliereNonInversible()
    {
        Matrix3 singuliere = new Matrix3(1, 2, 3, 2, 4, 6, 0, 1, 1);

        assertThrows(ArithmeticException.class, singuliere::inverse);
    }

    @Test
    public void testMatriceAntisymetriqueEstLeProduitVectoriel()
    {
        Vecteur3D v = new Vecteur3D(1, 2, 3);
        Vecteur3D u = new Vecteur3D(-2, 0.5, 4);

        Vecteur3D parMatrice = Matrix3.antisymetrique(v).fois(u);
        Vecteur3D parProduit = v.produitVectoriel(u);

        assertEquals(parProduit.getX(), parMatrice.getX(), EPSILON);
        assertEquals(parProduit.getY(), parMatrice.getY(), EPSILON);
        assertEquals(parProduit.getZ(), parMatrice.getZ(), EPSILON);
    }

    @Test
    public void testProduitExterieur()
    {
        Matrix3 m = Matrix3.produitExterieur(
            new Vecteur3D(1, 2, 3), new Vecteur3D(4, 5, 6)
        );

        assertEquals(4.0, m.get(0, 0), EPSILON);
        assertEquals(10.0, m.get(1, 1), EPSILON);
        assertEquals(18.0, m.get(2, 2), EPSILON);
        assertEquals(15.0, m.get(2, 1), EPSILON);
    }

    @Test
    public void testConjugaisonParUneRotationDeNonanteDegres()
    {
        // Rotation de 90 degrés autour de z : x -> y, y -> -x.
        Matrix3 rotation = Quaternion
            .depuisAxeAngle(new Vecteur3D(0, 0, 1), Math.PI / 2).versMatrix3();

        Matrix3 j = Matrix3.diagonale(1, 2, 3).conjuguer(rotation);

        assertTrue(j.egale(Matrix3.diagonale(2, 1, 3), 1e-9));
    }

    @Test
    public void testRotationEstOrthogonale()
    {
        Matrix3 rotation = Quaternion
            .depuisAxeAngle(new Vecteur3D(1, 2, 3), 0.7).versMatrix3();

        assertTrue(rotation.estOrthogonale(1e-9));
        assertEquals(1.0, rotation.determinant(), 1e-9);
        assertTrue(rotation.inverse().egale(rotation.transposee(), 1e-9));
        assertFalse(A.estOrthogonale(1e-9));
    }

    @Test
    public void testLigneEtColonne()
    {
        assertEquals(5.0, A.ligne(2).getX(), EPSILON);
        assertEquals(6.0, A.colonne(1).getZ(), EPSILON);

        Matrix3 m = Matrix3.depuisColonnes(
            new Vecteur3D(1, 0, 0), new Vecteur3D(0, 2, 0), new Vecteur3D(0, 0, 3)
        );

        assertTrue(m.egale(Matrix3.diagonale(1, 2, 3), EPSILON));
    }

    @Test
    public void testIndicesInvalides()
    {
        assertThrows(IndexOutOfBoundsException.class, () -> A.get(3, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> A.get(0, -1));
    }

    @Test
    public void testImmuabilite()
    {
        Matrix3 copie = new Matrix3(1, 2, 3, 0, 1, 4, 5, 6, 0);

        A.plus(A);
        A.fois(3);
        A.transposee();

        assertEquals(copie, A);
    }
}
