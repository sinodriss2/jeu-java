package fr.ul.acl.model;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

public class GameMenu {
    private static final int OPTION_JOUER = 0;
    private static final int OPTION_COMMENT_JOUER = 1;
    private static final int OPTION_QUITTER = 2;
    private static final int OPTION_COUNT = 3;

    private boolean active = true;
    private boolean showingHowToPlay = false;
    private int selectedOption = OPTION_JOUER;

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) {
            this.showingHowToPlay = false;
        }
    }

    public void handleKeyPressed(int keyCode) {
        if (showingHowToPlay) {
            if (keyCode == KeyEvent.VK_ESCAPE || keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_SPACE) {
                showingHowToPlay = false;
            }
            return;
        }

        if (keyCode == KeyEvent.VK_UP || keyCode == KeyEvent.VK_Z) {
            selectedOption = (selectedOption - 1 + OPTION_COUNT) % OPTION_COUNT;
        } else if (keyCode == KeyEvent.VK_DOWN || keyCode == KeyEvent.VK_S) {
            selectedOption = (selectedOption + 1) % OPTION_COUNT;
        } else if (keyCode == KeyEvent.VK_ENTER) {
            switch (selectedOption) {
                case OPTION_JOUER -> active = false;
                case OPTION_COMMENT_JOUER -> showingHowToPlay = true;
                case OPTION_QUITTER -> System.exit(0);
                default -> { }
            }
        }
    }

    public void draw(Graphics2D g2, int width, int height) {
        g2.setColor(new Color(20, 24, 35));
        g2.fillRect(0, 0, width, height);

        if (showingHowToPlay) {
            drawHowToPlay(g2, width, height);
            return;
        }

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 34));
        String title = "MON JEU";
        FontMetrics titleFm = g2.getFontMetrics();
        g2.drawString(title, (width - titleFm.stringWidth(title)) / 2, Math.max(60, height / 4));

        int startY = Math.max(125, height / 2 - 20);
        int gap = 46;
        int optionX = Math.max(40, width / 2 - 110);

        g2.setFont(new Font("Arial", Font.BOLD, 21));

        String jouerPrefix = (selectedOption == OPTION_JOUER) ? "> " : "  ";
        g2.setColor(selectedOption == OPTION_JOUER ? Color.YELLOW : Color.LIGHT_GRAY);
        g2.drawString(jouerPrefix + "JOUER", optionX, startY);

        String guidePrefix = (selectedOption == OPTION_COMMENT_JOUER) ? "> " : "  ";
        g2.setColor(selectedOption == OPTION_COMMENT_JOUER ? Color.YELLOW : Color.LIGHT_GRAY);
        g2.drawString(guidePrefix + "COMMENT JOUER", optionX, startY + gap);

        String quitPrefix = (selectedOption == OPTION_QUITTER) ? "> " : "  ";
        g2.setColor(selectedOption == OPTION_QUITTER ? Color.YELLOW : Color.LIGHT_GRAY);
        g2.drawString(quitPrefix + "QUITTER", optionX, startY + gap * 2);

        g2.setColor(Color.GRAY);
        g2.setFont(new Font("Arial", Font.PLAIN, 12));
        String footer = "Z/S ou Flèches pour choisir  |  ENTRÉE pour valider  |  ÉCHAP = Pause";
        FontMetrics footerFm = g2.getFontMetrics();
        g2.drawString(footer, (width - footerFm.stringWidth(footer)) / 2, height - 22);
    }

    private void drawHowToPlay(Graphics2D g2, int width, int height) {
        int left = Math.max(24, (width - 520) / 2);

        g2.setColor(new Color(241, 196, 15));
        g2.setFont(new Font("Arial", Font.BOLD, 26));
        g2.drawString("COMMENT JOUER", left, 50);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.PLAIN, 14));
        String[] lines = {
            "• Déplacements : ZQSD ou Flèches directionnelles.",
            "• Esquive (Dash) : ESPACE pour filer et éviter les coups.",
            "• Attaquer / Tirer : CLIC GAUCHE (mains nues, couteau ou pistolet).",
            "• Changer d'arme : touche A (Mains nues plus rapide / Couteau / Arme à feu).",
            "• Recharger : touche R (ou rechargement auto quand le chargeur est vide).",
            "• Dialogues : ESPACE, ENTRÉE ou CLIC GAUCHE pour avancer ou tout afficher.",
            "• Objectif : survis aux 4 mondes, prends les portails et affronte la fin."
        };

        int y = 88;
        for (String line : lines) {
            g2.drawString(line, left, y);
            y += 28;
        }

        g2.setColor(Color.YELLOW);
        g2.setFont(new Font("Arial", Font.BOLD, 13));
        g2.drawString("Appuie sur ENTRÉE, ESPACE ou ÉCHAP pour revenir au menu", left, height - 22);
    }
}