package fr.ul.acl.test;

import fr.ul.acl.model.GameWorld;
import fr.ul.acl.model.Player;
import fr.ul.acl.model.Projectile;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

public class Test {

    private static int passedCount = 0;
    private static int failedCount = 0;

    public static void main(String[] args) {
        printBanner("SUITE DE TESTS COMPLETE - CLASSE PLAYER");

        testInitialState();
        testWeaponCycleAndAttack();
        testDamageInvulnerabilityAndHpClamp();
        testLivesResetHpAndResetAll();
        testDashAndAnimationTicks();
        testGunShootingReloadAndAmmo();
        testWorldCollisionAndBounds();
        testSimulatedCombatLoop();

        printSummary();

        if (failedCount > 0) {
            System.exit(1);
        }
    }

    private static void testInitialState() {
        printSection("1. Etat initial du joueur");
        Player p = new Player(200, 1000, 64);
        printState(p);

        assertEquals(200.0, p.getX(), 0.001, "Position X initiale == 200.0");
        assertEquals(1000.0, p.getY(), 0.001, "Position Y initiale == 1000.0");
        assertTrue(p.getMaxHp() > 0, "PV max strictement positifs (" + p.getMaxHp() + ")");
        assertEquals(p.getMaxHp(), p.getHp(), "PV initiaux egaux aux PV max");
        assertEquals(3, p.getLives(), "Nombre de vies initial == 3");
        assertTrue(p.getCurrentWeapon() != null, "Arme initiale non nulle (" + p.getCurrentWeapon() + ")");
        assertTrue(!p.isDashing(), "Pas en dash au demarrage");
        assertTrue(!p.isReloading(), "Pas en rechargement au demarrage");
        assertTrue(p.getAmmoInMag() >= 0 && p.getReserveAmmo() >= 0,
            "Munitions chargeur/reserve coherentes (" + p.getAmmoInMag() + "/" + p.getReserveAmmo() + ")");
    }

    private static void testWeaponCycleAndAttack() {
        printSection("2. Cycle complet d'armes et attaque");
        Player p = new Player(500, 500, 64);

        Player.WeaponType w0 = p.getCurrentWeapon();
        p.switchWeapon();
        Player.WeaponType w1 = p.getCurrentWeapon();
        System.out.println("Switch 1 : " + w0 + " -> " + w1);
        assertNotEquals(w0, w1, "L'arme change apres le 1er switch");

        p.switchWeapon();
        Player.WeaponType w2 = p.getCurrentWeapon();
        System.out.println("Switch 2 : " + w1 + " -> " + w2);
        assertNotEquals(w1, w2, "L'arme change apres le 2e switch");

        p.switchWeapon();
        Player.WeaponType w3 = p.getCurrentWeapon();
        System.out.println("Switch 3 : " + w2 + " -> " + w3);
        assertEquals(w0, w3, "Retour a l'arme initiale apres un cycle complet de 3 switchs");

        // Test d'attaque sur chacune des 3 armes
        for (int i = 0; i < 3; i++) {
            assertNoException("Attaque avec arme " + p.getCurrentWeapon(), p::attack);
            for (int tick = 0; tick < 10; tick++) {
                p.updateAnimation(false);
            }
            p.switchWeapon();
        }
    }

    private static void testDamageInvulnerabilityAndHpClamp() {
        printSection("3. Degats, invulnerabilite temporaire et plancher a 0 PV");
        Player p = new Player(200, 1000, 64);
        int maxHp = p.getMaxHp();

        p.takeDamage(25);
        int hpAfterFirstHit = p.getHp();
        System.out.println("Apres 25 degats -> PV : " + hpAfterFirstHit + "/" + maxHp);
        assertTrue(hpAfterFirstHit <= maxHp, "PV non superieurs a maxHp");
        assertTrue(hpAfterFirstHit < maxHp || maxHp <= 25, "PV reduits apres un coup");

        // Degats immediats : doit etre absorbe ou reduit si invulnerabilite active
        int hpBeforeSecondHit = p.getHp();
        p.takeDamage(30);
        int hpAfterSecondHit = p.getHp();
        System.out.println("Apres 30 degats immediats -> PV : " + hpAfterSecondHit + "/" + maxHp);
        assertTrue(hpAfterSecondHit <= hpBeforeSecondHit, "Les PV ne doivent pas augmenter sur un coup");

        // Avance des ticks pour laisser expirer une eventuelle invulnerabilite
        for (int i = 0; i < 120; i++) {
            p.updateAnimation(false);
        }

        // Degats massifs -> plancher a 0
        p.takeDamage(99999);
        System.out.println("Apres 99999 degats -> PV : " + p.getHp() + "/" + maxHp);
        assertEquals(0, p.getHp(), "Les PV ne descendent jamais en dessous de 0");

        // Degats negatifs ou nuls -> ne doivent pas soigner le joueur
        p.takeDamage(-50);
        assertEquals(0, p.getHp(), "Des degats negatifs ne rendent pas de PV");
    }

    private static void testLivesResetHpAndResetAll() {
        printSection("4. Vies, resetHp() et resetAll()");
        Player p = new Player(300, 300, 64);
        int initialMaxHp = p.getMaxHp();
        int initialLives = p.getLives();

        p.takeDamage(initialMaxHp);
        p.loseLife();
        assertEquals(initialLives - 1, p.getLives(), "Perte d'une vie decremente le compteur de vies");

        p.resetHp();
        assertEquals(initialMaxHp, p.getHp(), "resetHp() restaure les PV au maximum");

        // Modification de plusieurs etats puis reset complet
        p.setX(1234.0);
        p.setY(1111.0);
        p.takeDamage(40);
        p.loseLife();
        p.switchWeapon();

        for (int i = 0; i < 90; i++) {
            p.updateAnimation(false);
        }
        p.takeDamage(initialMaxHp);

        p.resetAll();
        System.out.println("Apres resetAll() -> PV : " + p.getHp() + "/" + p.getMaxHp()
            + " | Vies : " + p.getLives() + " | Pos : (" + p.getX() + ", " + p.getY() + ")");

        assertEquals(p.getMaxHp(), p.getHp(), "resetAll() remet les PV au max");
        assertEquals(3, p.getLives(), "resetAll() remet les vies a 3");
    }

    private static void testDashAndAnimationTicks() {
        printSection("5. Dash, deplacement et expiration sur les ticks d'animation");
        Player p = new Player(750, 750, 64);
        double xStart = p.getX();
        double yStart = p.getY();

        p.startDash(1.0, 0.0);
        System.out.println("Dash lance vers (+1, 0) -> isDashing : " + p.isDashing());
        assertTrue(p.isDashing(), "isDashing() passe a true apres startDash");

        // Simule le mouvement de dash sur plusieurs frames comme dans MonJeu
        for (int i = 0; i < 40; i++) {
            if (p.isDashing()) {
                p.setX(p.getX() + p.getDashDx() * 12.0);
                p.setY(p.getY() + p.getDashDy() * 12.0);
            }
            p.updateAnimation(true);
        }

        System.out.println("Position depart : (" + xStart + ", " + yStart + ")");
        System.out.println("Position apres  : (" + p.getX() + ", " + p.getY() + ")");
        System.out.println("isDashing apres : " + p.isDashing());

        assertTrue(p.getX() > xStart, "Le joueur a avance sur l'axe X pendant le dash");
        assertEquals(yStart, p.getY(), 0.001, "Le joueur n'a pas derive sur l'axe Y");
        assertTrue(!p.isDashing(), "Le dash se termine automatiquement apres ses ticks");
    }

    private static void testGunShootingReloadAndAmmo() {
        printSection("6. Tir, munitions, rechargement et ramassage");
        Player p = new Player(750, 750, 64);

        // Positionne l'arme sur ARME_A_FEU si necessaire
        for (int i = 0; i < 3 && p.getCurrentWeapon() != Player.WeaponType.ARME_A_FEU; i++) {
            p.switchWeapon();
        }
        System.out.println("Arme selectionnee pour test tir : " + p.getCurrentWeapon());

        int magBefore = p.getAmmoInMag();
        int reserveBefore = p.getReserveAmmo();
        List<Projectile> projectiles = new ArrayList<>();

        if (p.getCurrentWeapon() == Player.WeaponType.ARME_A_FEU && magBefore > 0) {
            p.shootGun(950.0, 750.0, projectiles);
            System.out.println("Projectiles crees : " + projectiles.size() + " | Chargeur : " + p.getAmmoInMag() + "/" + magBefore);
            assertTrue(projectiles.size() >= 1, "Un tir cree au moins un projectile");
            assertEquals(magBefore - 1, p.getAmmoInMag(), "Le chargeur perd 1 munition apres un tir");
        } else {
            System.out.println("Info : chargeur vide ou arme non feu au depart (" + magBefore + "/" + reserveBefore + ")");
        }

        // Test ajout de munitions
        p.addAmmo(24);
        assertTrue(p.getReserveAmmo() >= reserveBefore, "addAmmo augmente ou maintient la reserve de munitions");

        // Test rechargement
        int magAfterAdd = p.getAmmoInMag();
        int reserveAfterAdd = p.getReserveAmmo();
        p.startReload();
        for (int i = 0; i < 120; i++) {
            p.updateAnimation(false);
        }
        System.out.println("Apres rechargement -> Chargeur : " + p.getAmmoInMag() + " | Reserve : " + p.getReserveAmmo());
        assertTrue(p.getAmmoInMag() >= magAfterAdd && p.getReserveAmmo() <= reserveAfterAdd,
            "Le rechargement transfere des munitions de la reserve vers le chargeur");
    }

    private static void testWorldCollisionAndBounds() {
        printSection("7. Hitbox getBounds() et collision avec GameWorld");
        Player p = new Player(750, 750, 64);
        Rectangle bounds = p.getBounds();

        System.out.println("Bounds du joueur : " + bounds);
        assertTrue(bounds != null, "getBounds() retourne un rectangle non nul");
        assertTrue(bounds.width > 0 && bounds.height > 0, "Dimensions de la hitbox positives");

        GameWorld world = new GameWorld(1500, 1500);
        assertNoException("Chargement carte monde 1", () -> world.loadMap(1));
        assertNoException("Verification collision joueur", () -> world.checkCollision(p.getBounds()));
    }

    private static void testSimulatedCombatLoop() {
        printSection("8. Simulation d'une boucle de 180 frames (~3s)");
        Player p = new Player(400, 400, 64);
        List<Projectile> projectiles = new ArrayList<>();

        for (int frame = 0; frame < 180; frame++) {
            boolean moving = (frame % 30) < 20;
            if (moving) {
                p.setX(p.getX() + 1.5);
                p.setY(p.getY() + 0.5);
            }
            if (frame == 25) {
                p.startDash(0.0, 1.0);
            }
            if (frame == 60) {
                p.switchWeapon();
            }
            if (frame == 65) {
                p.attack();
                if (p.getCurrentWeapon() == Player.WeaponType.ARME_A_FEU) {
                    p.shootGun(p.getX() + 100, p.getY(), projectiles);
                }
            }
            if (frame == 110) {
                p.takeDamage(15);
            }
            p.updateAnimation(moving);
        }

        printState(p);
        assertTrue(p.getHp() > 0 && p.getHp() <= p.getMaxHp(), "Joueur vivant et coherent apres simulation");
    }

    private static void printState(Player p) {
        System.out.println("PV       : " + p.getHp() + "/" + p.getMaxHp());
        System.out.println("Vies     : " + p.getLives());
        System.out.println("Arme     : " + p.getCurrentWeapon());
        System.out.println("Position : (" + p.getX() + ", " + p.getY() + ")");
        System.out.println("Dash     : " + p.isDashing());
        System.out.println("Munitions: " + p.getAmmoInMag() + " / " + p.getReserveAmmo());
    }

    private static void printBanner(String title) {
        System.out.println("==================================================");
        System.out.println("  " + title);
        System.out.println("==================================================");
    }

    private static void printSection(String title) {
        System.out.println("\n--- " + title + " ---");
    }

    private static void printSummary() {
        System.out.println("\n==================================================");
        System.out.println("  BILAN : " + passedCount + " OK | " + failedCount + " ECHEC(S)");
        System.out.println("==================================================");
    }

    private static void assertTrue(boolean condition, String message) {
        if (condition) {
            passedCount++;
        } else {
            failedCount++;
            System.err.println("[ECHEC] " + message);
        }
    }

    private static void assertEquals(int expected, int actual, String message) {
        assertTrue(expected == actual, message + " (attendu=" + expected + ", reel=" + actual + ")");
    }

    private static void assertEquals(double expected, double actual, double delta, String message) {
        assertTrue(Math.abs(expected - actual) <= delta,
            message + " (attendu=" + expected + ", reel=" + actual + ")");
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        boolean eq = (expected == null && actual == null) || (expected != null && expected.equals(actual));
        assertTrue(eq, message + " (attendu=" + expected + ", reel=" + actual + ")");
    }

    private static void assertNotEquals(Object unexpected, Object actual, String message) {
        boolean neq = (unexpected == null && actual != null) || (unexpected != null && !unexpected.equals(actual));
        assertTrue(neq, message + " (valeur inattendue=" + actual + ")");
    }

    private static void assertNoException(String message, Runnable action) {
        try {
            action.run();
            passedCount++;
        } catch (Throwable t) {
            failedCount++;
            System.err.println("[ECHEC] " + message + " -> Exception : " + t.getClass().getSimpleName() + " : " + t.getMessage());
        }
    }
}