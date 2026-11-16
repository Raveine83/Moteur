package com.team.game;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class Matrix4Test
{
    private static final double EPSILON = 1e-9;

    private static void assertVecteur(double x, double y, double z, Vecteur3D v)
    {
        assertEquals(x, v.getX(), EPSILON);
        assertEquals(y, v.getY(), EPSILON);
        assertEquals(z, v.getZ(), EPSILON);
    }

    @Test
    public void testIdentiteNeChangeRien()
    {
        Matrix4 m = Matrix4.identite();

        assertVecteur(1, 2, 3, m.transformerPoint(new Vecteur3D(1, 2, 3)));
        assertVecteur(1, 2, 3, m.transformerDirection(new Vecteur3D(1, 2, 3)));
    }

    @Test
    public void testTranslationDeplaceUnPointMaisPasUneDirection()
    {
        Matrix4 m = Matrix4.translation(new Vecteur3D(10, 20, 30));

        assertVecteur(11, 22, 33, m.transformerPoint(new Vecteur3D(1, 2, 3)));
        assertVecteur(1, 2, 3, m.transformerDirection(new Vecteur3D(1, 2, 3)));
    }

    @Test
    public void testRotationPuisTranslation()
    {
        Quaternion q = Quaternion.depuisAxeAngle(new Vecteur3D(0, 0, 1), Math.PI / 2);
        Matrix4 m = Matrix4.depuisOrientationEtPosition(q, new Vecteur3D(1, 2, 3));

        // (1, 0, 0) tourne en (0, 1, 0), puis + (1, 2, 3).
        assertVecteur(1, 3, 3, m.transformerPoint(new Vecteur3D(1, 0, 0)));
        // Une direction n'est pas translatée.
        assertVecteur(0, 1, 0, m.transformerDirection(new Vecteur3D(1, 0, 0)));
    }

    @Test
    public void testComposition()
    {
        Matrix4 rotation = Matrix4.rotation(
            Quaternion.depuisAxeAngle(new Vecteur3D(0, 0, 1), Math.PI / 2)
        );
        Matrix4 translation = Matrix4.translation(new Vecteur3D(5, 0, 0));

        // translation * rotation : on tourne d'abord, on translate ensuite.
        Matrix4 m = translation.fois(rotation);

        assertVecteur(5, 1, 0, m.transformerPoint(new Vecteur3D(1, 0, 0)));

        // rotation * translation : on translate d'abord, on tourne ensuite.
        Matrix4 autre = rotation.fois(translation);

        assertVecteur(0, 6, 0, autre.transformerPoint(new Vecteur3D(1, 0, 0)));
    }

    @Test
    public void testCompositionEstEquivalenteALApplicationSuccessive()
    {
        Matrix4 a = Matrix4.depuisOrientationEtPosition(
            Quaternion.depuisAxeAngle(new Vecteur3D(1, 1, 0), 0.8),
            new Vecteur3D(1, -2, 0.5)
        );
        Matrix4 b = Matrix4.depuisOrientationEtPosition(
            Quaternion.depuisAxeAngle(new Vecteur3D(0, 1, 1), -1.1),
            new Vecteur3D(-3, 1, 2)
        );
        Vecteur3D p = new Vecteur3D(0.3, 0.4, 0.5);

        Vecteur3D direct = a.fois(b).transformerPoint(p);
        Vecteur3D successif = a.transformerPoint(b.transformerPoint(p));

        assertVecteur(successif.getX(), successif.getY(), successif.getZ(), direct);
    }

    @Test
    public void testInverseAnnuleLaTransformation()
    {
        Matrix4 m = Matrix4.depuisOrientationEtPosition(
            Quaternion.depuisAxeAngle(new Vecteur3D(1, 2, 3), 1.2),
            new Vecteur3D(4, -5, 6)
        );
        Vecteur3D p = new Vecteur3D(1, 2, 3);

        Vecteur3D retour = m.inverse().transformerPoint(m.transformerPoint(p));

        assertVecteur(1, 2, 3, retour);
        assertTrue(m.fois(m.inverse()).egale(Matrix4.identite(), 1e-9));
    }

    @Test
    public void testInverseDUneMatriceSinguliere()
    {
        Matrix4 m = new Matrix4(Matrix3.zero(), new Vecteur3D(1, 2, 3));

        assertThrows(ArithmeticException.class, m::inverse);
    }

    @Test
    public void testDeterminant()
    {
        Matrix4 echelle = new Matrix4(
            Matrix3.diagonale(2, 3, 4), new Vecteur3D(10, 10, 10)
        );

        assertEquals(24.0, echelle.determinant(), EPSILON);
        assertEquals(1.0, Matrix4.translation(new Vecteur3D(1, 2, 3)).determinant(),
            EPSILON);
    }

    @Test
    public void testSomme()
    {
        Matrix4 a = Matrix4.translation(new Vecteur3D(1, 2, 3));
        Matrix4 b = Matrix4.translation(new Vecteur3D(10, 20, 30));
        Matrix4 s = a.plus(b);

        assertVecteur(11, 22, 33, s.getTranslation());
        assertEquals(2.0, s.get(0, 0), EPSILON);
    }

    @Test
    public void testTransposeeLineaire()
    {
        Matrix4 m = new Matrix4(
            new Matrix3(1, 2, 3, 4, 5, 6, 7, 8, 9), new Vecteur3D(1, 1, 1)
        );
        Matrix4 t = m.transposeeLineaire();

        assertEquals(2.0, t.get(1, 0), EPSILON);
        assertEquals(4.0, t.get(0, 1), EPSILON);
        assertTrue(t.getTranslation().estNul());
    }

    @Test
    public void testAccesColonneTranslation()
    {
        Matrix4 m = Matrix4.translation(new Vecteur3D(7, 8, 9));

        assertEquals(7.0, m.get(0, 3), EPSILON);
        assertEquals(8.0, m.get(1, 3), EPSILON);
        assertEquals(9.0, m.get(2, 3), EPSILON);
        assertThrows(IndexOutOfBoundsException.class, () -> m.get(3, 3));
    }

    @Test
    public void testGetTranslationRetourneUneCopie()
    {
        Matrix4 m = Matrix4.translation(new Vecteur3D(1, 2, 3));

        m.getTranslation().additionner(new Vecteur3D(100, 0, 0));

        assertVecteur(1, 2, 3, m.getTranslation());
    }
}
