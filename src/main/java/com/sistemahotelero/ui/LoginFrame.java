package com.sistemahotelero.ui;

import com.sistemahotelero.service.AutenticacionService;
import com.sistemahotelero.service.LoginRateLimitException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Stitch-aligned desktop login window for HotelSys. */
public class LoginFrame extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(LoginFrame.class.getName());

    private final JTextField usuario = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JButton ingresar = HotelTheme.createPrimaryButton("Iniciar sesión");
    private final AutenticacionService autenticacion = new AutenticacionService();
    private final JPanel page = new JPanel(new GridBagLayout());
    private final HotelTheme.RoundedPanel shell = new HotelTheme.RoundedPanel(HotelTheme.SURFACE, HotelTheme.BORDER, 10);
    private JPanel brandPanel;
    private JPanel loginPanel;
    private JScrollPane viewport;
    private JPanel feedbackBox;
    private JLabel feedbackText;
    private boolean stackedLayout;

    public LoginFrame() {
        super("HotelSys — Iniciar sesión");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int windowWidth = Math.max(660, Math.min(980, screen.width - 80));
        int windowHeight = Math.max(500, Math.min(640, screen.height - 100));
        setMinimumSize(new Dimension(Math.min(660, windowWidth), Math.min(500, windowHeight)));
        setSize(windowWidth, windowHeight);
        setLocationRelativeTo(null);

        InputFilters.install(usuario, "[A-Za-z0-9._-]*", 20);
        InputFilters.install(password, "(?s).*", 100);

        ingresar.setPreferredSize(new Dimension(260, 40));
        ingresar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        page.setBackground(HotelTheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));
        brandPanel = createBrandPanel();
        loginPanel = createLoginPanel();

        viewport = new JScrollPane(page, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        viewport.setBorder(BorderFactory.createEmptyBorder());
        viewport.getViewport().setBackground(HotelTheme.BACKGROUND);
        setContentPane(viewport);

        updateLayout(getWidth());
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) { updateLayout(getWidth()); }
        });
        ingresar.addActionListener(event -> iniciarSesion());
        getRootPane().setDefaultButton(ingresar);
    }

    private JPanel createBrandPanel() {
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int r = stackedLayout ? 10 : 10;
                g2.setColor(HotelTheme.PRIMARY);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), r, r));
                // Subtle architectural accent circle in bottom-right
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fillOval(getWidth() - 160, getHeight() - 160, 240, 240);
                g2.setColor(new Color(255, 255, 255, 10));
                g2.fillOval(-60, -60, 180, 180);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 38, 36, 38));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(LEFT_ALIGNMENT);

        HotelTheme.RoundedPanel mark = new HotelTheme.RoundedPanel(Color.WHITE, null, 8);
        mark.setLayout(new BorderLayout());
        mark.setPreferredSize(new Dimension(42, 42));
        mark.setMinimumSize(new Dimension(42, 42));
        mark.setMaximumSize(new Dimension(42, 42));
        JLabel markLetter = new JLabel("H", SwingConstants.CENTER);
        markLetter.setFont(HotelTheme.DISPLAY.deriveFont(Font.BOLD, 20f));
        markLetter.setForeground(HotelTheme.PRIMARY);
        mark.add(markLetter, BorderLayout.CENTER);

        JPanel brandText = new JPanel(new java.awt.GridLayout(2, 1));
        brandText.setOpaque(false);
        JLabel appName = new JLabel("HotelSys");
        appName.setFont(HotelTheme.TITLE_LG.deriveFont(Font.BOLD, 18f));
        appName.setForeground(Color.WHITE);
        JLabel appSub = new JLabel("GESTIÓN HOTELERA");
        appSub.setFont(HotelTheme.LABEL_SM);
        appSub.setForeground(new Color(247, 220, 222));
        brandText.add(appName);
        brandText.add(appSub);
        brandRow.add(mark);
        brandRow.add(brandText);

        JLabel headline = new JLabel("<html>Control diario de<br>recepción y reservas</html>");
        headline.setFont(HotelTheme.DISPLAY.deriveFont(Font.BOLD, 26f));
        headline.setForeground(Color.WHITE);
        headline.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea description = new JTextArea(
                "Administre huéspedes, disponibilidad, check-in, check-out y cobros desde una sola ventana de escritorio.");
        description.setEditable(false);
        description.setFocusable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setOpaque(false);
        description.setFont(HotelTheme.BODY);
        description.setForeground(new Color(247, 220, 222));
        description.setAlignmentX(LEFT_ALIGNMENT);
        description.setMaximumSize(new Dimension(360, 88));

        panel.add(brandRow);
        panel.add(Box.createVerticalStrut(36));
        panel.add(headline);
        panel.add(Box.createVerticalStrut(14));
        panel.add(description);
        panel.add(Box.createVerticalGlue());

        HotelTheme.RoundedPanel badge = new HotelTheme.RoundedPanel(new Color(255, 255, 255, 24), new Color(255, 255, 255, 45), 99);
        badge.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 5));
        badge.setAlignmentX(LEFT_ALIGNMENT);
        badge.setMaximumSize(new Dimension(260, 30));
        JLabel badgeText = new JLabel("HotelSys Escritorio  ·  Java 17");
        badgeText.setFont(HotelTheme.LABEL_SM);
        badgeText.setForeground(Color.WHITE);
        badge.add(badgeText);
        panel.add(badge);
        return panel;
    }

    private JPanel createLoginPanel() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(38, 40, 34, 40));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;

        JLabel heading = new JLabel("Iniciar sesión");
        heading.setFont(HotelTheme.DISPLAY.deriveFont(Font.BOLD, 24f));
        heading.setForeground(HotelTheme.TEXT);

        JLabel subheading = new JLabel("Ingrese su usuario y contraseña para acceder al sistema.");
        subheading.setFont(HotelTheme.BODY);
        subheading.setForeground(HotelTheme.MUTED);

        int row = 0;
        addRow(card, c, heading, row++, 0);
        addRow(card, c, subheading, row++, 6);

        JLabel userLbl = HotelTheme.createLabel("Usuario");
        addRow(card, c, userLbl, row++, 26);

        JPanel userBox = createIconField(usuario, "user", null);
        usuario.setToolTipText("Escribe tu nombre de usuario");
        addRow(card, c, userBox, row++, 6);

        JLabel passLbl = HotelTheme.createLabel("Contraseña");
        addRow(card, c, passLbl, row++, 16);

        JButton toggle = new JButton(HotelTheme.vectorIcon("eye", 16, HotelTheme.MUTED));
        toggle.setToolTipText("Mostrar u ocultar contraseña");
        toggle.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        toggle.setContentAreaFilled(false);
        toggle.setBorderPainted(false);
        toggle.setFocusPainted(false);
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.addActionListener(event -> {
            boolean hidden = password.getEchoChar() != (char) 0;
            password.setEchoChar(hidden ? (char) 0 : '•');
            toggle.setIcon(HotelTheme.vectorIcon("eye", 16, hidden ? HotelTheme.PRIMARY : HotelTheme.MUTED));
        });
        JPanel passBox = createIconField(password, "lock", toggle);
        addRow(card, c, passBox, row++, 6);

        feedbackBox = new HotelTheme.RoundedPanel(HotelTheme.DANGER_BG, new Color(242, 194, 190), HotelTheme.RADIUS_SM);
        feedbackBox.setLayout(new BorderLayout(8, 0));
        feedbackBox.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        feedbackText = new JLabel(" ");
        feedbackText.setFont(HotelTheme.BODY_SM);
        feedbackText.setForeground(HotelTheme.DANGER_TEXT);
        feedbackBox.add(new JLabel(HotelTheme.vectorIcon("error", 16, HotelTheme.DANGER_TEXT)), BorderLayout.WEST);
        feedbackBox.add(feedbackText, BorderLayout.CENTER);
        feedbackBox.setVisible(false);
        addRow(card, c, feedbackBox, row++, 14);

        c.gridy = row++;
        c.insets = new Insets(22, 0, 0, 0);
        card.add(ingresar, c);

        JButton btnRegistroCliente = HotelTheme.createSecondaryButton("Registrarse como cliente");
        btnRegistroCliente.addActionListener(e -> ExtraModulesPanel.mostrarRegistroClienteDialog(this));
        c.gridy = row++;
        c.insets = new Insets(8, 0, 0, 0);
        card.add(btnRegistroCliente, c);

        JPanel footerRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        footerRow.setOpaque(false);
        footerRow.add(new JLabel(HotelTheme.vectorIcon("info", 14, HotelTheme.MUTED)));
        JLabel footer = new JLabel("Acceso exclusivo para personal autorizado");
        footer.setFont(HotelTheme.BODY_SM);
        footer.setForeground(HotelTheme.MUTED);
        footerRow.add(footer);
        c.gridy = row;
        c.insets = new Insets(24, 0, 0, 0);
        card.add(footerRow, c);
        return card;
    }

    private JPanel createIconField(JTextField field, String iconName, JButton trailing) {
        HotelTheme.RoundedPanel wrapper = new HotelTheme.RoundedPanel(HotelTheme.SURFACE, HotelTheme.BORDER, HotelTheme.RADIUS_SM);
        wrapper.setLayout(new BorderLayout(8, 0));
        wrapper.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 8));
        wrapper.setPreferredSize(new Dimension(260, 40));

        JLabel icon = new JLabel(HotelTheme.vectorIcon(iconName, 16, HotelTheme.MUTED));
        wrapper.add(icon, BorderLayout.WEST);

        field.setFont(HotelTheme.BODY);
        field.setForeground(HotelTheme.TEXT);
        field.setCaretColor(HotelTheme.PRIMARY);
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 2));
        wrapper.add(field, BorderLayout.CENTER);
        if (trailing != null) wrapper.add(trailing, BorderLayout.EAST);

        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                icon.setIcon(HotelTheme.vectorIcon(iconName, 16, HotelTheme.PRIMARY));
            }
            @Override public void focusLost(FocusEvent e) {
                icon.setIcon(HotelTheme.vectorIcon(iconName, 16, HotelTheme.MUTED));
            }
        });
        return wrapper;
    }

    private void updateLayout(int width) {
        boolean useStack = width < 820;
        if (useStack == stackedLayout && shell.getComponentCount() > 0) return;
        stackedLayout = useStack;

        page.removeAll();
        shell.removeAll();
        if (useStack) {
            shell.setLayout(new BoxLayout(shell, BoxLayout.Y_AXIS));
            brandPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
            loginPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 460));
            shell.add(brandPanel);
            shell.add(loginPanel);
            shell.setPreferredSize(new Dimension(Math.max(460, Math.min(540, width - 64)), 720));
        } else {
            shell.setLayout(new java.awt.GridLayout(1, 2));
            shell.add(brandPanel);
            shell.add(loginPanel);
            shell.setPreferredSize(new Dimension(Math.min(880, width - 64), 510));
        }
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;
        page.add(shell, gbc);
        page.revalidate();
        page.repaint();
        viewport.revalidate();
    }

    private void showFeedback(String message) {
        feedbackText.setText("<html><div style='width:240px'>" + message + "</div></html>");
        feedbackBox.setVisible(true);
        loginPanel.revalidate();
        loginPanel.repaint();
    }

    private void addRow(JPanel panel, GridBagConstraints constraints, java.awt.Component component, int row, int topGap) {
        constraints.gridy = row;
        constraints.insets = new Insets(topGap, 0, 0, 0);
        panel.add(component, constraints);
    }

    private void iniciarSesion() {
        String nombre = usuario.getText().trim();
        char[] clave = password.getPassword();
        if (nombre.isEmpty() || clave.length == 0) {
            showFeedback("Completa el usuario y la contraseña para continuar.");
            return;
        }
        if (!nombre.matches("[A-Za-z0-9._-]{4,20}") || clave.length > 100) {
            showFeedback("El usuario debe tener entre 4 y 20 caracteres y la contraseña no puede superar 100.");
            return;
        }

        feedbackBox.setVisible(false);
        ingresar.setEnabled(false);
        ingresar.setText("Verificando…");
        try {
            var autenticado = autenticacion.iniciarSesion(nombre, clave);
            if (autenticado == null) {
                password.setText("");
                showFeedback("No se pudo iniciar sesión. Revisa el usuario y la contraseña e inténtalo de nuevo.");
                return;
            }
            new MainFrame(autenticado).setVisible(true);
            dispose();
        } catch (LoginRateLimitException ex) {
            password.setText("");
            showFeedback(ex.getMessage());
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "No fue posible iniciar sesión contra la base de datos", ex);
            showFeedback(UiMessages.forProblem(ex));
        } finally {
            Arrays.fill(clave, '\0');
            ingresar.setEnabled(true);
            ingresar.setText("Iniciar sesión");
        }
    }
}
