package com.sistemahotelero;

import com.sistemahotelero.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

public final class App {
    private App() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Swing mantiene su estilo predeterminado si el sistema no ofrece uno.
            }
            Font body = new Font("Segoe UI", Font.PLAIN, 14);
            UIManager.put("defaultFont", body);
            UIManager.put("Label.font", body);
            UIManager.put("Button.font", body.deriveFont(Font.PLAIN, 13f));
            UIManager.put("TextField.font", body);
            UIManager.put("PasswordField.font", body);
            UIManager.put("ComboBox.font", body);
            UIManager.put("Table.font", body.deriveFont(13f));
            UIManager.put("TableHeader.font", body.deriveFont(Font.BOLD, 12f));
            UIManager.put("OptionPane.messageFont", body);
            UIManager.put("OptionPane.buttonFont", body.deriveFont(Font.BOLD, 13f));
            UIManager.put("OptionPane.background", new Color(250, 247, 247));
            new LoginFrame().setVisible(true);
        });
    }
}
