package fr.ul.acl.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class Mob {
    public enum ZombieType {
        STANDARD,
        RAPIDE_FRAGILE
    }

    private Clip hurtSoundClip;

    private final ZombieType type;
    private double x, y;
    private double targetX, targetY;
    private final double speed;
    private final int attackDamage;
    private int changeDirectionCooldown = 0;
    private double aimAngle = 0.0;

    private final int size = 64;
    private final int maxHp;
    private int hp;
    private int hurtFlashTimer = 0;

    private final ArrayList<BufferedImage> walkSprites = new ArrayList<>();
    private final ArrayList<BufferedImage> attackSprites = new ArrayList<>();
    private boolean isAttacking = false;
    private int animIndex = 0;
    private int animTimer = 0;
    private int attackAnimTicksLeft = 0;
    private int attackCooldown = 0;
    private final int attackCooldownDuration = 35;

    public Mob(double startX, double startY) {
        this(startX, startY, 60, 1.7, ZombieType.STANDARD);
    }

    public Mob(double startX, double startY, int maxHp, double speed) {
        this(startX, startY, maxHp, speed, ZombieType.STANDARD);
    }

    public Mob(double startX, double startY, int baseHp, double baseSpeed, ZombieType type) {
        this.type = type != null ? type : ZombieType.STANDARD;
        this.x = startX;
        this.y = startY;
        this.targetX = startX;
        this.targetY = startY;

        if (this.type == ZombieType.RAPIDE_FRAGILE) {
            this.maxHp = Math.max(15, (int) Math.round(baseHp * 0.55));
            this.speed = baseSpeed * 1.45;
            this.attackDamage = 35;
        } else {
            this.maxHp = Math.max(1, baseHp);
            this.speed = baseSpeed;
            this.attackDamage = 20;
        }
        this.hp = this.maxHp;

        loadSprites();
        loadHurtSound();
    }

    private void loadSprites() {
        String prefix = (type == ZombieType.RAPIDE_FRAGILE) ? "zombie2" : "zombie";
        String[] walkFiles = {
            "/imagesSons/" + prefix + "_walk_01.png",
            "/imagesSons/" + prefix + "_walk_02.png",
            "/imagesSons/" + prefix + "_walk_03.png"
        };
        String[] attackFiles = {
            "/imagesSons/" + prefix + "_attack_01.png",
            "/imagesSons/" + prefix + "_attack_02.png",
            "/imagesSons/" + prefix + "_attack_03.png"
        };

        for (String path : walkFiles) {
            try {
                URL url = getClass().getResource(path);
                if (url != null) {
                    walkSprites.add(makeWhiteTransparent(ImageIO.read(url)));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        for (String path : attackFiles) {
            try {
                URL url = getClass().getResource(path);
                if (url != null) {
                    attackSprites.add(makeWhiteTransparent(ImageIO.read(url)));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void loadHurtSound() {
        try {
            URL url = getClass().getResource("/imagesSons/zombie_hurt.wav");
            if (url != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
                hurtSoundClip = AudioSystem.getClip();
                hurtSoundClip.open(audioIn);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void playHurtSound() {
        if (hurtSoundClip == null || !hurtSoundClip.isOpen()) {
            return;
        }
        if (hurtSoundClip.isRunning()) {
            hurtSoundClip.stop();
        }
        hurtSoundClip.setFramePosition(0);
        hurtSoundClip.start();
    }

    private BufferedImage makeWhiteTransparent(BufferedImage img) {
        BufferedImage result = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < img.getHeight(); py++) {
            for (int px = 0; px < img.getWidth(); px++) {
                int argb = img.getRGB(px, py);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                result.setRGB(px, py, (r > 240 && g > 240 && b > 240) ? 0x00000000 : argb);
            }
        }
        return result;
    }

    public ZombieType getType() {
        return type;
    }

    public int getAttackDamage() {
        return attackDamage;
    }

    public boolean canAttack() {
        return attackCooldown <= 0;
    }

    public void triggerAttack() {
        attackCooldown = attackCooldownDuration;
        if (!attackSprites.isEmpty()) {
            isAttacking = true;
            animIndex = 0;
            animTimer = 0;
            attackAnimTicksLeft = attackSprites.size() * 6;
        }
    }

    public void update(double playerX, double playerY, int mapWidth, int mapHeight, GameWorld world) {
        if (hurtFlashTimer > 0) hurtFlashTimer--;
        if (attackCooldown > 0) attackCooldown--;

        if (attackAnimTicksLeft > 0) {
            attackAnimTicksLeft--;
            isAttacking = true;
            if (attackAnimTicksLeft == 0) {
                isAttacking = false;
                animIndex = 0;
                animTimer = 0;
            }
        } else {
            isAttacking = false;
        }

        double distToPlayer = Math.hypot(playerX - x, playerY - y);
        double aggroRange = (type == ZombieType.RAPIDE_FRAGILE) ? 420 : 350;
        double dx = 0, dy = 0;

        double angleToPlayer = Math.atan2(playerY - y, playerX - x);
        aimAngle = angleToPlayer;

        if (distToPlayer < aggroRange) {
            double chaseFactor = (type == ZombieType.RAPIDE_FRAGILE) ? 1.55 : 1.4;
            dx = Math.cos(angleToPlayer) * (speed * chaseFactor);
            dy = Math.sin(angleToPlayer) * (speed * chaseFactor);
        } else {
            changeDirectionCooldown--;
            if (changeDirectionCooldown <= 0) {
                double angle = Math.random() * 2 * Math.PI;
                double distance = 60 + Math.random() * 120;
                targetX = Math.max(size, Math.min(mapWidth - size, x + Math.cos(angle) * distance));
                targetY = Math.max(size, Math.min(mapHeight - size, y + Math.sin(angle) * distance));
                changeDirectionCooldown = 150;
            }

            double dirX = targetX - x;
            double dirY = targetY - y;
            double dist = Math.hypot(dirX, dirY);
            if (dist > 2) {
                dx = (dirX / dist) * speed;
                dy = (dirY / dist) * speed;
            }
        }

        ArrayList<BufferedImage> activeList = isAttacking ? attackSprites : walkSprites;
        if (activeList.size() > 1 && (isAttacking || Math.abs(dx) > 0.1 || Math.abs(dy) > 0.1)) {
            animTimer++;
            int frameDuration = isAttacking ? 6 : (type == ZombieType.RAPIDE_FRAGILE ? 8 : 12);
            if (animTimer >= frameDuration) {
                animTimer = 0;
                if (isAttacking) {
                    animIndex = Math.min(activeList.size() - 1, animIndex + 1);
                } else {
                    animIndex = (animIndex + 1) % activeList.size();
                }
            }
        } else if (!isAttacking) {
            animIndex = 0;
        }

        double nextX = Math.max(size / 2, Math.min(x + dx, mapWidth - size / 2));
        Rectangle hitX = new Rectangle((int) (nextX - size / 2), (int) (y - size / 2), size, size);
        if (!world.checkCollision(hitX)) {
            x = nextX;
        }

        double nextY = Math.max(size / 2, Math.min(y + dy, mapHeight - size / 2));
        Rectangle hitY = new Rectangle((int) (x - size / 2), (int) (nextY - size / 2), size, size);
        if (!world.checkCollision(hitY)) {
            y = nextY;
        }
    }

    public void takeDamage(int amount, double attackerX, double attackerY, GameWorld world, int mapWidth, int mapHeight) {
        hp = Math.max(0, hp - amount);
        hurtFlashTimer = 8;
        playHurtSound();
        double angle = Math.atan2(y - attackerY, x - attackerX);
        double kbFactor = (type == ZombieType.RAPIDE_FRAGILE) ? 32.0 : 25.0;
        double kbX = Math.max(size / 2, Math.min(x + Math.cos(angle) * kbFactor, mapWidth - size / 2));
        double kbY = Math.max(size / 2, Math.min(y + Math.sin(angle) * kbFactor, mapHeight - size / 2));
        if (!world.checkCollision(new Rectangle((int) (kbX - size / 2), (int) (y - size / 2), size, size))) {
            x = kbX;
        }
        if (!world.checkCollision(new Rectangle((int) (x - size / 2), (int) (kbY - size / 2), size, size))) {
            y = kbY;
        }
    }

    public void takeDamage(int amount, double attackerX, double attackerY) {
        hp = Math.max(0, hp - amount);
        hurtFlashTimer = 8;
        playHurtSound();
        double angle = Math.atan2(y - attackerY, x - attackerX);
        double kbFactor = (type == ZombieType.RAPIDE_FRAGILE) ? 32.0 : 25.0;
        x += Math.cos(angle) * kbFactor;
        y += Math.sin(angle) * kbFactor;
    }

    public void draw(Graphics2D g2) {
        int drawX = (int) (x - size / 2);
        int drawY = (int) (y - size / 2);

        ArrayList<BufferedImage> activeList = isAttacking ? attackSprites : walkSprites;

        AffineTransform oldTransform = g2.getTransform();
        g2.rotate(aimAngle + Math.PI / 2, x, y);

        if (!activeList.isEmpty()) {
            BufferedImage current = activeList.get(animIndex % activeList.size());
            g2.drawImage(current, drawX, drawY, size, size, null);
            if (hurtFlashTimer > 0) {
                g2.setColor(new Color(255, 50, 50, 120));
                g2.fillOval(drawX + 8, drawY + 8, size - 16, size - 16);
            }
        } else {
            Color fallback = (type == ZombieType.RAPIDE_FRAGILE) ? new Color(230, 126, 34) : new Color(46, 125, 50);
            g2.setColor(hurtFlashTimer > 0 ? Color.WHITE : fallback);
            g2.fillOval(drawX + 8, drawY + 8, size - 16, size - 16);
            g2.setColor(Color.RED);
            g2.fillOval(drawX + 20, drawY + 22, 7, 7);
            g2.fillOval(drawX + 37, drawY + 22, 7, 7);
        }

        g2.setTransform(oldTransform);

        double ratio = Math.max(0.0, Math.min(1.0, (double) hp / maxHp));
        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(drawX + 6, drawY - 10, size - 12, 6);
        g2.setColor(ratio > 0.5 ? Color.GREEN : (ratio > 0.25 ? Color.ORANGE : Color.RED));
        int hpWidth = (int) ((size - 12) * ratio);
        g2.fillRect(drawX + 6, drawY - 10, hpWidth, 6);
    }

    public boolean isDead() {
        return hp <= 0;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) (x - size / 2), (int) (y - size / 2), size, size);
    }
}