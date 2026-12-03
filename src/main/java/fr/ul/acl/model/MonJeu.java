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
    private final int WAVES_PER_WORLD = 1;

    private int currentWorld = 1;
    private int currentWave = 1;
    private int waveDelayTimer = 0;
    private boolean allWavesClearedInWorld = false;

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
    private boolean isWalkingSoundPlaying = false;

    public MonJeu() {
        setPreferredSize(new Dimension(WINDOW_WIDTH, WINDOW_HEIGHT));
        setFocusable(true);

        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (dialogueBox != null && dialogueBox.isActive()) {
                    if (e.getButton() == java.awt.event.MouseEvent.BUTTON1) {
                        dialogueBox.advanceOrSkip();
                    }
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
                    if (e.getKeyCode() == KeyEvent.VK_SPACE || e.getKeyCode() == KeyEvent.VK_ENTER) {
                        dialogueBox.advanceOrSkip();
                    }
                    return;
                }
                if (menu.isActive()) {
                    menu.handleKeyPressed(e.getKeyCode());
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
                try {
                    FloatControl gainControl =
                        (FloatControl) musicClip.getControl(FloatControl.Type.MASTER_GAIN);
                    gainControl.setValue(-15.0f);
                } catch (Exception ignored) {
                }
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
        double fastChance = (waveNumber >= 2) ? Math.min(0.75, 0.30 + (worldNumber - 1) * 0.10 + (waveNumber - 2) * 0.10) : 0.0;

        for (int i = 0; i < mobCount; i++) {
            Point spawnPos = findRandomSpawnPoint(220.0);
            Mob.ZombieType type = (random.nextDouble() < fastChance)
                ? Mob.ZombieType.RAPIDE_FRAGILE
                : Mob.ZombieType.STANDARD;
            mobs.add(new Mob(spawnPos.x, spawnPos.y, baseHp, baseSpeed, type));
        }

        System.out.println("🌊 Monde " + worldNumber + "/" + MAX_WORLDS + " - Vague " + waveNumber + "/" + WAVES_PER_WORLD + " (" + mobCount + " monstres)");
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

    private void handlePlayerAttack() {
        System.out.println("🖱️ Clic gauche -> arme = " + player.getCurrentWeapon());
        double cameraX = getClampedCameraX();
        double cameraY = getClampedCameraY();

        if (player.getCurrentWeapon() == Player.WeaponType.COUTEAU) {
            if (knifeSoundClip != null) {
                if (knifeSoundClip.isRunning()) {
                    knifeSoundClip.stop();
                }
                knifeSoundClip.setFramePosition(0);
                knifeSoundClip.start();
            }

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
        double rawCameraX = (WINDOW_WIDTH / 2.0) - player.getX();
        double minCameraX = Math.min(0.0, WINDOW_WIDTH - MAP_WIDTH);
        return Math.max(minCameraX, Math.min(0.0, rawCameraX));
    }

    private double getClampedCameraY() {
        double rawCameraY = (WINDOW_HEIGHT / 2.0) - player.getY();
        double minCameraY = Math.min(0.0, WINDOW_HEIGHT - MAP_HEIGHT);
        return Math.max(minCameraY, Math.min(0.0, rawCameraY));
    }

    private void restartGame() {
        gameOver = false;
        victory = false;
        isDying = false;
        deathAnimTimer = 0;
        portalCooldown = 0;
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
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        requestFocusInWindow();
    }

    private void updateGame() {
        if (menu.isActive() || gameOver || victory) {
            stopWalkSound();
            return;
        }

        if (dialogueBox != null && dialogueBox.isActive()) {
            stopWalkSound();
            dialogueBox.update();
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

        double dx = 0, dy = 0;
        if (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_Z)) { dy -= speed; }
        if (pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S)) { dy += speed; }
        if (pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_Q)) { dx -= speed; }
        if (pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D)) { dx += speed; }

        if (dx != 0 && dy != 0) {
            dx *= 0.7071;
            dy *= 0.7071;
        }

        if (pressedKeys.contains(KeyEvent.VK_SPACE)) {
            player.startDash(dx, dy);
        }

        if (player.isDashing()) {
            double dashSpeed = speed * 3.5;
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
                    if (currentWave == WAVES_PER_WORLD) {
                        dialogueBox.startDialogue(List.of("Attention : dernière vague du monde " + currentWorld + " !"));
                    }
                }
            } else {
                allWavesClearedInWorld = true;
                if (currentWorld < MAX_WORLDS) {
                    portal.setVisible(true);
                } else {
                    victory = true;
                }
            }
        }

        if (portalCooldown == 0 && portal.isVisible() && portal.checkCollision(player.getBounds())) {
            if (currentWorld < MAX_WORLDS) {
                portalCooldown = 30;
                startWorld(currentWorld + 1);
            } else {
                victory = true;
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

        if (menu.isActive()) {
            menu.draw(g2, WINDOW_WIDTH, WINDOW_HEIGHT);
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
            g2.fillRect(0, 0, WINDOW_WIDTH, WINDOW_HEIGHT);

            g2.setFont(new Font("Arial", Font.BOLD, 38));
            g2.setColor(victory ? new Color(46, 204, 113) : new Color(231, 76, 60));
            g2.drawString(victory ? "VICTOIRE !" : "GAME OVER", WINDOW_WIDTH / 2 - 110, WINDOW_HEIGHT / 2 - 10);

            g2.setFont(new Font("Arial", Font.PLAIN, 16));
            g2.setColor(Color.WHITE);
            g2.drawString("Appuie sur R pour recommencer depuis le début", WINDOW_WIDTH / 2 - 165, WINDOW_HEIGHT / 2 + 30);
        }

        if (dialogueBox != null) {
            dialogueBox.draw(g2, WINDOW_WIDTH, WINDOW_HEIGHT);
        }
    }
}