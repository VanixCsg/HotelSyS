package com.sistemahotelero.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Shared Stitch-aligned visual language and component factories for HotelSys Swing views. */
public final class HotelTheme {
    // Core brand & surface palette (HotelSys Desktop — Stitch Design System)
    public static final Color PRIMARY = new Color(107, 29, 47);             // #6B1D2F
    public static final Color PRIMARY_HOVER = new Color(82, 20, 35);        // #521423
    public static final Color PRIMARY_TINT = new Color(247, 220, 222);      // #F7DCDE
    public static final Color PRIMARY_TEXT = new Color(78, 5, 26);          // #4E051A

    public static final Color BACKGROUND = new Color(247, 245, 242);        // #F7F5F2
    public static final Color SURFACE = Color.WHITE;                        // #FFFFFF
    public static final Color SURFACE_LOW = new Color(251, 249, 246);       // #FBF9F6
    public static final Color SURFACE_CONTAINER = new Color(242, 240, 237); // #F2F0ED
    public static final Color SURFACE_HIGH = new Color(234, 232, 229);      // #EAE8E5
    public static final Color SIDEBAR = Color.WHITE;                        // #FFFFFF

    public static final Color TEXT = new Color(27, 28, 26);                 // #1B1C1A
    public static final Color MUTED = new Color(94, 94, 92);                // #5E5E5C
    public static final Color OUTLINE = new Color(119, 119, 117);           // #777775
    public static final Color BORDER = new Color(228, 226, 223);            // #E4E2DF

    public static final Color SUCCESS = new Color(31, 107, 69);             // #1F6B45
    public static final Color SUCCESS_BG = new Color(230, 244, 236);        // #E6F4EC
    public static final Color SUCCESS_TEXT = new Color(20, 81, 49);         // #145131

    public static final Color WARNING = new Color(138, 90, 0);              // #8A5A00
    public static final Color WARNING_BG = new Color(255, 244, 224);        // #FFF4E0
    public static final Color WARNING_TEXT = new Color(92, 60, 0);          // #5C3C00

    public static final Color DANGER = new Color(186, 26, 26);              // #BA1A1A
    public static final Color DANGER_BG = new Color(255, 237, 234);         // #FFEDEA
    public static final Color DANGER_TEXT = new Color(147, 0, 10);          // #93000A

    private static final Set<String> INSTALLED_FONTS = new HashSet<>(
            Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));

    public static final Font DISPLAY = pickFont(Font.BOLD, 24, "Red Hat Text", "Segoe UI", Font.SANS_SERIF);
    public static final Font HEADLINE = pickFont(Font.BOLD, 20, "Red Hat Text", "Segoe UI", Font.SANS_SERIF);
    public static final Font TITLE_LG = pickFont(Font.BOLD, 17, "Red Hat Text", "Segoe UI", Font.SANS_SERIF);
    public static final Font TITLE_MD = pickFont(Font.BOLD, 15, "Lato", "Segoe UI", Font.SANS_SERIF);
    public static final Font BODY = pickFont(Font.PLAIN, 14, "Lato", "Segoe UI", Font.SANS_SERIF);
    public static final Font BODY_SM = pickFont(Font.PLAIN, 12, "Lato", "Segoe UI", Font.SANS_SERIF);
    public static final Font LABEL = pickFont(Font.BOLD, 12, "Lato", "Segoe UI", Font.SANS_SERIF);
    public static final Font LABEL_SM = pickFont(Font.BOLD, 11, "Lato", "Segoe UI", Font.SANS_SERIF);
    public static final Font BUTTON = pickFont(Font.BOLD, 13, "Lato", "Segoe UI", Font.SANS_SERIF);
    public static final Font MONO = pickFont(Font.PLAIN, 13, "Spline Sans Mono", "Consolas", Font.MONOSPACED);

    public static final int FIELD_HEIGHT = 36;
    public static final int FIELD_MIN_WIDTH = 200;
    public static final int FIELD_SHORT_WIDTH = 160;
    public static final int FIELD_LONG_WIDTH = 340;
    public static final int BUTTON_HEIGHT = 34;
    public static final int BUTTON_MIN_WIDTH = 96;
    public static final int BUTTON_MAX_WIDTH = 220;
    public static final int RADIUS_SM = 6;
    public static final int RADIUS_MD = 8;
    public static final int GAP = 8;

    private HotelTheme() {}

    public static Font pickFont(int style, int size, String... candidates) {
        for (String name : candidates) {
            if (INSTALLED_FONTS.contains(name)) return new Font(name, style, size);
        }
        return new Font(Font.SANS_SERIF, style, size);
    }

    public static JTextField createTextField() {
        JTextField field = new JTextField();
        styleField(field);
        return field;
    }

    public static JPasswordField createPasswordField() {
        JPasswordField field = new JPasswordField();
        styleField(field);
        return field;
    }

    public static void styleField(JTextField field) {
        field.setFont(BODY);
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setCaretColor(PRIMARY);
        field.setBorder(fieldBorder(BORDER));
        field.setPreferredSize(new Dimension(Math.max(FIELD_MIN_WIDTH, field.getPreferredSize().width), FIELD_HEIGHT));
        field.setMinimumSize(new Dimension(FIELD_MIN_WIDTH, FIELD_HEIGHT));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        field.putClientProperty("hotelsys.styled", Boolean.TRUE);
        if (!Boolean.TRUE.equals(field.getClientProperty("hotelsys.focusReady"))) {
            field.putClientProperty("hotelsys.focusReady", Boolean.TRUE);
            field.addFocusListener(new java.awt.event.FocusAdapter() {
                private Color edge() {
                    return Boolean.TRUE.equals(field.getClientProperty("hotelsys.validationError"))
                            ? DANGER : field.hasFocus() ? PRIMARY : BORDER;
                }
                private void update() { field.setBorder(fieldBorder(edge())); }
                @Override public void focusGained(java.awt.event.FocusEvent e) { update(); }
                @Override public void focusLost(java.awt.event.FocusEvent e) { update(); }
            });
        }
    }

    public static Border fieldBorder(Color color) {
        return BorderFactory.createCompoundBorder(
                new RoundedBorder(color, RADIUS_SM, 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10));
    }

    public static JButton createPrimaryButton(String text) { return styleButton(new JButton(text), true, false); }
    public static JButton createSecondaryButton(String text) { return styleButton(new JButton(text), false, false); }
    public static JButton createDangerButton(String text) { return styleButton(new JButton(text), false, true); }

    public static JButton styleButton(JButton button, boolean primary, boolean danger) {
        if (Boolean.TRUE.equals(button.getClientProperty("hotelsys.styled"))) return button;
        button.setUI(new RoundedButtonUI(primary, danger));
        button.setFont(BUTTON);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(4, 14, 4, 14));
        int iconGap = button.getIcon() != null ? button.getIcon().getIconWidth() + 8 : 0;
        int naturalWidth = button.getFontMetrics(BUTTON).stringWidth(button.getText()) + 34 + iconGap;
        button.setPreferredSize(new Dimension(Math.max(BUTTON_MIN_WIDTH, Math.min(BUTTON_MAX_WIDTH, naturalWidth)), BUTTON_HEIGHT));
        button.setMinimumSize(new Dimension(BUTTON_MIN_WIDTH, BUTTON_HEIGHT));
        button.setMaximumSize(new Dimension(BUTTON_MAX_WIDTH, BUTTON_HEIGHT));
        button.setBackground(primary ? PRIMARY : SURFACE);
        button.setForeground(primary ? Color.WHITE : danger ? DANGER_TEXT : TEXT);
        button.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 14));
        button.putClientProperty("hotelsys.styled", Boolean.TRUE);
        if (primary) button.putClientProperty("hotelsys.primaryButton", Boolean.TRUE);
        if (danger) button.putClientProperty("hotelsys.dangerButton", Boolean.TRUE);
        return button;
    }

    public static JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL);
        label.setForeground(TEXT);
        return label;
    }

    public static JPanel createCard(String title) {
        return createCard(title, null, null);
    }

    public static JPanel createCard(String title, String subtitle, Component rightAccessory) {
        RoundedPanel card = new RoundedPanel(SURFACE, BORDER, RADIUS_MD);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        if ((title != null && !title.isBlank()) || rightAccessory != null) {
            JPanel header = new JPanel(new BorderLayout(12, 2));
            header.setOpaque(false);
            header.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                    BorderFactory.createEmptyBorder(0, 0, 10, 0)));
            JPanel titleStack = new JPanel(new BorderLayout(0, 2));
            titleStack.setOpaque(false);
            if (title != null && !title.isBlank()) {
                JLabel heading = new JLabel(title);
                heading.setForeground(TEXT);
                heading.setFont(TITLE_LG);
                titleStack.add(heading, BorderLayout.NORTH);
            }
            if (subtitle != null && !subtitle.isBlank()) {
                JLabel sub = new JLabel(subtitle);
                sub.setForeground(MUTED);
                sub.setFont(BODY_SM);
                titleStack.add(sub, BorderLayout.CENTER);
            }
            header.add(titleStack, BorderLayout.CENTER);
            if (rightAccessory != null) {
                JPanel slot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                slot.setOpaque(false);
                slot.add(rightAccessory);
                header.add(slot, BorderLayout.EAST);
            }
            card.add(header, BorderLayout.NORTH);
        }
        return card;
    }

    public static JPanel createKpiCard(String title, String value, String subtitle, Color accent) {
        RoundedPanel card = new RoundedPanel(SURFACE, BORDER, RADIUS_MD);
        card.setLayout(new BorderLayout(10, 6));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(LABEL);
        titleLbl.setForeground(MUTED);
        top.add(titleLbl, BorderLayout.CENTER);

        JPanel dot = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accent);
                g2.fillOval(2, 4, 8, 8);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(12, 16));
        top.add(dot, BorderLayout.EAST);

        JLabel valLbl = new JLabel(value);
        valLbl.setFont(DISPLAY);
        valLbl.setForeground(TEXT);

        card.add(top, BorderLayout.NORTH);
        card.add(valLbl, BorderLayout.CENTER);
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel subLbl = new JLabel(subtitle);
            subLbl.setFont(BODY_SM);
            subLbl.setForeground(MUTED);
            card.add(subLbl, BorderLayout.SOUTH);
        }
        return card;
    }

    public static JPanel createAlertBanner(String text, String type, Runnable onClose) {
        Color bg;
        Color fg;
        Color edge;
        String iconName;
        switch (type == null ? "info" : type.toLowerCase(Locale.ROOT)) {
            case "success" -> { bg = SUCCESS_BG; fg = SUCCESS_TEXT; edge = new Color(180, 224, 199); iconName = "check"; }
            case "warning" -> { bg = WARNING_BG; fg = WARNING_TEXT; edge = new Color(240, 214, 160); iconName = "info"; }
            case "error"   -> { bg = DANGER_BG; fg = DANGER_TEXT; edge = new Color(242, 194, 190); iconName = "error"; }
            default        -> { bg = SURFACE_CONTAINER; fg = TEXT; edge = BORDER; iconName = "info"; }
        }
        RoundedPanel banner = new RoundedPanel(bg, edge, RADIUS_SM);
        banner.setLayout(new BorderLayout(10, 0));
        banner.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel icon = new JLabel(vectorIcon(iconName, 16, fg));
        JLabel msg = new JLabel("<html><div style='width:580px'>" + escapeHtml(text) + "</div></html>");
        msg.setFont(BODY_SM.deriveFont(Font.BOLD, 13f));
        msg.setForeground(fg);
        banner.add(icon, BorderLayout.WEST);
        banner.add(msg, BorderLayout.CENTER);
        if (onClose != null) {
            JButton close = new JButton("✕");
            close.setFont(LABEL);
            close.setForeground(fg);
            close.setBorderPainted(false);
            close.setContentAreaFilled(false);
            close.setFocusPainted(false);
            close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            close.putClientProperty("hotelsys.styled", Boolean.TRUE);
            close.addActionListener(e -> onClose.run());
            banner.add(close, BorderLayout.EAST);
        }
        return banner;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(42);
        table.setFont(BODY.deriveFont(13f));
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setGridColor(BORDER);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(PRIMARY_TINT);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        JTableHeader header = table.getTableHeader();
        header.setFont(LABEL_SM);
        header.setForeground(MUTED);
        header.setBackground(SURFACE_CONTAINER);
        header.setPreferredSize(new Dimension(10, 38));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, r, c);
                lbl.setBackground(SURFACE_CONTAINER);
                lbl.setForeground(MUTED);
                lbl.setFont(LABEL_SM);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                String s = val == null ? "" : val.toString().toUpperCase(Locale.ROOT);
                lbl.setText(s);
                boolean numericCol = s.contains("MONTO") || s.contains("TOTAL") || s.contains("PRECIO")
                        || s.contains("SALDO") || s.contains("PAGADO") || s.contains("PENDIENTE")
                        || s.contains("TARIFA") || s.contains("SUBTOTAL") || s.contains("CANTIDAD")
                        || s.contains("CAPACIDAD") || s.contains("HUÉSPEDES");
                lbl.setHorizontalAlignment(numericCol ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return lbl;
            }
        });

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
                String colName = t.getColumnName(col).toLowerCase(Locale.ROOT);
                String text = value == null ? "" : value.toString();
                if (colName.equals("estado") && !text.isBlank()) {
                    JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
                    cell.setOpaque(true);
                    cell.setBackground(selected ? PRIMARY_TINT : (row % 2 == 0 ? SURFACE : SURFACE_LOW));
                    cell.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
                    cell.add(new StatusBadge(text));
                    return cell;
                }
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                lbl.setBackground(selected ? PRIMARY_TINT : (row % 2 == 0 ? SURFACE : SURFACE_LOW));
                lbl.setForeground(TEXT);
                boolean isMoneyOrNum = value instanceof Number || text.matches(".*B/\\..*")
                        || text.matches("[$€£]?[0-9,]+(?:\\.[0-9]{2})?%?");
                lbl.setFont(isMoneyOrNum || colName.equals("id") || colName.equals("reserva") || colName.equals("pago")
                        ? MONO : BODY.deriveFont(13f));
                lbl.setHorizontalAlignment(isMoneyOrNum ? SwingConstants.RIGHT : SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return lbl;
            }
        });
    }

    public static JScrollPane createTableScroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(SURFACE);
        scroll.setBackground(SURFACE);
        scroll.setBorder(new RoundedBorder(BORDER, RADIUS_SM, 1));
        return scroll;
    }

    public static Icon vectorIcon(String name, int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(Math.max(1.4f, size / 11f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                drawGlyph(g2, name, x, y, size);
                g2.dispose();
            }
        };
    }

    private static void drawGlyph(Graphics2D g, String name, int x, int y, int s) {
        int m = Math.max(2, s / 8);
        int w = s - 2 * m;
        int x0 = x + m;
        int y0 = y + m;
        switch (name == null ? "" : name.toLowerCase(Locale.ROOT)) {
            case "dashboard" -> {
                int half = w / 2 - 1;
                g.drawRoundRect(x0, y0, half, half, 2, 2);
                g.drawRoundRect(x0 + half + 2, y0, half, half, 2, 2);
                g.drawRoundRect(x0, y0 + half + 2, half, half, 2, 2);
                g.drawRoundRect(x0 + half + 2, y0 + half + 2, half, half, 2, 2);
            }
            case "reservas", "calendar" -> {
                g.drawRoundRect(x0, y0 + 2, w, w - 2, 3, 3);
                g.drawLine(x0, y0 + 6, x0 + w, y0 + 6);
                g.drawLine(x0 + w / 3, y0, x0 + w / 3, y0 + 3);
                g.drawLine(x0 + 2 * w / 3, y0, x0 + 2 * w / 3, y0 + 3);
            }
            case "disponibilidad", "check" -> {
                g.drawOval(x0, y0, w, w);
                g.drawPolyline(new int[]{x0 + w / 4, x0 + w * 45 / 100, x0 + w * 3 / 4},
                        new int[]{y0 + w / 2, y0 + w * 7 / 10, y0 + w * 3 / 10}, 3);
            }
            case "check-in", "login" -> {
                g.drawLine(x0, y0 + w / 2, x0 + w * 2 / 3, y0 + w / 2);
                g.drawPolyline(new int[]{x0 + w / 2, x0 + w * 2 / 3, x0 + w / 2},
                        new int[]{y0 + w / 4, y0 + w / 2, y0 + w * 3 / 4}, 3);
                g.drawPolyline(new int[]{x0 + w * 2 / 3, x0 + w, x0 + w, x0 + w * 2 / 3},
                        new int[]{y0, y0, y0 + w, y0 + w}, 4);
            }
            case "check-out", "logout" -> {
                g.drawPolyline(new int[]{x0 + w / 2, x0, x0, x0 + w / 2},
                        new int[]{y0, y0, y0 + w, y0 + w}, 4);
                g.drawLine(x0 + w / 3, y0 + w / 2, x0 + w, y0 + w / 2);
                g.drawPolyline(new int[]{x0 + w * 3 / 4, x0 + w, x0 + w * 3 / 4},
                        new int[]{y0 + w / 4, y0 + w / 2, y0 + w * 3 / 4}, 3);
            }
            case "pagos" -> {
                g.drawRoundRect(x0, y0 + 2, w, w - 4, 3, 3);
                g.drawLine(x0, y0 + 6, x0 + w, y0 + 6);
                g.drawLine(x0 + 3, y0 + w - 5, x0 + w / 2, y0 + w - 5);
            }
            case "clientes", "usuarios", "user" -> {
                int r = w / 3;
                g.drawOval(x0 + (w - r) / 2, y0, r, r);
                g.drawArc(x0 + 1, y0 + r + 2, w - 2, w - r, 0, 180);
            }
            case "habitaciones" -> {
                g.drawLine(x0, y0 + w / 2, x0 + w, y0 + w / 2);
                g.drawLine(x0, y0 + 2, x0, y0 + w - 1);
                g.drawLine(x0 + w, y0 + w / 2, x0 + w, y0 + w - 1);
                g.drawRoundRect(x0 + 2, y0 + w / 2 - 4, w / 3, 4, 2, 2);
            }
            case "servicios" -> {
                g.drawArc(x0 + 1, y0 + 2, w - 2, w - 2, 0, 180);
                g.drawLine(x0, y0 + w - 2, x0 + w, y0 + w - 2);
                g.drawLine(x0 + w / 2, y0, x0 + w / 2, y0 + 2);
            }
            case "reportes" -> {
                g.drawLine(x0, y0 + w, x0 + w, y0 + w);
                g.drawRect(x0 + 1, y0 + w / 2, w / 4, w / 2);
                g.drawRect(x0 + w / 3 + 2, y0 + w / 4, w / 4, w * 3 / 4);
                g.drawRect(x0 + 2 * w / 3 + 2, y0 + 1, w / 4, w - 1);
            }
            case "reglas", "info" -> {
                g.drawOval(x0, y0, w, w);
                g.drawLine(x0 + w / 2, y0 + w / 2 - 1, x0 + w / 2, y0 + w * 3 / 4);
                g.fillOval(x0 + w / 2 - 1, y0 + w / 4, 2, 2);
            }
            case "error" -> {
                g.drawOval(x0, y0, w, w);
                g.drawLine(x0 + w / 3, y0 + w / 3, x0 + 2 * w / 3, y0 + 2 * w / 3);
                g.drawLine(x0 + 2 * w / 3, y0 + w / 3, x0 + w / 3, y0 + 2 * w / 3);
            }
            case "mi cuenta", "cuenta" -> {
                g.drawOval(x0, y0, w, w);
                int r = w / 3;
                g.drawOval(x0 + (w - r) / 2, y0 + 3, r, r);
                g.drawArc(x0 + 3, y0 + r + 4, w - 6, w - r, 20, 140);
            }
            case "lock" -> {
                g.drawRoundRect(x0 + 1, y0 + w / 2 - 1, w - 2, w / 2 + 1, 3, 3);
                g.drawArc(x0 + 3, y0, w - 6, w / 2 + 2, 0, 180);
            }
            case "search" -> {
                int r = w * 2 / 3;
                g.drawOval(x0, y0, r, r);
                g.drawLine(x0 + r - 1, y0 + r - 1, x0 + w, y0 + w);
            }
            case "eye" -> {
                g.drawArc(x0, y0 + 2, w, w - 4, 0, 180);
                g.drawArc(x0, y0 + 2, w, w - 4, 180, 180);
                g.fillOval(x0 + w / 2 - 2, y0 + w / 2 - 2, 4, 4);
            }
            case "chevron" -> {
                g.drawPolyline(new int[]{x0 + w / 3, x0 + 2 * w / 3, x0 + w / 3},
                        new int[]{y0 + w / 4, y0 + w / 2, y0 + 3 * w / 4}, 3);
            }
            default -> g.drawOval(x0 + 2, y0 + 2, w - 4, w - 4);
        }
    }

    private static String escapeHtml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Rounded panel with crisp 1px border. */
    public static final class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color borderColor;
        private final int radius;

        public RoundedPanel(Color fill, Color borderColor, int radius) {
            this.fill = fill;
            this.borderColor = borderColor;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (fill != null) {
                g2.setColor(fill);
                g2.fill(new RoundRectangle2D.Float(0, 0, w - 1f, h - 1f, radius, radius));
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1.5f, h - 1.5f, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Rounded border for text fields, scroll panes, and inputs. */
    public static final class RoundedBorder implements Border {
        private final Color color;
        private final int radius;
        private final int thickness;

        public RoundedBorder(Color color, int radius, int thickness) {
            this.color = color;
            this.radius = radius;
            this.thickness = thickness;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1.5f, height - 1.5f, radius, radius));
            g2.dispose();
        }

        @Override public Insets getBorderInsets(Component c) { return new Insets(thickness, thickness, thickness, thickness); }
        @Override public boolean isBorderOpaque() { return false; }
    }

    /** Pill badge for room, reservation, payment, and user statuses. */
    public static final class StatusBadge extends JLabel {
        private final Color bg;

        public StatusBadge(String status) {
            super(status);
            String s = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
            Color fg;
            if (s.contains("disponible") || s.contains("confirmad") || s.contains("completad")
                    || s.equals("activo") || s.equals("sí") || s.contains("pagad") || s.contains("finalizad")) {
                bg = SUCCESS_BG; fg = SUCCESS_TEXT;
            } else if (s.contains("ocupada") || s.contains("en curso")) {
                bg = PRIMARY_TINT; fg = PRIMARY_TEXT;
            } else if (s.contains("pendiente") || s.contains("limpieza") || s.contains("por llegar")) {
                bg = WARNING_BG; fg = WARNING_TEXT;
            } else if (s.contains("mantenimiento") || s.contains("cancelad") || s.equals("inactivo") || s.equals("no")) {
                bg = DANGER_BG; fg = DANGER_TEXT;
            } else {
                bg = SURFACE_CONTAINER; fg = MUTED;
            }
            setFont(LABEL_SM);
            setForeground(fg);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Custom rounded button UI with hover/pressed states matching Stitch. */
    private static final class RoundedButtonUI extends javax.swing.plaf.basic.BasicButtonUI {
        private final boolean primary;
        private final boolean danger;

        RoundedButtonUI(boolean primary, boolean danger) {
            this.primary = primary;
            this.danger = danger;
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            JButton b = (JButton) c;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean hover = b.getModel().isRollover() && b.isEnabled();
            boolean pressed = b.getModel().isPressed() && b.isEnabled();

            Color fill;
            Color stroke;
            if (!b.isEnabled()) {
                fill = SURFACE_CONTAINER;
                stroke = BORDER;
            } else if (primary) {
                fill = pressed || hover ? PRIMARY_HOVER : PRIMARY;
                stroke = fill;
            } else if (danger) {
                fill = pressed || hover ? DANGER_BG : SURFACE;
                stroke = hover ? DANGER : BORDER;
            } else {
                fill = pressed ? SURFACE_HIGH : (hover ? SURFACE_LOW : SURFACE);
                stroke = hover ? OUTLINE : BORDER;
            }

            int w = b.getWidth();
            int h = b.getHeight();
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1f, h - 1f, RADIUS_SM, RADIUS_SM));
            g2.setColor(stroke);
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1.5f, h - 1.5f, RADIUS_SM, RADIUS_SM));
            g2.dispose();
            super.paint(g, c);
        }
    }
}
