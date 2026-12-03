package fr.ul.acl.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.net.URL;
import javax.imageio.ImageIO;

public class Projectile {
    private static BufferedImage sharedSprite;
    private static boolean spriteLoaded = false;

    private double x;
    private double y;
    private final double vx;
    private final double vy;
    private final int damage;
    private final int size = 14;
    private boolean active = true;

    public Projectile(double startX, double startY, double targetX, double targetY, double speed, int damage) {
        ensureSpriteLoaded();
        this.x = startX;
        this.y = startY;
        this.damage = damage;

        double dx = targetX - startX;
        double dy = targetY - startY;
        double dist = Math.hypot(dx, dy);
        if (dist < 0.0001) {
            dx = 0.0;
            dy = -1.0;
            dist = 1.0;
        }
        this.vx = (dx / dist) * speed;
        this.vy = (dy / dist) * speed;
    }

    private static void ensureSpriteLoaded() {
        if (spriteLoaded) {
            return;
        }
        spriteLoaded = true;
        try {
            URL url = Projectile.class.getResource("/imagesSons/munition.png");
            if (url != null) {
                sharedSprite = ImageIO.read(url);
            } else {
                System.err.println("⚠️ Munition introuvable : /imagesSons/munition.png");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void update(int mapWidth, int mapHeight, GameWorld world) {
        if (!active) {
            return;
        }

        x += vx;
        y += vy;

        if (x < 0 || x > mapWidth || y < 0 || y > mapHeight) {
            active = false;
            return;
        }

        if (world != null && world.checkCollision(getBounds())) {
            active = false;
        }
    }

    public void draw(Graphics2D g2) {
        if (!active) {
            return;
        }

        double angle = Math.atan2(vy, vx) + Math.PI / 2;
        AffineTransform old = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(angle);

        if (sharedSprite != null) {
            int drawW = 24;
            int drawH = 14;
            g2.drawImage(sharedSprite, -drawW / 2, -drawH / 2, drawW, drawH, null);
        } else {
            g2.setColor(Color.YELLOW);
            g2.fillOval(-size / 2, -size / 2, size, size);
        }

        g2.setTransform(old);
    }

    public Rectangle getBounds() {
        return new Rectangle((int) (x - size / 2.0), (int) (y - size / 2.0), size, size);
    }

    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        this.active = false;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public int getDamage() {
        return damage;
    }
}