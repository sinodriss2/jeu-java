package fr.ul.acl.model;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

public class GameWorld {
    private static final int MIN_MAP_ID = 1;
    private static final int MAX_MAP_ID = 4;
    private static final int BORDER_WALL_THICKNESS = 32;

    private BufferedImage bgImage;
    private final ArrayList<Rectangle> obstacles = new ArrayList<>();
    private final int mapWidth;
    private final int mapHeight;
    private int currentMap = 1;

    public GameWorld(int mapWidth, int mapHeight) {
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        loadMap(1);
    }

    public void loadMap(int mapId) {
        if (mapId < MIN_MAP_ID || mapId > MAX_MAP_ID) {
            mapId = MIN_MAP_ID;
        }

        this.currentMap = mapId;
        obstacles.clear();
        bgImage = null;

        // Adapte les noms de fichiers si tes 4 images ont un autre nom dans /imagesSons/
        String mapPath = switch (mapId) {
            case 1 -> "/imagesSons/map1.png";
            case 2 -> "/imagesSons/map2.png";
            case 3 -> "/imagesSons/map3.png";
            case 4 -> "/imagesSons/map4.png";
            default -> "/imagesSons/map1.png";
        };

        try {
            java.net.URL imgURL = getClass().getResource(mapPath);
            if (imgURL != null) {
                bgImage = ImageIO.read(imgURL);
            } else {
                System.err.println("⚠️ Image introuvable : " + mapPath);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Uniquement les 4 murs de clôture sur les bords de l'arène 1500x1500
        addBoundaryWalls();
    }

    private void addBoundaryWalls() {
        int t = BORDER_WALL_THICKNESS;
        obstacles.add(new Rectangle(0, 0, mapWidth, t));                     // Mur haut
        obstacles.add(new Rectangle(0, mapHeight - t, mapWidth, t));        // Mur bas
        obstacles.add(new Rectangle(0, 0, t, mapHeight));                    // Mur gauche
        obstacles.add(new Rectangle(mapWidth - t, 0, t, mapHeight));       // Mur droit
    }

    public int getCurrentMap() {
        return currentMap;
    }

    public int getMaxMapId() {
        return MAX_MAP_ID;
    }

    public void draw(Graphics2D g2, JPanel observer) {
        if (bgImage != null) {
            g2.drawImage(bgImage, 0, 0, mapWidth, mapHeight, observer);
        } else {
            g2.setColor(new Color(40, 44, 52));
            g2.fillRect(0, 0, mapWidth, mapHeight);
        }

        // Clôture visuelle sur les 4 bords de la carte
        int t = BORDER_WALL_THICKNESS;
        g2.setColor(new Color(30, 30, 35));
        g2.fillRect(0, 0, mapWidth, t);
        g2.fillRect(0, mapHeight - t, mapWidth, t);
        g2.fillRect(0, 0, t, mapHeight);
        g2.fillRect(mapWidth - t, 0, t, mapHeight);
    }

    public boolean checkCollision(Rectangle hitbox) {
        for (Rectangle obstacle : obstacles) {
            if (hitbox.intersects(obstacle)) {
                return true;
            }
        }
        return false;
    }
}