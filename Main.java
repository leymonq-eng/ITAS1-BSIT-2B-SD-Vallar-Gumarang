package com.mycompany.studyhive;

import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for StudyHive.
 * Applies the warm cream-brown and coffee-brown vintage UI theme and opens the main window.
 */
public class Main {

    /**
     * Configures Swing UI defaults and launches StudyHiveUI on the Event Dispatch Thread.
     */
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // [MODIFIABLE THEME PALETTE] Adjust hex RGB values below to customize the vintage palette.
        // REMINDER: Keep sufficient contrast between backgrounds and text/icons so labels stay legible.
        Color creamBrownBg = new Color(0xEC, 0xE0, 0xD1);   // Warm cream-brown background
        Color vintageBtnBrown = new Color(0x8C, 0x62, 0x39); // Medium coffee-brown button fill
        Color darkOutline = new Color(0x3B, 0x23, 0x14);    // Dark espresso border outline

        UIManager.put("Panel.background", creamBrownBg);
        UIManager.put("Button.background", vintageBtnBrown);
        UIManager.put("Button.foreground", creamBrownBg);
        UIManager.put("TextField.border", BorderFactory.createLineBorder(darkOutline, 1));
        UIManager.put("defaultFont", new Font("SansSerif", Font.PLAIN, 13));

        SwingUtilities.invokeLater(() -> {
                StudyHiveUI frame = new StudyHiveUI();
                frame.setVisible(true);
        });
    }
}
