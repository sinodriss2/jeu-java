package fr.ul.acl.model;

import java.awt.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.*;

public class DialogueBox {
    private final List<String> lines = new ArrayList<>();
    private int currentLineIndex = 0;

    private int visibleChars = 0;
    private int charTick = 0;
    private final int ticksPerChar = 2;
    private int beepCounter = 0;

    private boolean active = false;
    private Clip beepClip;
    private byte[] synthBeepData;
    private AudioFormat synthFormat;

    public DialogueBox() {
        loadBeepSound();
    }

    private void loadBeepSound() {
        try {
            URL url = getClass().getResource("/imagesSons/bip.wav");
            if (url != null) {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
                beepClip = AudioSystem.getClip();
                beepClip.open(audioIn);
                return;
            }
        } catch (Exception ignored) {
        }

        try {
            float sampleRate = 22050f;
            int durationMs = 35;
            int numSamples = (int) ((durationMs / 1000.0) * sampleRate);
            synthFormat = new AudioFormat(sampleRate, 8, 1, true, false);
            synthBeepData = new byte[numSamples];
            double freq = 620.0;
            for (int i = 0; i < numSamples; i++) {
                double angle = 2.0 * Math.PI * i * freq / sampleRate;
                double envelope = Math.sin(Math.PI * i / numSamples);
                synthBeepData[i] = (byte) (Math.sin(angle) * 70 * envelope);
            }
        } catch (Exception ignored) {
        }
    }

    private void playBeep() {
        if (beepClip != null && beepClip.isOpen()) {
            if (beepClip.isRunning()) {
                beepClip.stop();
            }
            beepClip.setFramePosition(0);
            beepClip.start();
            return;
        }

        if (synthBeepData != null && synthFormat != null) {
            new Thread(() -> {
                try (SourceDataLine line = AudioSystem.getSourceDataLine(synthFormat)) {
                    line.open(synthFormat);
                    line.start();
                    line.write(synthBeepData, 0, synthBeepData.length);
                    line.drain();
                } catch (Exception ignored) {
                }
            }).start();
        }
    }

    public void startDialogue(List<String> newLines) {
        lines.clear();
        if (newLines != null) {
            lines.addAll(newLines);
        }
        currentLineIndex = 0;
        visibleChars = 0;
        charTick = 0;
        beepCounter = 0;
        active = !lines.isEmpty();
    }

    public boolean isActive() {
        return active;
    }

    public void update() {
        if (!active || currentLineIndex >= lines.size()) {
            active = false;
            return;
        }

        String currentLine = lines.get(currentLineIndex);
        if (visibleChars < currentLine.length()) {
            charTick++;
            if (charTick >= ticksPerChar) {
                charTick = 0;
                char c = currentLine.charAt(visibleChars);
                visibleChars++;

                if (!Character.isWhitespace(c)) {
                    beepCounter++;
                    if (beepCounter % 2 == 1) {
                        playBeep();
                    }
                }
            }
        }
    }

    public boolean advanceOrSkip() {
        if (!active || currentLineIndex >= lines.size()) {
            return false;
        }

        String currentLine = lines.get(currentLineIndex);
        if (visibleChars < currentLine.length()) {
            visibleChars = currentLine.length();
        } else {
            currentLineIndex++;
            visibleChars = 0;
            charTick = 0;
            beepCounter = 0;
            if (currentLineIndex >= lines.size()) {
                active = false;
            }
        }
        return true;
    }

    private List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
        List<String> wrapped = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            wrapped.add("");
            return wrapped;
        }

        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();

        for (String word : words) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (fm.stringWidth(candidate) <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (current.length() > 0) {
                    wrapped.add(current.toString());
                    current.setLength(0);
                }
                if (fm.stringWidth(word) > maxWidth) {
                    StringBuilder part = new StringBuilder();
                    for (int i = 0; i < word.length(); i++) {
                        char ch = word.charAt(i);
                        if (fm.stringWidth(part.toString() + ch) > maxWidth && part.length() > 0) {
                            wrapped.add(part.toString());
                            part.setLength(0);
                        }
                        part.append(ch);
                    }
                    current.append(part);
                } else {
                    current.append(word);
                }
            }
        }

        if (current.length() > 0) {
            wrapped.add(current.toString());
        }
        return wrapped;
    }

    public void draw(Graphics2D g2, int windowWidth, int windowHeight) {
        if (!active || currentLineIndex >= lines.size()) {
            return;
        }

        String currentLine = lines.get(currentLineIndex);
        String displayed = currentLine.substring(0, Math.min(visibleChars, currentLine.length()));

        int boxMargin = 20;
        int boxHeight = 115;
        int boxX = boxMargin;
        int boxY = windowHeight - boxHeight - boxMargin;
        int boxWidth = Math.max(120, windowWidth - (boxMargin * 2));

        g2.setColor(new Color(18, 22, 32, 235));
        g2.fillRoundRect(boxX, boxY, boxWidth, boxHeight, 12, 12);

        g2.setColor(new Color(241, 196, 15));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawRoundRect(boxX, boxY, boxWidth, boxHeight, 12, 12);

        Font textFont = new Font("Arial", Font.BOLD, 14);
        g2.setFont(textFont);
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics(textFont);

        int maxTextWidth = Math.max(40, boxWidth - 32);
        List<String> wrappedLines = wrapText(displayed, fm, maxTextWidth);

        int textY = boxY + 28;
        int lineHeight = fm.getHeight() + 2;
        int maxLines = Math.max(1, (boxHeight - 46) / lineHeight);

        for (int i = 0; i < Math.min(wrappedLines.size(), maxLines); i++) {
            g2.drawString(wrappedLines.get(i), boxX + 16, textY + (i * lineHeight));
        }

        g2.setFont(new Font("Arial", Font.ITALIC, 11));
        g2.setColor(new Color(200, 200, 210));
        String hint = (visibleChars < currentLine.length())
                ? "[Entrée] Tout afficher"
                : "[Entrée] Continuer (" + (currentLineIndex + 1) + "/" + lines.size() + ")";
        FontMetrics hintFm = g2.getFontMetrics();
        int hintX = Math.max(boxX + 12, boxX + boxWidth - hintFm.stringWidth(hint) - 16);
        g2.drawString(hint, hintX, boxY + boxHeight - 10);
    }
}