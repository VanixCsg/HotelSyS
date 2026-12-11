package com.sistemahotelero.ui;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** Compact date selector with a month calendar and optional clear action. */
public final class DatePickerField extends JPanel {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale SPANISH = Locale.forLanguageTag("es");
    private final JLabel valueLabel = new JLabel("Seleccionar fecha", SwingConstants.LEFT);
    private final JButton chooseButton = HotelTheme.createSecondaryButton("Elegir fecha");
    private final boolean optional;
    private LocalDate value;

    public DatePickerField(boolean optional) {
        super(new BorderLayout(8, 0));
        this.optional = optional;
        setOpaque(false);
        valueLabel.setFont(HotelTheme.BODY);
        valueLabel.setForeground(HotelTheme.MUTED);
        add(valueLabel, BorderLayout.CENTER);
        add(chooseButton, BorderLayout.EAST);
        chooseButton.addActionListener(e -> openCalendar());
        setToolTipText("Selecciona la fecha desde el calendario (dd/MM/aaaa).");
    }

    public LocalDate getDate() { return value; }

    public void setDate(LocalDate date) {
        value = date;
        valueLabel.setText(date == null ? "Seleccionar fecha" : FORMAT.format(date));
        valueLabel.setForeground(date == null ? HotelTheme.MUTED : HotelTheme.TEXT);
    }

    public void setDateEnabled(boolean enabled) {
        chooseButton.setEnabled(enabled);
        valueLabel.setEnabled(enabled);
    }

    private void openCalendar() {
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Seleccionar fecha", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        YearMonth[] month = {YearMonth.from(value == null ? LocalDate.now() : value)};
        JPanel calendar = new JPanel(new BorderLayout(4, 8));
        renderCalendar(calendar, month, dialog);
        root.add(calendar, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        if (optional) {
            JButton clear = new JButton("Sin fecha");
            clear.addActionListener(e -> { setDate(null); dialog.dispose(); });
            actions.add(clear);
        }
        JButton close = new JButton("Cerrar"); close.addActionListener(e -> dialog.dispose()); actions.add(close);
        root.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(root); dialog.pack(); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
    }

    private void renderCalendar(JPanel calendar, YearMonth[] month, JDialog dialog) {
        calendar.removeAll();
        JPanel heading = new JPanel(new BorderLayout(8, 0));
        JButton previous = new JButton("‹");
        JButton next = new JButton("›");
        JLabel monthLabel = new JLabel(month[0].getMonth().getDisplayName(TextStyle.FULL, SPANISH)
                + " " + month[0].getYear(), SwingConstants.CENTER);
        monthLabel.setFont(HotelTheme.LABEL_SM.deriveFont(java.awt.Font.BOLD, 13f));
        previous.addActionListener(e -> { month[0] = month[0].minusMonths(1); renderCalendar(calendar, month, dialog); });
        next.addActionListener(e -> { month[0] = month[0].plusMonths(1); renderCalendar(calendar, month, dialog); });
        heading.add(previous, BorderLayout.WEST); heading.add(monthLabel, BorderLayout.CENTER); heading.add(next, BorderLayout.EAST);
        calendar.add(heading, BorderLayout.NORTH);
        JPanel days = new JPanel(new GridLayout(0, 7, 3, 3));
        for (DayOfWeek day : DayOfWeek.values()) days.add(new JLabel(day.getDisplayName(TextStyle.SHORT, SPANISH), SwingConstants.CENTER));
        int offset = month[0].atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < offset; i++) days.add(new JLabel(""));
        for (int d = 1; d <= month[0].lengthOfMonth(); d++) {
            LocalDate date = month[0].atDay(d);
            JButton day = new JButton(Integer.toString(d));
            day.setEnabled(!date.isBefore(LocalDate.now()));
            day.addActionListener(e -> { setDate(date); dialog.dispose(); });
            days.add(day);
        }
        calendar.add(days, BorderLayout.CENTER);
        calendar.revalidate(); calendar.repaint();
    }
}
