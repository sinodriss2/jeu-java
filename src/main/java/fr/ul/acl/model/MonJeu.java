package fr.ul.acl.model;

import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import javax.sound.sampled.*;
import javax.swing.*;

public class MonJeu extends JPanel {
    private static final long serialVersionUID = 1L;

    private final int WINDOW_WIDTH = 600, WINDOW_HEIGHT = 400;
    private final int MAP_WIDTH = 1500, MAP_HEIGHT = 1500;
    private final int SIZE = 64;
    private final double speed = 4 * 4.0;

    private final int MAX_WORLDS = 4;
    private final int WAVES_PER_WORLD = 3;

    private int currentWorld = 1;
    private int currentWave = 1;
    private int waveDelayTimer = 0;
    private boolean allWavesClearedInWorld = false;
    private int loopCount = 1;

    private boolean introDialogueShown = false;
    private boolean world2PortalDialogueShown = false;
    private boolean world3PortalDialogueShown = false;
    private boolean world4EntryDialogueShown = false;
    private boolean bossEncounterDialogueShown = false;
    private boolean bossDefeatRevelationShown = false;
    private boolean pendingFinalVictoryAfterDialogue = false;

    private int dialogueInputCooldown = 0;

    private final Random random = new Random();

    private Player player;
    private GameWorld world;
    private GameMenu menu;
    private HealthBar healthBar;
    private DialogueBox dialogueBox;
    private Portal portal;
    private int portalCooldown = 0;
    private final ArrayList<Mob> mobs = new ArrayList<>();
    private final ArrayList<Projectile> projectiles = new ArrayList<>();
    private final ArrayList<AmmoPickup> ammoPickups = new ArrayList<>();

    private boolean isDying = false;
    private int deathAnimTimer = 0;
    private boolean gameOver = false;
    private boolean victory = false;

    private int mouseX = 0;
    private int mouseY = 0;
    private final Set<Integer> pressedKeys = new HashSet<>();

    private Clip musicClip;
    private boolean manualMusicStop = false;
    private Clip walkSoundClip;
    private Clip knifeSoundClip;
    private Clip punchSoundClip;
    private boolean isWalkingSoundPlaying = false;

    public MonJeu() {
        setPreferredSize(new Dimension(WINDOW_WIDTH, WINDOW_HEIGHT));
        setFocusable(true);

        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (dialogueBox != null && dialogueBox.isActive()) {
                    return;
                }
                if (!menu.isActive() && !isDying && !gameOver && !victory && e.getButton() == java.awt.event.MouseEvent.BUTTON1) {
                    player.attack();
                    handlePlayerAttack();
                }
            }
        });

        world = new GameWorld(MAP_WIDTH, MAP_HEIGHT);
        player = new Player(750, 750, SIZE);
        menu = new GameMenu();
        healthBar = new HealthBar(15, 15, 180, 22);
        dialogueBox = new DialogueBox();

        loadWalkSound();
        loadKnifeSound();
        loadPunchSound();
        startWorld(1);

        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
            @Override
            public void mouseDragged(java.awt.event.MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (dialogueBox != null && dialogueBox.isActive()) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER && dialogueInputCooldown <= 0) {
                        dialogueBox.advanceOrSkip();
                        dialogueInputCooldown = 8;
                    }
                    return;
                }
                if (menu.isActive()) {
                    menu.handleKeyPressed(e.getKeyCode());
                    if (!menu.isActive() && currentWorld == 1 && !introDialogueShown) {
                        triggerIntroDialogue();
                    }
                    return;
                }
                if ((gameOver || victory) && e.getKeyCode() == KeyEvent.VK_R) {
                    restartGame();
                    return;
                }
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    menu.setActive(true);
                    pressedKeys.clear();
                    return;
                }

                if (isDying) return;

                pressedKeys.add(e.getKeyCode());
                if (e.getKeyCode() == KeyEvent.VK_A) {
                    player.switchWeapon();
                } else if (e.getKeyCode() == KeyEvent.VK_R) {
                    player.startReload();
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressedKeys.remove(e.getKeyCode());
            }
        });

        Timer timer = new Timer(16, e -> {
            updateGame();
            repaint();
        });
        timer.start();
    }

    private void startDialogue(List<String> lines) {
        if (dialogueBox == null || lines == null || lines.isEmpty()) {
            return;
        }
        dialogueInputCooldown = 16; // ~250 ms anti-rebond à l'ouverture
        dialogueBox.startDialogue(lines);
    }

    private String corruptMonsterVoice(String raw) {
        StringBuilder sb = new StringBuilder(raw.length());
        boolean upper = true;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isLetter(c)) {
                sb.append(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
                upper = !upper;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private void applyGain(Clip clip, float targetDb) {
        if (clip == null) {
            return;
        }
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float clamped = Math.max(gainControl.getMinimum(), Math.min(gainControl.getMaximum(), targetDb));
                gainControl.setValue(clamped);
            }
        } catch (Exception ignored) {
        }
    }

    private int getViewWidth() {
        return getWidth() > 0 ? getWidth() : WINDOW_WIDTH;
    }

    private int getViewHeight() {
        return getHeight() > 0 ? getHeight() : WINDOW_HEIGHT;
    }

    private double getCurrentMoveSpeed() {
        double weaponSpeedMult = (player != null && player.getCurrentWeapon() == Player.WeaponType.MAINS_NUES) ? 1.35 : 1.0;
        return speed * weaponSpeedMult;
    }

    private void triggerIntroDialogue() {
        introDialogueShown = true;
        List<String> lines = new ArrayList<>();
        lines.add("Je m'arrache au sommeil avec un cauchemar si violent que la douleur me brûle encore la peau.");
        lines.add("J'avais l'impression qu'on me lacérait la poitrine... et qu'au même instant, mes propres ongles déchiraient quelqu'un.");
        lines.add("Je me redresse d'un coup, le souffle court, chaque muscle en feu, le vide glacé autour de moi.");
        lines.add("Des monstres partout. Pas un visage connu. Pas une voix. Juste moi, planté au milieu de ce carnage.");
        lines.add("J'étais étendu sur l'herbe... Combien d'heures ou de jours ai-je dormi pendant que tout s'effondrait ?");
        lines.add("Pas une entaille visible, juste cette douleur sourde qui cogne comme des bleus à vif.");
        lines.add("Je tiens debout tant bien que mal : la douleur recule, trop vite, comme si mon corps n'avait pas le droit de flancher.");
        lines.add("Le couteau dans une main, le pistolet dans l'autre... Ils arrivent déjà. Pas question de tomber ici.");
        if (loopCount > 1) {
            lines.add("... Cette douleur me paraît déjà trop familière.");
        }
        startDialogue(lines);
    }

    private void triggerWorld2PortalDialogue() {
        if (world2PortalDialogueShown) return;
        world2PortalDialogueShown = true;
        startDialogue(List.of(
            "Un portail s'ouvre dans l'air... comme une plaie qui s'écarte. Ça pue la mort et la cendre.",
            "Si je veux revoir mon monde, je n'ai pas le choix. Je serre les dents et j'y plonge."
        ));
    }

    private void triggerWorld2ArrivalDialogue() {
        startDialogue(List.of(
            "Un vertige m'arrache l'estomac : j'ai l'impression de m'être enfoncé plus bas, exactement au même endroit.",
            "Mon cœur me pince à vif. Ils sont plus rapides, les griffes déjà levées. Je ne cligne pas des yeux."
        ));
    }

    private void triggerWorld3PortalDialogue() {
        if (world3PortalDialogueShown) return;
        world3PortalDialogueShown = true;
        startDialogue(List.of(
            "Encore un portail... J'ai la nausée de sentir que je m'enfonce encore plus loin, mais je ne lâcherai pas.",
            "Plus rapides, plus tranchants... J'en ai ras le bol de saigner pour rien ! Qu'ils viennent !"
        ));
    }

    private void triggerWorld4EntryDialogue() {
        if (world4EntryDialogueShown) return;
        world4EntryDialogueShown = true;
        startDialogue(List.of(
            "Ce portail a quelque chose d'insupportable, comme une descente sans retour au fond d'une fosse.",
            "MERDE... C'EST QUOI CET ENDROIT ?! L'ENFER ?! C'EST QUOI CES SYMBOLES QUI ME GLACENT LE SANG ?!",
            "Les larmes me montent aux yeux, mais je les ravale sec. Je respire à fond. Une dernière fois."
        ));
    }

    private void triggerBossEncounterDialogue() {
        if (bossEncounterDialogueShown) return;
        bossEncounterDialogueShown = true;
        startDialogue(List.of(
            "Quelque chose de long, noir, acéré fend l'air vers moi à une vitesse folle.",
            "- " + corruptMonsterVoice("VOiLa Le MaLhEuReUx DeStIn s'AcCoMpLiR..."),
            "- Qui es-tu ?! C'est toi qui as tout brisé, tout souillé de sang ?!",
            "- " + corruptMonsterVoice("Je SuIs La CaUsE eT jE nE lE sUiS pAs... jE pEuX l'ArReTeR eT jE nE lE pEuX pAs..."),
            "- " + corruptMonsterVoice("Je Ne FaIs Du MaL qU'a MoI-mEmE, aU fOnD... eT a ToI aUsSi, MaLhEuReUsEmEnT..."),
            "- " + corruptMonsterVoice("HeLaS... lE dEsTiN dOiT eTrE aCcOmPlI. Je VaIs Te TuEr.") + "  /  - Essaie donc de me prendre !"
        ));
    }

    private void triggerBossDefeatRevelationDialogue() {
        if (bossDefeatRevelationShown) return;
        bossDefeatRevelationShown = true;
        pendingFinalVictoryAfterDialogue = true;

        List<String> lines = new ArrayList<>();
        lines.add("Avant même de s'écraser au sol, la cause de tout ce cauchemar m'ouvre la poitrine d'un coup tranchant.");
        lines.add("Un cri m'arrache la gorge, brutal, insoutenable. Mon cœur est frappé de plein fouet.");
        lines.add("- AGHHHH !  /  - " + corruptMonsterVoice("VOiLa MaInTeNaNt Le DeStIn AcCoMpLi..."));
        lines.add("- " + corruptMonsterVoice("Tu SaIs... jE sAiS tReS bIeN cE qUe Tu ReSsEnS. ToUt Ce QuE t'As VeCu DePuIs Le DeBuT..."));
        lines.add("- " + corruptMonsterVoice("Je SuIs TeLleMeNt DeSoLe PoUr ToI... jE sUiS tElLeMeNt DeSoLe PoUr MoI..."));
        lines.add("- " + corruptMonsterVoice("Tu SeRaS mOi DaNs Le FuTuR. Je SuIs ToI dAnS lE pAsSe. ToUs CeS mOnStReS sOnT tOi Et MoI..."));
        lines.add("La déchirure me brûle, pourtant une force glaciale m'envahit... Ce n'est pas humain.");
        lines.add("- " + corruptMonsterVoice("Tu Te SoUvIeNs Du ReVe De La LaCeRaTiOn ? J'aI eU eXaCtEmEnT lE mEmE..."));
        lines.add("- " + corruptMonsterVoice("ChAqUe PoRtE t'EmMeNaIt DaNs UnE dImEnSiOn PlUs EmMeLeE a La MaLeDiCtIoN..."));
        lines.add("- " + corruptMonsterVoice("Je SuIs Le NuMeRo 12 498... oN eSt CoInCe IcI dEpUiS cE nOmBrE-lA. PaS dE sOrTiE..."));
        lines.add("- " + corruptMonsterVoice("A cHaQuE fOiS, uN nOuVeAu MoI, uN nOuVeAu ToI aPpArAiT aU nIvEaU sUpErIeUr..."));
        lines.add("- " + corruptMonsterVoice("On A fAiT dEs BoUcLeS pArCe QuE c'EtAiT lE sEuL mOyEn De ViVrE : pOuR qUe Je ViVe, Tu DoIs ViVrE..."));
        lines.add("- " + corruptMonsterVoice("PoUr QuE tU vIvEs, Je DoIs MoUrIr... eN cOmBaTtAnT, cOmMe ScEnArIsE..."));
        if (loopCount > 1) {
            lines.add("- " + corruptMonsterVoice("Tu ReCoMmEnCeS eNcOrE (bOuClE " + loopCount + ")... MeMe En ReCoMmEnCaNt, La BoUcLe Te RaTtRaPe..."));
        }
        lines.add("Mes mains s'allongent, se durcissent en pointes. Plus une goutte de sang : mes plaies sont sèches, moisies.");
        lines.add("Mon œil gauche lâche comme s'il sortait de sa place. Il est mort... et je deviens lui.");
        lines.add("Je ne peux ni mourir ni me sauver. Condamné à jamais par : La Lacération Maléfique.");
        startDialogue(lines);
    }

    private void startWorld(int worldNumber) {
        this.currentWorld = Math.max(1, Math.min(MAX_WORLDS, worldNumber));
        this.currentWave = 1;
        this.waveDelayTimer = 0;
        this.allWavesClearedInWorld = false;
        this.mobs.clear();
        this.projectiles.clear();
        this.ammoPickups.clear();
        pressedKeys.clear();

        world.loadMap(this.currentWorld);
        playMusicForWorld(this.currentWorld);

        player.setX(750);
        player.setY(750);

        int nextTargetWorld = Math.min(MAX_WORLDS, this.currentWorld + 1);
        portal = new Portal(750, 250, 64, 64, nextTargetWorld, 750, 750, false);
        portal.setVisible(false);

        spawnWave(this.currentWorld, this.currentWave);

        if (this.currentWorld == 1 && !menu.isActive() && !introDialogueShown) {
            triggerIntroDialogue();
        } else if (this.currentWorld == 2) {
            triggerWorld2ArrivalDialogue();
        } else if (this.currentWorld == 4) {
            triggerWorld4EntryDialogue();
        }
    }

    private void playMusicForWorld(int worldNumber) {
        stopMusic();

        String musicPath = switch (worldNumber) {
            case 1 -> "/imagesSons/Strike1.wav";
            case 2 -> "/imagesSons/music_world2.wav";
            case 3 -> "/imagesSons/music_world3.wav";
            case 4 -> "/imagesSons/music_world4.wav";
            default -> "/imagesSons/Strike1.wav";
        };

        try {
            URL musicUrl = getClass().getResource(musicPath);
            if (musicUrl == null) {
                musicUrl = getClass().getResource("/imagesSons/Strike1.wav");
            }
            if (musicUrl != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(musicUrl);
                manualMusicStop = false;
                musicClip = AudioSystem.getClip();
                musicClip.open(audioIn);
                musicClip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP && !manualMusicStop && musicClip != null && musicClip.isOpen()) {
                        musicClip.setFramePosition(0);
                        musicClip.loop(Clip.LOOP_CONTINUOUSLY);
                    }
                });
                applyGain(musicClip, 1.5f);
                musicClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void stopMusic() {
        manualMusicStop = true;
        if (musicClip != null) {
            if (musicClip.isRunning()) {
                musicClip.stop();
            }
            musicClip.close();
            musicClip = null;
        }
    }

    private void spawnWave(int worldNumber, int waveNumber) {
        mobs.clear();

        int mobCount = 3 + (waveNumber * 2) + (worldNumber - 1) * 2;
        int baseHp = 50 + (worldNumber - 1) * 35 + (waveNumber - 1) * 15;
        double baseSpeed = 1.6 + (worldNumber - 1) * 0.25 + (waveNumber - 1) * 0.12;

        for (int i = 0; i < mobCount; i++) {
            Point spawnPos = findRandomSpawnPoint(220.0);
            Mob.ZombieType type = switch (worldNumber) {
                case 1 -> Mob.ZombieType.STANDARD;
                case 2 -> Mob.ZombieType.RAPIDE_FRAGILE;
                case 3 -> Mob.ZombieType.RAPIDE_TRANCHANT;
                case 4 -> switch (i % 3) {
                    case 0 -> Mob.ZombieType.STANDARD;
                    case 1 -> Mob.ZombieType.RAPIDE_FRAGILE;
                    default -> Mob.ZombieType.RAPIDE_TRANCHANT;
                };
                default -> Mob.ZombieType.STANDARD;
            };
            mobs.add(new Mob(spawnPos.x, spawnPos.y, baseHp, baseSpeed, type, false));
        }

        if (worldNumber == 4 && waveNumber == WAVES_PER_WORLD) {
            Point bossPos = findRandomSpawnPoint(350.0);
            mobs.add(new Mob(bossPos.x, bossPos.y, baseHp, baseSpeed, Mob.ZombieType.BOSS, true));
            triggerBossEncounterDialogue();
        }

        System.out.println("🌊 Monde " + worldNumber + "/" + MAX_WORLDS + " - Vague " + waveNumber + "/" + WAVES_PER_WORLD + " (" + mobs.size() + " monstres)");
    }

    private Point findRandomSpawnPoint(double minDistanceFromPlayer) {
        int margin = 100;
        int mobSize = 48;

        for (int attempt = 0; attempt < 50; attempt++) {
            int candidateX = margin + random.nextInt(Math.max(1, MAP_WIDTH - margin * 2));
            int candidateY = margin + random.nextInt(Math.max(1, MAP_HEIGHT - margin * 2));

            double distToPlayer = Math.hypot(candidateX - player.getX(), candidateY - player.getY());
            if (distToPlayer < minDistanceFromPlayer) {
                continue;
            }

            Rectangle bounds = new Rectangle(candidateX - mobSize / 2, candidateY - mobSize / 2, mobSize, mobSize);
            if (!world.checkCollision(bounds)) {
                return new Point(candidateX, candidateY);
            }
        }

        return new Point(margin + random.nextInt(MAP_WIDTH - margin * 2), margin + random.nextInt(MAP_HEIGHT - margin * 2));
    }

    private void playSoundClip(Clip clip) {
        if (clip == null || !clip.isOpen()) {
            return;
        }
        if (clip.isRunning()) {
            clip.stop();
        }
        clip.setFramePosition(0);
        clip.start();
    }

    private void handlePlayerAttack() {
        System.out.println("🖱️ Clic gauche -> arme = " + player.getCurrentWeapon());
        double cameraX = getClampedCameraX();
        double cameraY = getClampedCameraY();

        if (player.getCurrentWeapon() == Player.WeaponType.MAINS_NUES) {
            playSoundClip(punchSoundClip);

            double playerScreenX = player.getX() + cameraX;
            double playerScreenY = player.getY() + cameraY;
            double angle = Math.atan2(mouseY - playerScreenY, mouseX - playerScreenX);
            int reach = 58;
            int damage = 15;

            double hitCenterX = player.getX() + Math.cos(angle) * reach;
            double hitCenterY = player.getY() + Math.sin(angle) * reach;
            Rectangle attackBox = new Rectangle((int)(hitCenterX - 42), (int)(hitCenterY - 42), 84, 84);

            for (Mob mob : mobs) {
                if (attackBox.intersects(mob.getBounds())) {
                    mob.takeDamage(damage, player.getX(), player.getY(), world, MAP_WIDTH, MAP_HEIGHT);
                }
            }
        } else if (player.getCurrentWeapon() == Player.WeaponType.COUTEAU) {
            playSoundClip(knifeSoundClip);

            double playerScreenX = player.getX() + cameraX;
            double playerScreenY = player.getY() + cameraY;
            double angle = Math.atan2(mouseY - playerScreenY, mouseX - playerScreenX);
            int reach = 75;
            int damage = 30;

            double hitCenterX = player.getX() + Math.cos(angle) * reach;
            double hitCenterY = player.getY() + Math.sin(angle) * reach;
            Rectangle attackBox = new Rectangle((int)(hitCenterX - 50), (int)(hitCenterY - 50), 100, 100);

            for (Mob mob : mobs) {
                if (attackBox.intersects(mob.getBounds())) {
                    mob.takeDamage(damage, player.getX(), player.getY(), world, MAP_WIDTH, MAP_HEIGHT);
                }
            }
        } else if (player.getCurrentWeapon() == Player.WeaponType.ARME_A_FEU) {
            double worldMouseX = mouseX - cameraX;
            double worldMouseY = mouseY - cameraY;

            player.shootGun(worldMouseX, worldMouseY, projectiles);
        }
    }

    private double getClampedCameraX() {
        int viewW = getViewWidth();
        double rawCameraX = (viewW / 2.0) - player.getX();
        double minCameraX = Math.min(0.0, viewW - MAP_WIDTH);
        return Math.max(minCameraX, Math.min(0.0, rawCameraX));
    }

    private double getClampedCameraY() {
        int viewH = getViewHeight();
        double rawCameraY = (viewH / 2.0) - player.getY();
        double minCameraY = Math.min(0.0, viewH - MAP_HEIGHT);
        return Math.max(minCameraY, Math.min(0.0, rawCameraY));
    }

    private void restartGame() {
        loopCount++;
        gameOver = false;
        victory = false;
        isDying = false;
        deathAnimTimer = 0;
        portalCooldown = 0;
        pendingFinalVictoryAfterDialogue = false;

        introDialogueShown = false;
        world2PortalDialogueShown = false;
        world3PortalDialogueShown = false;
        world4EntryDialogueShown = false;
        bossEncounterDialogueShown = false;
        bossDefeatRevelationShown = false;

        ammoPickups.clear();
        pressedKeys.clear();
        player.resetAll();
        startWorld(1);
    }

    private void loadWalkSound() {
        try {
            URL walkSoundUrl = getClass().getResource("/imagesSons/grass1.wav");
            if (walkSoundUrl != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(walkSoundUrl);
                walkSoundClip = AudioSystem.getClip();
                walkSoundClip.open(audioIn);
                applyGain(walkSoundClip, 5.0f);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadKnifeSound() {
        try {
            URL url = getClass().getResource("/imagesSons/coup_couteau.wav");
            if (url != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
                knifeSoundClip = AudioSystem.getClip();
                knifeSoundClip.open(audioIn);
                applyGain(knifeSoundClip, 1.5f);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadPunchSound() {
        try {
            URL url = getClass().getResource("/imagesSons/punch_air.wav");
            if (url != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
                punchSoundClip = AudioSystem.getClip();
                punchSoundClip.open(audioIn);
                applyGain(punchSoundClip, 4.5f);
            } else {
                System.err.println("⚠️ Son coup de poing introuvable : /imagesSons/punch_air.wav");
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        requestFocusInWindow();
    }

    private void updateGame() {
        if (dialogueInputCooldown > 0) {
            dialogueInputCooldown--;
        }

        if (menu.isActive() || gameOver || victory) {
            stopWalkSound();
            return;
        }

        if (dialogueBox != null && dialogueBox.isActive()) {
            stopWalkSound();
            dialogueBox.update();
            return;
        }

        if (pendingFinalVictoryAfterDialogue) {
            pendingFinalVictoryAfterDialogue = false;
            victory = true;
            return;
        }

        if (portalCooldown > 0) {
            portalCooldown--;
        }

        if (portal != null) {
            portal.update();
        }

        if (isDying) {
            stopWalkSound();
            pressedKeys.clear();
            deathAnimTimer++;
            if (deathAnimTimer >= 90) {
                isDying = false;
                deathAnimTimer = 0;
                player.loseLife();

                if (player.getLives() <= 0) {
                    gameOver = true;
                } else {
                    player.resetHp();
                    player.setX(750);
                    player.setY(750);
                }
            }
            return;
        }

        double activeSpeed = getCurrentMoveSpeed();
        double dx = 0, dy = 0;
        if (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_Z)) { dy -= activeSpeed; }
        if (pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S)) { dy += activeSpeed; }
        if (pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_Q)) { dx -= activeSpeed; }
        if (pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D)) { dx += activeSpeed; }

        if (dx != 0 && dy != 0) {
            dx *= 0.7071;
            dy *= 0.7071;
        }

        if (pressedKeys.contains(KeyEvent.VK_SPACE)) {
            player.startDash(dx, dy);
        }

        if (player.isDashing()) {
            double dashSpeed = activeSpeed * 3.5;
            dx = player.getDashDx() * dashSpeed;
            dy = player.getDashDy() * dashSpeed;
        }

        boolean isMoving = (dx != 0 || dy != 0);
        player.updateAnimation(isMoving);

        if (isMoving && !player.isDashing()) {
            if (walkSoundClip != null && !isWalkingSoundPlaying) {
                walkSoundClip.setFramePosition(0);
                walkSoundClip.loop(Clip.LOOP_CONTINUOUSLY);
                isWalkingSoundPlaying = true;
            }
        } else {
            stopWalkSound();
        }

        double futurX = Math.max(SIZE / 2, Math.min(player.getX() + dx, MAP_WIDTH - SIZE / 2));
        Rectangle hitboxX = new Rectangle((int)(futurX - SIZE / 2), (int)(player.getY() - SIZE / 2), SIZE, SIZE);
        if (!world.checkCollision(hitboxX)) {
            player.setX(futurX);
        }

        double futurY = Math.max(SIZE / 2, Math.min(player.getY() + dy, MAP_HEIGHT - SIZE / 2));
        Rectangle hitboxY = new Rectangle((int)(player.getX() - SIZE / 2), (int)(futurY - SIZE / 2), SIZE, SIZE);
        if (!world.checkCollision(hitboxY)) {
            player.setY(futurY);
        }

        Iterator<Projectile> projIt = projectiles.iterator();
        while (projIt.hasNext()) {
            Projectile p = projIt.next();
            p.update(MAP_WIDTH, MAP_HEIGHT, world);

            if (p.isActive()) {
                for (Mob mob : mobs) {
                    if (p.getBounds().intersects(mob.getBounds())) {
                        mob.takeDamage(p.getDamage(), p.getX(), p.getY(), world, MAP_WIDTH, MAP_HEIGHT);
                        p.deactivate();
                        break;
                    }
                }
            }

            if (!p.isActive()) {
                projIt.remove();
            }
        }

        Iterator<Mob> it = mobs.iterator();
        while (it.hasNext()) {
            Mob mob = it.next();
            mob.update(player.getX(), player.getY(), MAP_WIDTH, MAP_HEIGHT, world);

            if (mob.getBounds().intersects(player.getBounds())) {
                if (mob.canAttack()) {
                    mob.triggerAttack();
                    player.takeDamage(mob.getAttackDamage());
                }
            }
            if (mob.isDead()) {
                if (random.nextDouble() < 0.55) {
                    Rectangle mobBounds = mob.getBounds();
                    ammoPickups.add(new AmmoPickup(mobBounds.getCenterX(), mobBounds.getCenterY(), 12));
                }
                it.remove();
            }
        }

        Iterator<AmmoPickup> ammoIt = ammoPickups.iterator();
        while (ammoIt.hasNext()) {
            AmmoPickup box = ammoIt.next();
            if (box.getBounds().intersects(player.getBounds())) {
                player.addAmmo(box.getAmmoAmount());
                ammoIt.remove();
            }
        }

        if (player.getHp() <= 0 && !isDying) {
            isDying = true;
            deathAnimTimer = 0;
            return;
        }

        if (mobs.isEmpty() && !allWavesClearedInWorld) {
            if (currentWave < WAVES_PER_WORLD) {
                waveDelayTimer++;
                if (waveDelayTimer >= 60) {
                    waveDelayTimer = 0;
                    currentWave++;
                    spawnWave(currentWorld, currentWave);
                }
            } else {
                allWavesClearedInWorld = true;
                if (currentWorld < MAX_WORLDS) {
                    portal.setVisible(true);
                    if (currentWorld == 1) {
                        triggerWorld2PortalDialogue();
                    } else if (currentWorld == 2) {
                        triggerWorld3PortalDialogue();
                    }
                } else {
                    triggerBossDefeatRevelationDialogue();
                }
            }
        }

        if (portalCooldown == 0 && portal.isVisible() && portal.checkCollision(player.getBounds())) {
            if (currentWorld < MAX_WORLDS) {
                portalCooldown = 30;
                startWorld(currentWorld + 1);
            } else {
                triggerBossDefeatRevelationDialogue();
            }
        }
    }

    private void stopWalkSound() {
        if (walkSoundClip != null && isWalkingSoundPlaying) {
            walkSoundClip.stop();
            isWalkingSoundPlaying = false;
        }
    }

    private void drawSkullAnimation(Graphics2D g2, int centerX, int centerY) {
        int lift = deathAnimTimer / 2;
        int alpha = Math.max(0, 255 - (deathAnimTimer * 2));
        int sx = centerX - 20;
        int sy = centerY - 40 - lift;

        g2.setColor(new Color(231, 76, 60, Math.min(140, alpha)));
        g2.fillOval(centerX - 36, centerY - 36, 72, 72);

        g2.setColor(new Color(245, 245, 245, alpha));
        g2.fillOval(sx, sy, 40, 32);
        g2.fillRoundRect(sx + 8, sy + 24, 24, 14, 6, 6);

        g2.setColor(new Color(20, 20, 20, alpha));
        g2.fillOval(sx + 8, sy + 12, 9, 9);
        g2.fillOval(sx + 23, sy + 12, 9, 9);
        g2.fillPolygon(new int[]{sx + 20, sx + 17, sx + 23}, new int[]{sy + 20, sy + 26, sy + 26}, 3);

        g2.drawLine(sx + 14, sy + 31, sx + 14, sy + 38);
        g2.drawLine(sx + 20, sy + 31, sx + 20, sy + 38);
        g2.drawLine(sx + 26, sy + 31, sx + 26, sy + 38);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        int viewW = getViewWidth();
        int viewH = getViewHeight();

        if (menu.isActive()) {
            menu.draw(g2, viewW, viewH);
            return;
        }

        double cameraX = getClampedCameraX();
        double cameraY = getClampedCameraY();
        g2.translate(cameraX, cameraY);

        world.draw(g2, this);
        portal.draw(g2);

        for (AmmoPickup box : ammoPickups) {
            box.draw(g2);
        }

        boolean isMoving = !isDying && (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_Z) ||
                            pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S) ||
                            pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_Q) ||
                            pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D));

        player.draw(g2, isMoving, mouseX, mouseY, cameraX, cameraY);

        for (Projectile p : projectiles) {
            p.draw(g2);
        }

        for (Mob mob : mobs) {
            mob.draw(g2);
        }

        if (isDying) {
            drawSkullAnimation(g2, (int) player.getX(), (int) player.getY());
        }

        g2.translate(-cameraX, -cameraY);
        healthBar.draw(g2, player.getHp(), player.getMaxHp());

        g2.setFont(new Font("Arial", Font.BOLD, 18));
        for (int i = 0; i < 3; i++) {
            g2.setColor(i < player.getLives() ? new Color(231, 76, 60) : Color.DARK_GRAY);
            g2.drawString("♥", 205 + (i * 22), 33);
        }

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 13));
        g2.drawString("Monde : " + currentWorld + "/" + MAX_WORLDS + "  |  Vague : " + currentWave + "/" + WAVES_PER_WORLD, 15, 55);

        String etatVague;
        if (allWavesClearedInWorld && currentWorld < MAX_WORLDS) {
            etatVague = "Vagues terminées ! Prends le portail";
        } else if (mobs.isEmpty() && currentWave < WAVES_PER_WORLD) {
            etatVague = "Prochaine vague...";
        } else {
            etatVague = "Monstres restants : " + mobs.size();
        }
        g2.drawString(etatVague, 15, 75);

        String ammoText = player.isReloading()
            ? "Rechargement... (" + player.getAmmoInMag() + "/" + player.getReserveAmmo() + ")"
            : "Munitions : " + player.getAmmoInMag() + " / " + player.getReserveAmmo();
        g2.drawString(ammoText, 15, 95);

        if (gameOver || victory) {
            g2.setColor(new Color(0, 0, 0, 190));
            g2.fillRect(0, 0, viewW, viewH);

            g2.setFont(new Font("Arial", Font.BOLD, 38));
            g2.setColor(victory ? new Color(231, 76, 60) : new Color(231, 76, 60));
            String endTitle = victory ? "LA LACÉRATION MALÉFIQUE" : "tU n'Es pAS moRT...";
            FontMetrics titleFm = g2.getFontMetrics();
            g2.drawString(endTitle, (viewW - titleFm.stringWidth(endTitle)) / 2, viewH / 2 - 10);

            g2.setFont(new Font("Arial", Font.PLAIN, 16));
            g2.setColor(Color.WHITE);
            String restartMsg = "Appuie sur R pour te réveiller de nouveau";
            FontMetrics subFm = g2.getFontMetrics();
            g2.drawString(restartMsg, (viewW - subFm.stringWidth(restartMsg)) / 2, viewH / 2 + 30);
        }

        if (dialogueBox != null) {
            dialogueBox.draw(g2, viewW, viewH);
        }
    }
}