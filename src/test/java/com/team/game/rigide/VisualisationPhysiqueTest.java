package com.team.game.rigide;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import processing.awt.PGraphicsJava2D;
import processing.core.PApplet;
import static org.junit.jupiter.api.Assertions.*;

class VisualisationPhysiqueTest {
    @Test void renduDiagnosticEtSimulationDesDeuxScenes() throws Exception {
        PApplet app=new PApplet(); app.width=1200; app.height=800;
        PGraphicsJava2D g=new PGraphicsJava2D(); g.setParent(app); g.setSize(app.width,app.height); app.g=g;
        VisualisationPhysique vue=new VisualisationPhysique(app,48);
        Path dossier=Path.of("target","verification-visuelle","phase4"); Files.createDirectories(dossier);
        boolean chocEntreBoites=false, chocSol=false;
        try {
            for (int scene=1;scene<=2;scene++) {
                MondeRigide monde=DemoRigide.creerScene(scene);
                if (scene==1) assertTrue(monde.getCellulesOctree().stream()
                        .anyMatch(c -> c.profondeur()>0 && c.objets()>0),"Montrer une partition réellement occupée");
                for (int i=0;i<=720;i++) {
                    if (i>0) monde.simulerPas(monde.getPasFixe());
                    if (scene==1) {
                        chocEntreBoites |= monde.getContacts().stream().anyMatch(c -> c.getB()!=null);
                        chocSol |= monde.getContacts().stream().anyMatch(c -> c.getB()==null);
                    }
                    if (i==0 || i==150 || i==720) {
                        g.beginDraw(); vue.dessiner(monde,true,i==0); g.endDraw();
                        g.save(dossier.resolve("scene-"+scene+"-pas-"+i+".png").toAbsolutePath().toString());
                    }
                }
                for (Box b : monde.getBoites()) assertTrue(Double.isFinite(b.getCorps().getPosition().norme()));
            }
            assertTrue(chocEntreBoites,"La démonstration doit provoquer des chocs entre boîtes");
            assertTrue(chocSol,"La démonstration doit provoquer des impacts sur le plan");
        } finally { g.dispose(); }
    }
}
