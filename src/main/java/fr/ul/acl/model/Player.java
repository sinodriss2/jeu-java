package fr.ul.acl.model;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.List;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class Player {
    private double x, y;
    private final int size;

    private int hp = 100;
    private int maxHp = 100;
    private int invulnerabilityTimer = 0;

    // Armes et Sprites
    public enum WeaponType { MAINS_NUES, COUTEAU, ARME_A_FEU }
    private WeaponType currentWeapon = WeaponType.MAINS_NUES;

    // Sprites Mains Nues (2 debout, 3 marche, 3 attaque)
    private BufferedImage[] standFrames = new BufferedImage[2];
    private BufferedImage[] walkFrames = new BufferedImage[3];
    private BufferedImage[] punchAttackFrames = new BufferedImage[3];

    // Sprites Couteau (2 debout, 3 marche, 3 attaque)
    private BufferedImage[] knifeStandFrames = new BufferedImage[2];
    private BufferedImage[] knifeWalkFrames = new BufferedImage[3];
    private BufferedImage[] knifeAttackFrames = new BufferedImage[3];

    // Sprites Arme à feu (2 debout, 3 marche, 3 tir debout, 3 rechargement)
    private BufferedImage[] gunStandFrames = new BufferedImage[2];
    private BufferedImage[] gunWalkFrames = new BufferedImage[3];
    private BufferedImage[] gunShootFrames = new BufferedImage[3];
    private BufferedImage[] gunReloadFrames = new BufferedImage[3];

    private Clip shootSoundClip;
    private Clip hurtSoundClip;
    private Clip reloadSoundClip;

    private final int[] walkSequence = {0, 1, 2, 1};
    private int animTick = 0;
    private int currentAnimIndex = 0;

    // État attaque corps-à-corps (3 frames rapides : mains nues ou couteau)
    private boolean isAttacking = false;
    private int attackAnimTimer = 0;
    private final int punchAttackTotalTicks = 6; // 2 ticks * 3 frames
    private final int knifeAttackTotalTicks = 6; // 2 ticks * 3 frames

    // État tir arme à feu (3 frames rapides, indépendant du déplacement)
    private boolean isShootingGun = false;
    private int gunShootTimer = 0;
    private int gunCooldownTimer = 0;
    private final int gunShootTotalTicks = 6; // 2 ticks * 3 frames pour une animation vive
    private final int gunCooldownTicks = 2;    // Cadence de tir rapide entre deux coups

    // Munitions et rechargement (3 frames)
    private final int magazineSize = 12;
    private int ammoInMag = 12;
    private int reserveAmmo = 36;
    private boolean isReloading = false;
    private int reloadTimer = 0;
    private final int reloadTotalTicks = 18; // 6 ticks par frame sur 3 frames

    // Dash
    private boolean isDashing = false;
    private int dashDurationTimer = 0;
    private int dashCooldownTimer = 0;
    private double dashDx = 0, dashDy = 0;

    private int lives = 3;

    public Player(double startX, double startY, int size) {
        this.x = startX;
        this.y = startY;
        this.size = size;
        loadAssets();
        loadShootSound();
        loadHurtSound();
        loadReloadSound();
    }

    private BufferedImage loadSprite(String path) {
        try {
            URL url = getClass().getResource(path);
            if (url != null) {
                return ImageIO.read(url);
            }
            System.err.println("⚠️ Sprite introuvable : " + path);
        } catch (Exception e) {
            System.err.println("⚠️ Erreur chargement sprite : " + path);
        }
        return null;
    }

    private void loadAssets() {
        try {
            // Mains Nues
            standFrames[0] = loadSprite("/imagesSons/man_standing_01.png");
            standFrames[1] = loadSprite("/imagesSons/man_standing_02.png");
            walkFrames[0] = loadSprite("/imagesSons/man_walking_0001.png");
            walkFrames[1] = loadSprite("/imagesSons/man_walking_0002.png");
            walkFrames[2] = loadSprite("/imagesSons/man_walking_0003.png");
            punchAttackFrames[0] = loadSprite("/imagesSons/man_attack_01.png");
            punchAttackFrames[1] = loadSprite("/imagesSons/man_attack_02.png");
            punchAttackFrames[2] = loadSprite("/imagesSons/man_attack_03.png");

            // Couteau
            knifeStandFrames[0] = loadSprite("/imagesSons/knife_stand_01.png");
            knifeStandFrames[1] = loadSprite("/imagesSons/knife_stand_02.png");
            knifeWalkFrames[0] = loadSprite("/imagesSons/knife_walk_0001.png");
            knifeWalkFrames[1] = loadSprite("/imagesSons/knife_walk_0002.png");
            knifeWalkFrames[2] = loadSprite("/imagesSons/knife_walk_0003.png");
            knifeAttackFrames[0] = loadSprite("/imagesSons/knife_attack_01.png");
            knifeAttackFrames[1] = loadSprite("/imagesSons/knife_attack_02.png");
            knifeAttackFrames[2] = loadSprite("/imagesSons/knife_attack_03.png");

            // Arme à feu (2 debout, 3 marche, 3 tir debout, 3 rechargement)
            gunStandFrames[0] = loadSprite("/imagesSons/man_standing_gun_0001.png");
            gunStandFrames[1] = loadSprite("/imagesSons/man_standing_gun_0002.png");
            gunWalkFrames[0] = loadSprite("/imagesSons/man_walking_gun_0001.png");
            gunWalkFrames[1] = loadSprite("/imagesSons/man_walking_gun_0002.png");
            gunWalkFrames[2] = loadSprite("/imagesSons/man_walking_gun_0003.png");
            gunShootFrames[0] = loadSprite("/imagesSons/man_standing_shooting_0001.png");
            gunShootFrames[1] = loadSprite("/imagesSons/man_standing_shooting_0002.png");
            gunShootFrames[2] = loadSprite("/imagesSons/man_standing_shooting_0003.png");
            gunReloadFrames[0] = loadSprite("/imagesSons/man_reloading_gun_01.png");
            gunReloadFrames[1] = loadSprite("/imagesSons/man_reloading_gun_02.png");
            gunReloadFrames[2] = loadSprite("/imagesSons/man_reloading_gun_03.png");

            System.out.println("✅ Sprites et armes chargés avec succès !");
        } catch (Exception e) {
            System.err.println("⚠️ Attention : Certains sprites d'armes manquent ou ont un nom différent.");
        }
    }

    private void loadShootSound() {
        try {
            URL url = getClass().getResource("/imagesSons/tir_arme.wav");
            if (url != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
                shootSoundClip = AudioSystem.getClip();
                shootSoundClip.open(audioIn);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void playShootSound() {
        if (shootSoundClip == null || !shootSoundClip.isOpen()) {
            return;
        }
        if (shootSoundClip.isRunning()) {
            shootSoundClip.stop();
        }
        shootSoundClip.setFramePosition(0);
        shootSoundClip.start();
    }

    private void loadHurtSound() {
        try {
            URL url = getClass().getResource("/imagesSons/man_hurt.wav");
            if (url != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
                hurtSoundClip = AudioSystem.getClip();
                hurtSoundClip.open(audioIn);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadReloadSound() {
        try {
            URL url = getClass().getResource("/imagesSons/gun_reload.wav");
            if (url != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
                reloadSoundClip = AudioSystem.getClip();
                reloadSoundClip.open(audioIn);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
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

    public void switchWeapon() {
        if (isReloading) {
            return;
        }
        currentWeapon = switch (currentWeapon) {
            case MAINS_NUES -> WeaponType.COUTEAU;
            case COUTEAU -> WeaponType.ARME_A_FEU;
            case ARME_A_FEU -> WeaponType.MAINS_NUES;
        };
        isAttacking = false;
        attackAnimTimer = 0;
        System.out.println("🔫 Arme équipée : " + currentWeapon);
    }

    public void attack() {
        if (currentWeapon == WeaponType.COUTEAU) {
            isAttacking = true;
            attackAnimTimer = knifeAttackTotalTicks;
            System.out.println("🔪 COUP DE COUTEAU !");
        } else if (currentWeapon == WeaponType.MAINS_NUES) {
            isAttacking = true;
            attackAnimTimer = punchAttackTotalTicks;
            System.out.println("👊 COUP DE POING !");
        }
    }

    public void startReload() {
        if (isReloading) {
            return;
        }
        if (ammoInMag >= magazineSize || reserveAmmo <= 0) {
            return;
        }
        isReloading = true;
        reloadTimer = reloadTotalTicks;
        isShootingGun = false;
        gunShootTimer = 0;
        playSoundClip(reloadSoundClip);
    }

    public void addAmmo(int amount) {
        if (amount > 0) {
            reserveAmmo += amount;
            if (!isReloading && ammoInMag == 0 && currentWeapon == WeaponType.ARME_A_FEU) {
                startReload();
            }
        }
    }

    public int getAmmoInMag() { return ammoInMag; }
    public int getMagazineSize() { return magazineSize; }
    public int getReserveAmmo() { return reserveAmmo; }
    public boolean isReloading() { return isReloading; }

    public void shootGun(double worldTargetX, double worldTargetY, List<Projectile> projectiles) {
        if (currentWeapon != WeaponType.ARME_A_FEU) {
            return;
        }

        if (isReloading || gunCooldownTimer > 0) {
            return;
        }

        if (ammoInMag <= 0) {
            startReload();
            return;
        }

        ammoInMag--;
        isShootingGun = true;
        gunShootTimer = gunShootTotalTicks;
        gunCooldownTimer = gunCooldownTicks;
        playShootSound();

        double angle = Math.atan2(worldTargetY - y, worldTargetX - x);
        double muzzleOffset = size * 0.45;
        double spawnX = x + Math.cos(angle) * muzzleOffset;
        double spawnY = y + Math.sin(angle) * muzzleOffset;

        double bulletSpeed = 28.0;
        int bulletDamage = 25;
        projectiles.add(new Projectile(spawnX, spawnY, worldTargetX, worldTargetY, bulletSpeed, bulletDamage));

        if (ammoInMag == 0 && reserveAmmo > 0) {
            startReload();
        }
    }

    public void startDash(double currentDx, double currentDy) {
        if (dashCooldownTimer == 0 && !isDashing) {
            if (currentDx == 0 && currentDy == 0) {
                dashDx = 0; dashDy = -1;
            } else {
                double length = Math.hypot(currentDx, currentDy);
                dashDx = currentDx / length;
                dashDy = currentDy / length;
            }
            isDashing = true;
            dashDurationTimer = 12;
            dashCooldownTimer = 45;
        }
    }

    public void updateAnimation(boolean isMoving) {
        if (invulnerabilityTimer > 0) invulnerabilityTimer--;

        if (isDashing) {
            dashDurationTimer--;
            if (dashDurationTimer <= 0) isDashing = false;
        }
        if (dashCooldownTimer > 0) dashCooldownTimer--;

        if (isAttacking) {
            attackAnimTimer--;
            if (attackAnimTimer <= 0) {
                isAttacking = false;
                attackAnimTimer = 0;
            }
        }

        if (gunCooldownTimer > 0) {
            gunCooldownTimer--;
        }

        if (isShootingGun) {
            gunShootTimer--;
            if (gunShootTimer <= 0) {
                isShootingGun = false;
                gunShootTimer = 0;
            }
        }

        if (isReloading) {
            reloadTimer--;
            if (reloadTimer <= 0) {
                int needed = magazineSize - ammoInMag;
                int loaded = Math.min(needed, reserveAmmo);
                ammoInMag += loaded;
                reserveAmmo -= loaded;
                isReloading = false;
                reloadTimer = 0;
            }
        }

        animTick++;
        if (animTick >= 10) {
            animTick = 0;
            currentAnimIndex++;
        }

        if (isMoving) {
            currentAnimIndex %= walkSequence.length;
        } else {
            currentAnimIndex %= standFrames.length;
        }
    }

    public void draw(Graphics2D g2, boolean isMoving, int mouseX, int mouseY, double cameraX, double cameraY) {
        BufferedImage currentFrameImage = null;

        if (isAttacking && currentWeapon == WeaponType.COUTEAU) {
            int elapsed = knifeAttackTotalTicks - attackAnimTimer;
            int attackIndex = Math.min(2, elapsed / 2); // 0, 1, 2 (2 ticks par frame)
            currentFrameImage = knifeAttackFrames[attackIndex];
        } else if (isAttacking && currentWeapon == WeaponType.MAINS_NUES) {
            int elapsed = punchAttackTotalTicks - attackAnimTimer;
            int punchIndex = Math.min(2, elapsed / 2); // 0, 1, 2 (2 ticks par frame)
            currentFrameImage = punchAttackFrames[punchIndex];
            if (currentFrameImage == null) {
                int fallbackIndex = isMoving
                    ? walkSequence[currentAnimIndex % walkSequence.length]
                    : currentAnimIndex % standFrames.length;
                currentFrameImage = isMoving ? walkFrames[fallbackIndex] : standFrames[fallbackIndex];
            }
        } else if (currentWeapon == WeaponType.ARME_A_FEU) {
            if (isReloading) {
                int elapsed = reloadTotalTicks - reloadTimer;
                int ticksPerFrame = Math.max(1, reloadTotalTicks / 3);
                int reloadIndex = Math.min(2, elapsed / ticksPerFrame);
                currentFrameImage = gunReloadFrames[reloadIndex];
            } else if (isShootingGun) {
                int elapsed = gunShootTotalTicks - gunShootTimer;
                int shootIndex = Math.min(2, elapsed / 2); // 2 ticks par frame : 0, 1, 2
                currentFrameImage = gunShootFrames[shootIndex];
            } else if (isMoving) {
                int frameIndex = walkSequence[currentAnimIndex % walkSequence.length]; // 3 frames
                currentFrameImage = gunWalkFrames[frameIndex];
            } else {
                int frameIndex = currentAnimIndex % gunStandFrames.length; // 2 frames
                currentFrameImage = gunStandFrames[frameIndex];
            }
        } else if (currentWeapon == WeaponType.COUTEAU) {
            if (isMoving) {
                int frameIndex = walkSequence[currentAnimIndex % walkSequence.length];
                currentFrameImage = knifeWalkFrames[frameIndex];
            } else {
                int frameIndex = currentAnimIndex % knifeStandFrames.length;
                currentFrameImage = knifeStandFrames[frameIndex];
            }
        } else {
            if (isMoving) {
                int frameIndex = walkSequence[currentAnimIndex % walkSequence.length];
                currentFrameImage = walkFrames[frameIndex];
            } else {
                int frameIndex = currentAnimIndex % standFrames.length;
                currentFrameImage = standFrames[frameIndex];
            }
        }

        double playerScreenX = x + cameraX;
        double playerScreenY = y + cameraY;
        double angle = Math.atan2(mouseY - playerScreenY, mouseX - playerScreenX) + Math.PI / 2;

        Graphics2D g2d = (Graphics2D) g2.create();
        g2d.translate(x, y);
        g2d.rotate(angle);

        if (isDashing) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
        }

        if (currentFrameImage != null) {
            g2d.drawImage(currentFrameImage, -size / 2, -size / 2, size, size, null);
        } else {
            g2d.setColor(Color.RED);
            g2d.fillRect(-size / 2, -size / 2, size, size);
        }
        g2d.dispose();
    }

    public boolean isDashing() { return isDashing; }
    public double getDashDx() { return dashDx; }
    public double getDashDy() { return dashDy; }
    public double getX() { return x; }
    public void setX(double x) { this.x = x; }
    public double getY() { return y; }
    public void setY(double y) { this.y = y; }
    public Rectangle getBounds() {
        return new Rectangle((int)(x - size / 2), (int)(y - size / 2), size, size);
    }
    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
    public void takeDamage(int amount) {
        if (invulnerabilityTimer == 0 && !isDashing) {
            this.hp = Math.max(0, this.hp - amount);
            this.invulnerabilityTimer = 45;
            playSoundClip(hurtSoundClip);
        }
    }
    public void resetHp() {
        this.hp = maxHp;
        this.invulnerabilityTimer = 0;
    }
    public WeaponType getCurrentWeapon() { return currentWeapon; }
    public void heal(int amount) { this.hp = Math.min(maxHp, this.hp + amount); }
    public int getLives() { return lives; }
    public void loseLife() { this.lives = Math.max(0, this.lives - 1); }
    public void resetAll() {
        this.lives = 3;
        this.hp = this.maxHp;
        this.invulnerabilityTimer = 0;
        this.ammoInMag = this.magazineSize;
        this.reserveAmmo = 36;
        this.isReloading = false;
        this.reloadTimer = 0;
        this.isShootingGun = false;
        this.gunShootTimer = 0;
        this.gunCooldownTimer = 0;
        this.isAttacking = false;
        this.attackAnimTimer = 0;
    }
}