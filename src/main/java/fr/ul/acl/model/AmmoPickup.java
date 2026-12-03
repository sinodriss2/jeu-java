package fr.ul.acl.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.net.URL;
import javax.imageio.ImageIO;

public class AmmoPickup {
    private final double x;
    private final double y;
    private final int size = 28;
    private final int ammoAmount;
    private BufferedImage sprite;

    public AmmoPickup(double x, double y, int ammoAmount) {
        this.x = x;
        this.y = y;
        this.ammoAmount = ammoAmount;
        loadSprite();
    }

    private void loadSprite() {
        try {
            URL url = getClass().getResource("/imagesSons/ammo_box.png");
            if (url != null) {
                sprite = ImageIO.read(url);
            }
        } catch (Exception ignored) {
        }
    }

    public void draw(Graphics2D g2) {
        int drawX = (int) (x - size / 2.0);
        int drawY = (int) (y - size / 2.0);

        if (sprite != null) {
            g2.drawImage(sprite, drawX, drawY, size, size, null);
        } else {
            g2.setColor(new Color(241, 196, 15));
            g2.fillRect(drawX, drawY, size, size);
            g2.setColor(new Color(44, 62, 80));
            g2.drawRect(drawX, drawY, size, size);
            g2.fillRect(drawX + 6, drawY + 11, size - 12, 5);
        }
    }

    public Rectangle getBounds() {
        return new Rectangle((int) (x - size / 2.0), (int) (y - size / 2.0), size, size);
    }

    public int getAmmoAmount() {
        return ammoAmount;
    }
}