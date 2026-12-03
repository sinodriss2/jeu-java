package fr.ul.acl.model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.ArrayList;
import javax.imageio.ImageIO;

public class Portal {
    private final double x;
    private final double y;
    private final int width;
    private final int height;
    private final int targetWorld;
    private final double targetX;
    private final double targetY;
    private boolean visible;

    private final ArrayList<BufferedImage> frames = new ArrayList<>();
    private int animTimer = 0;
    private int animIndex = 0;
    private final int frameDuration = 7;

    public Portal(double x, double y, int width, int height, int targetWorld, double targetX, double targetY, boolean visible) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.targetWorld = targetWorld;
        this.targetX = targetX;
        this.targetY = targetY;
        this.visible = visible;
        loadFrames();
    }

    private void loadFrames() {
        String[] paths = {
            "/imagesSons/portail_0001.png",
            "/imagesSons/portail_0002.png",
            "/imagesSons/portail_0003.png",
            "/imagesSons/portail_0004.png"
        };

        for (String path : paths) {
            try {
                URL url = getClass().getResource(path);
                if (url != null) {
                    frames.add(makeWhiteTransparent(ImageIO.read(url)));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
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

    public void update() {
        if (!visible) {
            animTimer = 0;
            animIndex = 0;
            return;
        }
        if (frames.size() > 1) {
            animTimer++;
            if (animTimer >= frameDuration) {
                animTimer = 0;
                animIndex = (animIndex + 1) % frames.size();
            }
        }
    }

    public void draw(Graphics2D g2) {
        if (!visible) {
            return;
        }

        int drawX = (int) (x - width / 2.0);
        int drawY = (int) (y - height / 2.0);

        if (!frames.isEmpty()) {
            BufferedImage current = frames.get(animIndex % frames.size());
            g2.drawImage(current, drawX, drawY, width, height, null);
        } else {
            g2.setColor(new Color(138, 43, 226, 180));
            g2.fillOval(drawX, drawY, width, height);
            g2.setColor(new Color(200, 140, 255));
            g2.drawOval(drawX, drawY, width, height);
        }
    }

    public boolean checkCollision(Rectangle playerBounds) {
        return visible && getBounds().intersects(playerBounds);
    }

    public Rectangle getBounds() {
        return new Rectangle((int) (x - width / 2.0), (int) (y - height / 2.0), width, height);
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public int getTargetWorld() {
        return targetWorld;
    }

    public double getTargetX() {
        return targetX;
    }

    public double getTargetY() {
        return targetY;
    }
}