package com.team.game;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class TenseursInertieTest
{
    private static final double EPSILON = 1e-9;

    @Test
    public void testBoite()
    {
        // m = 12, 1 x 2 x 3 : Jxx = h^2 + d^2 = 13, Jyy = 10, Jzz = 5.
        Matrix3 j = TenseursInertie.boite(12, 1, 2, 3);

        assertTrue(j.egale(Matrix3.diagonale(13, 10, 5), EPSILON));
    }

    @Test
    public void testCubeEstIsotrope()
    {
        Matrix3 j = TenseursInertie.boite(6, 2, 2, 2);

        // m/12 (4 + 4) = 4
        assertTrue(j.egale(Matrix3.diagonale(4, 4, 4), EPSILON));
    }

    @Test
    public void testSpherePleine()
    {
        Matrix3 j = TenseursInertie.spherePleine(5, 2);

        // 2/5 * 5 * 4 = 8
        assertTrue(j.egale(Matrix3.diagonale(8, 8, 8), EPSILON));
    }

    @Test
    public void testSphereCreuse()
    {
        Matrix3 j = TenseursInertie.sphereCreuse(3, 2);

        // 2/3 * 3 * 4 = 8
        assertTrue(j.egale(Matrix3.diagonale(8, 8, 8), EPSILON));
        // Plus de matière loin de l'axe : plus d'inertie que la sphère pleine.
        assertTrue(j.get(0, 0) > TenseursInertie.spherePleine(3, 2).get(0, 0));
    }

    @Test
    public void testCylindre()
    {
        // m = 12, r = 1, h = 2 : axe y : 1/2 * 12 * 1 = 6 ; autres : 12 (3 + 4) / 12 = 7
        Matrix3 j = TenseursInertie.cylindre(12, 1, 2);

        assertTrue(j.egale(Matrix3.diagonale(7, 6, 7), EPSILON));
    }

    @Test
    public void testMassePonctuelle()
    {
        // m = 2 en (1, 0, 0) : J = 2 (1 I - e_x e_x^T) = diag(0, 2, 2)
        Matrix3 j = TenseursInertie.massePonctuelle(2, new Vecteur3D(1, 0, 0));

        assertTrue(j.egale(Matrix3.diagonale(0, 2, 2), EPSILON));
    }

    @Test
    public void testMassePonctuelleEnDiagonale()
    {
        Matrix3 j = TenseursInertie.massePonctuelle(1, new Vecteur3D(1, 1, 0));

        // |r|^2 = 2 : Jxx = 2 - 1 = 1, Jyy = 1, Jzz = 2, Jxy = -1.
        assertEquals(1.0, j.get(0, 0), EPSILON);
        assertEquals(1.0, j.get(1, 1), EPSILON);
        assertEquals(2.0, j.get(2, 2), EPSILON);
        assertEquals(-1.0, j.get(0, 1), EPSILON);
        // Un tenseur d'inertie est symétrique.
        assertTrue(j.egale(j.transposee(), EPSILON));
    }

    @Test
    public void testObjetComposeEstLaSommeDesElements()
    {
        // Deux masses de 1 en (+-1, 0, 0) : J = diag(0, 2, 2).
        Matrix3 j = TenseursInertie.massePonctuelle(1, new Vecteur3D(1, 0, 0))
            .plus(TenseursInertie.massePonctuelle(1, new Vecteur3D(-1, 0, 0)));

        assertTrue(j.egale(Matrix3.diagonale(0, 2, 2), EPSILON));
    }

    @Test
    public void testAxesParalleles()
    {
        // Sphère pleine m = 5, r = 2 (J = 8) tournant autour d'un point
        // décalé de 3 sur x : J' = 8 + 5 * 9 sur y et z.
        Matrix3 j = TenseursInertie.axesParalleles(
            TenseursInertie.spherePleine(5, 2), 5, new Vecteur3D(3, 0, 0)
        );

        assertTrue(j.egale(Matrix3.diagonale(8, 53, 53), EPSILON));
    }

    @Test
    public void testTenseursSontInversibles()
    {
        assertDoesNotThrow(() -> TenseursInertie.boite(1, 1, 2, 3).inverse());
        assertDoesNotThrow(() -> TenseursInertie.cylindre(1, 1, 2).inverse());
        assertDoesNotThrow(() -> TenseursInertie.spherePleine(1, 1).inverse());
    }

    @Test
    public void testParametresInvalides()
    {
        assertThrows(IllegalArgumentException.class,
            () -> TenseursInertie.boite(0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class,
            () -> TenseursInertie.boite(1, -1, 1, 1));
        assertThrows(IllegalArgumentException.class,
            () -> TenseursInertie.spherePleine(1, 0));
        assertThrows(IllegalArgumentException.class,
            () -> TenseursInertie.cylindre(1, 1, 0));
        assertThrows(IllegalArgumentException.class,
            () -> TenseursInertie.massePonctuelle(-1, new Vecteur3D()));
    }
}
