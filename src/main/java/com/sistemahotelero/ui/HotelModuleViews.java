package com.sistemahotelero.ui;

import com.sistemahotelero.dao.ClienteDao;
import com.sistemahotelero.dao.HabitacionDao;
import com.sistemahotelero.dao.HotelOperationsDao;
import com.sistemahotelero.model.Cliente;
import com.sistemahotelero.model.Habitacion;
import com.sistemahotelero.model.Usuario;
import com.sistemahotelero.security.RolePermissions;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.JTextComponent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Stitch-aligned Swing screens for operational, financial, and administration modules. */
public final class HotelModuleViews {
    private static final HotelOperationsDao DAO = new HotelOperationsDao();
    private static final ClienteDao CLIENTES = new ClienteDao();
    private static final HabitacionDao HABITACIONES = new HabitacionDao();
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-PA"));

    private HotelModuleViews() {}

    private static final class CancelledFormAction extends RuntimeException {}

    private record ClienteOpcion(Cliente cliente) {
        @Override public String toString() { return cliente.nombreCompleto() + " · " + cliente.documento(); }
    }

    public static JPanel create(String module, Usuario user) throws SQLException {
        RolePermissions.Module permissionModule = switch (module) {
            case "Reservas" -> RolePermissions.Module.RESERVAS;
            case "Disponibilidad" -> RolePermissions.Module.DISPONIBILIDAD;
            case "Servicios" -> RolePermissions.Module.SERVICIOS;
            case "Check-in" -> RolePermissions.Module.CHECK_IN;
            case "Check-out" -> RolePermissions.Module.CHECK_OUT;
            case "Pagos" -> RolePermissions.Module.PAGOS;
            case "Reportes" -> RolePermissions.Module.REPORTES;
            case "Usuarios" -> RolePermissions.Module.USUARIOS;
            case "Mantenimiento" -> RolePermissions.Module.MANTENIMIENTO;
            default -> null;
        };
        if (permissionModule != null) RolePermissions.requirePermission(user, permissionModule, RolePermissions.Action.VIEW);
        return switch (module) {
            case "Reservas" -> reservas(user);
            case "Disponibilidad" -> disponibilidad();
            case "Servicios" -> servicios(user);
            case "Check-in" -> checks(user, true);
            case "Check-out" -> checks(user, false);
            case "Pagos" -> pagos(user);
            case "Reportes" -> reportes();
            case "Usuarios" -> {
                if (!user.tieneRol("Administrador")) {
                    throw new SecurityException("Solo una cuenta administradora puede gestionar usuarios.");
                }
                yield usuarios(user);
            }
            case "Mantenimiento" -> MantenimientoPanel.create(user);
            default -> null;
        };
    }

    private static JPanel page(String description, Component action) {
        JPanel page = new JPanel(new BorderLayout(12, 16));
        page.setBackground(HotelTheme.BACKGROUND);
        JPanel hero = new JPanel(new BorderLayout(16, 0));
        hero.setOpaque(false);
        JLabel d = new JLabel(description);
        d.setFont(HotelTheme.BODY);
        d.setForeground(HotelTheme.MUTED);
        hero.add(d, BorderLayout.CENTER);
        if (action != null) {
            JPanel actionSlot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actionSlot.setOpaque(false);
            actionSlot.add(action);
            hero.add(actionSlot, BorderLayout.EAST);
        }
        page.add(hero, BorderLayout.NORTH);
        return page;
    }

    private static JPanel card(String title, String subtitle, Component right, Component content) {
        JPanel panel = HotelTheme.createCard(title, subtitle, right);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel actions(Component... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        for (Component c : items) p.add(c);
        return p;
    }

    private static String escapeHtml(String value){
        return value==null?"":value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
                .replace("\"","&quot;").replace("'","&#39;");
    }

    private static JPanel labeledControl(String title, JComponent control) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        JLabel label = HotelTheme.createLabel(title);
        label.setBorder(BorderFactory.createEmptyBorder(0, 1, 5, 0));
        JLabel feedback = new JLabel(" ");
        feedback.setFont(HotelTheme.LABEL_SM);
        feedback.setForeground(HotelTheme.DANGER);
        feedback.setAlignmentX(Component.LEFT_ALIGNMENT);
        control.putClientProperty("hotelsys.fieldLabel", title);
        control.putClientProperty("hotelsys.fieldFeedback", feedback);
        control.setAlignmentX(Component.LEFT_ALIGNMENT);
        control.setPreferredSize(new Dimension(HotelTheme.FIELD_MIN_WIDTH, HotelTheme.FIELD_HEIGHT));
        control.setMinimumSize(new Dimension(HotelTheme.FIELD_MIN_WIDTH, HotelTheme.FIELD_HEIGHT));
        control.setMaximumSize(new Dimension(Integer.MAX_VALUE, HotelTheme.FIELD_HEIGHT));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.add(label);
        group.add(control);
        group.add(feedback);
        return group;
    }

    private static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        HotelTheme.styleTable(t);
        for (int i = 0; i < model.getColumnCount(); i++) {
            String heading = model.getColumnName(i).toLowerCase(Locale.ROOT);
            int width = 120;
            if (heading.equals("id") || heading.equals("pago") || heading.equals("reserva")) width = 72;
            else if (heading.contains("fecha") || heading.contains("entrada") || heading.contains("salida") || heading.contains("registrado")) width = 115;
            else if (heading.contains("cliente") || heading.contains("servicio") || heading.contains("habitación")) width = 165;
            else if (heading.contains("descripción")) width = 220;
            else if (heading.contains("estado") || heading.contains("método") || heading.contains("activo")) width = 115;
            else if (heading.contains("cantidad") || heading.contains("huéspedes")) width = 92;
            t.getColumnModel().getColumn(i).setPreferredWidth(width);
        }
        return t;
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static JScrollPane scroll(JTable t) { return HotelTheme.createTableScroll(t); }

    private static JPanel notice(String text) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(HotelTheme.SURFACE);
        p.setBorder(BorderFactory.createEmptyBorder(32, 12, 32, 12));
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(HotelTheme.BODY);
        l.setForeground(HotelTheme.MUTED);
        p.add(l);
        return p;
    }

    private static void emptyState(JTable table, JScrollPane scroll, String text) {
        scroll.setViewportView(table.getRowCount() == 0 ? notice(text) : table);
    }

    private static void message(Component parent, String text, boolean error) {
        JOptionPane.showMessageDialog(parent,
                HotelTheme.createAlertBanner(text, error ? "error" : "success", null),
                error ? "HotelSys · Aviso" : "HotelSys · Listo",
                JOptionPane.PLAIN_MESSAGE);
    }

    @FunctionalInterface private interface SqlAction { void run() throws SQLException; }

    private static void executeSql(SqlAction action) {
        try { action.run(); }
        catch (SQLException ex) { throw new IllegalStateException(UiMessages.forProblem(ex)); }
    }

    private static JPanel fields(Object[][] rows) {
        int columns = Toolkit.getDefaultToolkit().getScreenSize().width < 900 ? 1 : (rows.length >= 3 ? 2 : 1);
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(HotelTheme.SURFACE);
        p.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        GridBagConstraints cell = new GridBagConstraints();
        cell.insets = new Insets(0, 0, 12, 14);
        cell.anchor = GridBagConstraints.NORTHWEST;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.weightx = 1;
        int column = 0, rowIndex = 0;
        for (Object[] row : rows) {
            String title = (String) row[0];
            Component control = (Component) row[1];
            JComponentSupport.style(control, title);
            boolean wide = columns == 2 && (title.toLowerCase(Locale.ROOT).contains("descripción")
                    || title.toLowerCase(Locale.ROOT).contains("observaciones")
                    || title.toLowerCase(Locale.ROOT).contains("correo"));
            JPanel group = new JPanel();
            group.setOpaque(false);
            group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
            boolean required = FormValidation.isRequiredLabel(title.toLowerCase(Locale.ROOT));
            JLabel label = HotelTheme.createLabel(title + (required && !title.contains("*") ? " *" : ""));
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            label.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
            JLabel feedback = new JLabel(" ");
            feedback.setAlignmentX(Component.LEFT_ALIGNMENT);
            feedback.setFont(HotelTheme.LABEL_SM);
            feedback.setForeground(HotelTheme.DANGER);
            group.add(label);
            if (control instanceof JTextArea area) {
                JScrollPane areaScroll = new JScrollPane(area);
                areaScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
                areaScroll.setPreferredSize(new Dimension(wide ? 600 : 320, 96));
                areaScroll.setMinimumSize(new Dimension(220, 96));
                group.add(areaScroll);
                if(area.getClientProperty("hotelsys.extraFieldComponent") instanceof JComponent extra){
                    extra.setAlignmentX(Component.LEFT_ALIGNMENT);
                    group.add(extra);
                }
            } else if (control instanceof JComponent jc) {
                jc.setAlignmentX(Component.LEFT_ALIGNMENT);
                group.add(jc);
                if(jc.getClientProperty("hotelsys.extraFieldComponent") instanceof JComponent extra){
                    extra.setAlignmentX(Component.LEFT_ALIGNMENT);
                    group.add(extra);
                }
            }
            group.add(feedback);
            group.setAlignmentX(Component.LEFT_ALIGNMENT);
            boolean hasExtra=control instanceof JComponent jc&&jc.getClientProperty("hotelsys.extraFieldComponent") instanceof JComponent;
            int groupHeight=control instanceof JTextArea?(hasExtra?164:144):hasExtra?102:82;
            group.setPreferredSize(new Dimension(wide ? 620 : 310, groupHeight));
            group.setMinimumSize(new Dimension(220, groupHeight));
            if (control instanceof JComponent jc) {
                jc.putClientProperty("hotelsys.fieldLabel", title);
                jc.putClientProperty("hotelsys.fieldFeedback", feedback);
            }
            cell.gridx = column;
            cell.gridy = rowIndex;
            cell.gridwidth = wide ? columns : 1;
            cell.weightx = wide ? columns : 1;
            cell.insets = new Insets(0, 0, 12, wide ? 0 : 14);
            p.add(group, cell);
            if (wide) { column = 0; rowIndex++; }
            else if (++column >= columns) { column = 0; rowIndex++; }
        }
        int rowsUsed = rowIndex + (column > 0 ? 1 : 0);
        p.setPreferredSize(new Dimension(columns == 2 ? 680 : 400, Math.max(100, rowsUsed * 96 + 28)));
        return p;
    }

    private static void showForm(Component parent, String title, JPanel content, Runnable save) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout(0, 0));
        dialog.getContentPane().setBackground(HotelTheme.SURFACE);
        FormValidation validation = FormValidation.attach(content);

        JPanel heading = new JPanel(new BorderLayout());
        heading.setBackground(HotelTheme.SURFACE);
        heading.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, HotelTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 20, 12, 20)));
        JLabel hTitle = new JLabel(title);
        hTitle.setFont(HotelTheme.HEADLINE);
        hTitle.setForeground(HotelTheme.TEXT);
        heading.add(hTitle, BorderLayout.CENTER);
        dialog.add(heading, BorderLayout.NORTH);

        JScrollPane formScroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        Dimension requestedSize=content.getClientProperty("hotelsys.dialogSize") instanceof Dimension d?d:new Dimension(780,680);
        int width = Math.min(requestedSize.width, Math.max(520, screen.width - 80));
        int height = Math.min(requestedSize.height, Math.max(380, screen.height - 110));
        formScroll.setPreferredSize(new Dimension(width - 28, Math.min(height - 130, Math.max(250, content.getPreferredSize().height))));
        dialog.add(formScroll, BorderLayout.CENTER);

        JButton cancel = HotelTheme.createSecondaryButton("Cancelar");
        JButton accept = HotelTheme.createPrimaryButton("Guardar");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setBackground(HotelTheme.SURFACE);
        buttons.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, HotelTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 20, 14, 20)));
        buttons.add(cancel);
        buttons.add(accept);
        dialog.add(buttons, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dialog.dispose());
        accept.addActionListener(e -> {
            if (!validation.validateVisible()) return;
            try {
                save.run();
                dialog.dispose();
            } catch (CancelledFormAction ignored) {
                /* Keep the form open after a declined role change. */
            } catch (Exception ex) {
                boolean attachedToField=ex instanceof IllegalArgumentException&&validation.showBusinessError(ex.getMessage());
                if(!attachedToField)message(dialog,UiMessages.forProblem(ex),true);
            }
        });
        dialog.pack();
        dialog.setSize(Math.min(width, Math.max(520, content.getPreferredSize().width + 40)),
                Math.min(height, Math.max(400, content.getPreferredSize().height + 140)));
        dialog.setMinimumSize(new Dimension(Math.min(520, width), Math.min(400, height)));
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().setDefaultButton(accept);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setVisible(true);
    }

    private static class JComponentSupport {
        static void style(Object o, String label) {
            String name = label.toLowerCase(Locale.ROOT);
            int max = 255;
            String allowed = ".*";
            if (o instanceof JTextArea area) {
                max = name.contains("observaciones") ? 500 : 255;
                InputFilters.install(area, "(?s).*", max);
                area.setFont(HotelTheme.BODY);
                area.setForeground(HotelTheme.TEXT);
                area.setLineWrap(true);
                area.setWrapStyleWord(true);
                area.setBorder(BorderFactory.createCompoundBorder(
                        new HotelTheme.RoundedBorder(HotelTheme.BORDER, HotelTheme.RADIUS_SM, 1),
                        BorderFactory.createEmptyBorder(7, 9, 7, 9)));
                area.setPreferredSize(new Dimension(360, 96));
                area.setMinimumSize(new Dimension(220, 96));
                area.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
            } else if (o instanceof JTextComponent field) {
                if (name.contains("nombre de usuario")) { max = 20; allowed = "[A-Za-z0-9._-]*"; }
                else if (name.contains("nombre completo")) { max = 50; allowed = "[\\p{L} '-]*"; }
                else if (name.contains("nombre del servicio")) { max = 80; allowed = "[\\p{L} ]*"; }
                else if (name.contains("contraseña")) { max = 100; allowed = "(?s).*"; }
                else if (name.contains("correo")) { max = 80; allowed = "[^\\s]*"; }
                else if (name.contains("precio") || name.contains("descuento") || name.contains("efectivo recibido")) { max = 12; allowed = "\\d*(?:\\.\\d{0,2})?"; }
                else if (name.contains("número de tarjeta")) { max = 16; allowed = "[0-9]*"; }
                else if (name.contains("titular")) { max = 50; allowed = "[\\p{L} .'-]*"; }
                else if (name.contains("vencimiento")) { max = 5; allowed = "[0-9/]*"; }
                else if (name.contains("autorización")) { max = 12; allowed = "[A-Za-z0-9]*"; }
                else if (name.contains("referencia de transferencia")) { max = 20; allowed = "[A-Za-z0-9-]*"; }
                else if (name.contains("observaciones")) max = 500;
                InputFilters.install(field, allowed, max);
                if (field instanceof JTextField tf) {
                    HotelTheme.styleField(tf);
                } else {
                    field.setFont(HotelTheme.BODY);
                    field.setForeground(HotelTheme.TEXT);
                }
                int width = name.contains("descripción") || name.contains("observaciones") || name.contains("correo")
                        ? 360 : name.contains("nombre") ? 320 : HotelTheme.FIELD_SHORT_WIDTH;
                field.setPreferredSize(new Dimension(width, HotelTheme.FIELD_HEIGHT));
                field.setMinimumSize(new Dimension(HotelTheme.FIELD_MIN_WIDTH, HotelTheme.FIELD_HEIGHT));
                field.setMaximumSize(new Dimension(Integer.MAX_VALUE, HotelTheme.FIELD_HEIGHT));
            } else if (o instanceof JComboBox<?> c) {
                c.setFont(HotelTheme.BODY);
                c.setBackground(HotelTheme.SURFACE);
                c.setPreferredSize(new Dimension(HotelTheme.FIELD_MIN_WIDTH, HotelTheme.FIELD_HEIGHT));
                c.setMinimumSize(new Dimension(HotelTheme.FIELD_MIN_WIDTH, HotelTheme.FIELD_HEIGHT));
                c.setMaximumSize(new Dimension(Integer.MAX_VALUE, HotelTheme.FIELD_HEIGHT));
            } else if (o instanceof JSpinner s) {
                s.setFont(HotelTheme.BODY);
                s.setPreferredSize(new Dimension(HotelTheme.FIELD_SHORT_WIDTH, HotelTheme.FIELD_HEIGHT));
                s.setMinimumSize(new Dimension(150, HotelTheme.FIELD_HEIGHT));
                s.setMaximumSize(new Dimension(Integer.MAX_VALUE, HotelTheme.FIELD_HEIGHT));
            }
        }
    }

    private static LocalDate day(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static void setDay(JSpinner spinner, LocalDate value) {
        spinner.setValue(Date.from(value.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    private static JSpinner date(LocalDate value) {
        Date v = Date.from(value.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner s = new JSpinner(new SpinnerDateModel(v, null, null, java.util.Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "dd/MM/yyyy"));
        return s;
    }

    private static void reloadReservations(DefaultTableModel m) throws SQLException {
        m.setRowCount(0);
        for (var r : DAO.reservas()) {
            m.addRow(new Object[]{r.id(), r.cliente(), r.habitacion(), r.entrada(), r.salida(), r.huespedes(), MONEY.format(r.total()), r.estado()});
        }
    }

    private static int selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Selecciona primero un registro.");
        return ((Number) table.getValueAt(table.convertRowIndexToModel(row), 0)).intValue();
    }

    private static JPanel reservas(Usuario user) throws SQLException {
        JButton nuevo = HotelTheme.createPrimaryButton("+ Nueva reserva");
        JPanel page = page("Consulta, confirma y administra las estadías del hotel.", nuevo);

        DefaultTableModel m = model("ID", "Cliente", "Habitación", "Entrada", "Salida", "Huéspedes", "Total", "Estado");
        JTable t = table(m);
        JScrollPane tableScroll = scroll(t);
        JButton refresh = HotelTheme.createSecondaryButton("Actualizar");
        JButton confirm = HotelTheme.createSecondaryButton("Confirmar");
        JButton cancel = HotelTheme.createDangerButton("Cancelar reserva");
        confirm.setEnabled(false);
        cancel.setEnabled(false);

        JPanel body = new JPanel(new BorderLayout(10, 12));
        body.setOpaque(false);
        body.add(tableScroll, BorderLayout.CENTER);
        page.add(card("Reservas registradas", "Seleccione una fila para confirmar o cancelar",
                actions(refresh, confirm, cancel), body), BorderLayout.CENTER);

        Runnable load = () -> {
            try {
                reloadReservations(m);
                emptyState(t, tableScroll, "Todavía no hay reservas registradas.");
            } catch (Exception ex) { message(page, UiMessages.forProblem(ex), true); }
        };
        t.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean hasRow = t.getSelectedRow() >= 0;
                confirm.setEnabled(hasRow);
                cancel.setEnabled(hasRow);
            }
        });
        refresh.addActionListener(e -> load.run());
        confirm.addActionListener(e -> {
            try {
                RolePermissions.requirePermission(user, RolePermissions.Module.RESERVAS, RolePermissions.Action.EDIT);
                DAO.confirmarReserva(selectedId(t));
                load.run();
                message(page, "La reserva quedó confirmada.", false);
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        cancel.addActionListener(e -> {
            try {
                RolePermissions.requirePermission(user, RolePermissions.Module.RESERVAS, RolePermissions.Action.DELETE);
                int id = selectedId(t);
                if (JOptionPane.showConfirmDialog(page,
                        "¿Cancelar la reserva #" + id + "? Se recalculará el estado de la habitación considerando las demás reservas.",
                        "Confirmar cancelación", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                DAO.cancelarReserva(id);
                load.run();
                message(page, "Reserva cancelada y habitación liberada.", false);
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        nuevo.addActionListener(e -> {
            try {
                RolePermissions.requirePermission(user, RolePermissions.Module.RESERVAS, RolePermissions.Action.CREATE);
                nuevaReserva(page, load, user);
            } catch (SecurityException ex) { message(page, ex.getMessage(), true); }
        });
        load.run();
        return page;
    }

    private static void nuevaReserva(Component parent, Runnable load, Usuario user) {
        try {
            List<Cliente> clients = CLIENTES.buscar("");
            if (clients.isEmpty()) {
                message(parent, "Primero registra un cliente para crear una reserva.", true);
                return;
            }
            JComboBox<ClienteOpcion> cliente = new JComboBox<>(clients.stream().map(ClienteOpcion::new).toArray(ClienteOpcion[]::new));
            JSpinner in = date(LocalDate.now()), out = date(LocalDate.now().plusDays(1));
            JComboBox<Habitacion> room = new JComboBox<>();
            JSpinner guests = new JSpinner(new SpinnerNumberModel(1, 1, 6, 1));
            JLabel roomCapacityInfo=new JLabel("Selecciona una habitación para consultar su capacidad.");
            roomCapacityInfo.setFont(HotelTheme.LABEL_SM);
            roomCapacityInfo.setForeground(HotelTheme.MUTED);
            room.putClientProperty("hotelsys.extraFieldComponent",roomCapacityInfo);
            roomCapacityInfo.setToolTipText("La cantidad mínima y máxima depende del tipo y de la capacidad registrada.");
            JTextField discount = new JTextField("0.00");
            JTextArea observations = new JTextArea();
            JLabel observationsCounter = new JLabel("0 / 500 caracteres");
            observationsCounter.setFont(HotelTheme.LABEL_SM);
            observationsCounter.setForeground(HotelTheme.MUTED);
            observations.putClientProperty("hotelsys.extraFieldComponent",observationsCounter);
            observations.getDocument().addDocumentListener(new DocumentListener() {
                private void updateCounter() {
                    int count=observations.getText().codePointCount(0,observations.getText().length());
                    observationsCounter.setText(count+" / 500 caracteres");
                    observationsCounter.setForeground(count>=500?HotelTheme.DANGER:count>=450?HotelTheme.WARNING:HotelTheme.MUTED);
                }
                @Override public void insertUpdate(DocumentEvent e) { updateCounter(); }
                @Override public void removeUpdate(DocumentEvent e) { updateCounter(); }
                @Override public void changedUpdate(DocumentEvent e) { updateCounter(); }
            });

            JPanel form = fields(new Object[][]{
                    {"Cliente", cliente}, {"Entrada", in}, {"Salida", out},
                    {"Habitación", room}, {"Huéspedes", guests},
                    {"Descuento fijo ($)", discount}, {"Observaciones", observations}
            });
            JLabel availabilityInfo = (JLabel) room.getClientProperty("hotelsys.fieldFeedback");
            JLabel estimateDetails=new JLabel("Selecciona fechas y una habitación para calcular el importe.");
            estimateDetails.setFont(HotelTheme.BODY_SM);
            estimateDetails.setForeground(HotelTheme.MUTED);
            JPanel estimateCard=HotelTheme.createCard("Estimado de hospedaje","Se actualiza al cambiar fechas, habitación o descuento.",null);
            estimateCard.add(estimateDetails,BorderLayout.CENTER);
            estimateCard.setBorder(BorderFactory.createCompoundBorder(
                    new HotelTheme.RoundedBorder(HotelTheme.BORDER,HotelTheme.RADIUS_MD,1),
                    BorderFactory.createEmptyBorder(8,12,10,12)));
            estimateCard.setPreferredSize(new Dimension(640,102));
            estimateCard.setMaximumSize(new Dimension(Integer.MAX_VALUE,102));

            JPanel instructionsBanner=HotelTheme.createAlertBanner("Selecciona al cliente, define las fechas y elige una habitación disponible.","info",null);
            JPanel formBody=new JPanel();
            formBody.setOpaque(false);
            formBody.setLayout(new BoxLayout(formBody,BoxLayout.Y_AXIS));
            form.setAlignmentX(Component.LEFT_ALIGNMENT);
            estimateCard.setAlignmentX(Component.LEFT_ALIGNMENT);
            formBody.add(form);
            formBody.add(Box.createVerticalStrut(8));
            formBody.add(estimateCard);
            JPanel reservationContent=new JPanel(new BorderLayout(0,10));
            reservationContent.setBackground(HotelTheme.SURFACE);
            reservationContent.setBorder(BorderFactory.createEmptyBorder(10,12,12,12));
            reservationContent.add(instructionsBanner,BorderLayout.NORTH);
            reservationContent.add(formBody,BorderLayout.CENTER);
            reservationContent.setPreferredSize(new Dimension(900,form.getPreferredSize().height+140));
            reservationContent.putClientProperty("hotelsys.dialogSize",new Dimension(960,800));

            boolean[] refreshingAvailability = {false};
            SpinnerNumberModel guestModel=(SpinnerNumberModel)guests.getModel();
            Runnable updateEstimate=()->{
                Habitacion selectedRoom=(Habitacion)room.getSelectedItem();
                if(selectedRoom==null){
                    estimateDetails.setText("Selecciona fechas válidas y una habitación para calcular el importe.");
                    estimateDetails.setForeground(HotelTheme.MUTED);
                    return;
                }
                try{
                    in.commitEdit();out.commitEdit();
                    BigDecimal amount=new BigDecimal(discount.getText().trim());
                    HotelOperationsDao.EstimadoReserva estimate=DAO.estimarReserva(day(in),day(out),selectedRoom,amount);
                    estimateDetails.setText("<html><b>"+estimate.noches()+" noches</b> × "+MONEY.format(estimate.tarifaNoche())
                            +" = "+MONEY.format(estimate.subtotal())+" de hospedaje&nbsp;&nbsp; | &nbsp;&nbsp;Impuesto: "+MONEY.format(estimate.impuesto())
                            +"&nbsp;&nbsp; | &nbsp;&nbsp;Descuento: "+MONEY.format(estimate.descuento())
                            +"<br><b>Total estimado: "+MONEY.format(estimate.total())+"</b></html>");
                    estimateDetails.setForeground(HotelTheme.TEXT);
                }catch(java.text.ParseException ex){
                    estimateDetails.setText("Escribe las fechas en formato dd/MM/aaaa para ver el estimado.");
                    estimateDetails.setForeground(HotelTheme.WARNING_TEXT);
                }catch(NumberFormatException ex){
                    estimateDetails.setText("Escribe un descuento válido, por ejemplo 0.00.");
                    estimateDetails.setForeground(HotelTheme.WARNING_TEXT);
                }catch(IllegalArgumentException ex){
                    estimateDetails.setText("<html>"+escapeHtml(ex.getMessage())+"</html>");
                    estimateDetails.setForeground(HotelTheme.WARNING_TEXT);
                }
            };
            Runnable updateRoomCapacity=()->{
                Habitacion selectedRoom=(Habitacion)room.getSelectedItem();
                if(selectedRoom==null){
                    roomCapacityInfo.setText("Selecciona una habitación para consultar su capacidad.");
                    roomCapacityInfo.setForeground(HotelTheme.MUTED);
                    guests.setEnabled(false);
                    return;
                }
                HotelOperationsDao.RangoHuespedes range=HotelOperationsDao.rangoHuespedes(selectedRoom);
                if(range.maximo()<range.minimo()){
                    roomCapacityInfo.setText("La capacidad configurada no cumple el mínimo requerido para este tipo.");
                    roomCapacityInfo.setForeground(HotelTheme.DANGER);
                    guests.setEnabled(false);
                    return;
                }
                roomCapacityInfo.setText("Esta habitación admite de "+range.minimo()+" a "+range.maximo()+" huéspedes (capacidad: "+selectedRoom.capacidad()+").");
                roomCapacityInfo.setForeground(HotelTheme.MUTED);
                int current=(Integer)guests.getValue();
                guestModel.setValue(Math.max(range.minimo(),Math.min(current,range.maximo())));
                guestModel.setMinimum(range.minimo());
                guestModel.setMaximum(range.maximo());
                guests.setEnabled(true);
            };
            room.addActionListener(e->{updateRoomCapacity.run();updateEstimate.run();});
            Runnable available = () -> {
                if (refreshingAvailability[0]) return;
                refreshingAvailability[0] = true;
                room.removeAllItems();
                try {
                    in.commitEdit();
                    out.commitEdit();
                    LocalDate start = day(in), end = day(out);
                    if (!end.isAfter(start)) {
                        availabilityInfo.setForeground(HotelTheme.DANGER);
                        availabilityInfo.setText("La salida debe ser posterior a la entrada.");
                        return;
                    }
                    List<Habitacion> rooms = DAO.disponibles(start, end);
                    for (Habitacion h : rooms) room.addItem(h);
                    updateRoomCapacity.run();
                    room.setMaximumRowCount(Math.max(1, Math.min(16, rooms.size())));
                    availabilityInfo.setForeground(rooms.isEmpty() ? HotelTheme.DANGER : HotelTheme.MUTED);
                    availabilityInfo.setText(rooms.isEmpty() ? "No hay habitaciones disponibles para esas fechas."
                            : rooms.size() + " disponibles para estas fechas.");
                } catch (Exception ex) {
                    availabilityInfo.setForeground(HotelTheme.DANGER);
                    String error = ex instanceof java.text.ParseException ? "Revisa el formato de las fechas." : UiMessages.forProblem(ex);
                    availabilityInfo.setText("No se pudo actualizar la disponibilidad. " + error);
                } finally { refreshingAvailability[0] = false;updateEstimate.run(); }
            };
            room.setToolTipText("Las opciones se actualizan al cambiar la entrada o la salida.");
            in.addChangeListener(e -> available.run());
            out.addChangeListener(e -> available.run());
            discount.setToolTipText("Importe fijo en B/.; escribe 0.00 si no aplicarás descuento.");
            discount.getDocument().addDocumentListener(new DocumentListener(){
                @Override public void insertUpdate(DocumentEvent e){updateEstimate.run();}
                @Override public void removeUpdate(DocumentEvent e){updateEstimate.run();}
                @Override public void changedUpdate(DocumentEvent e){updateEstimate.run();}
            });
            observations.setToolTipText("Dato opcional para solicitudes o indicaciones del huésped; máximo 500 caracteres.");
            available.run();

            showForm(parent, "Nueva reserva", reservationContent, () -> {
                ClienteOpcion selected = (ClienteOpcion) cliente.getSelectedItem();
                Habitacion h = (Habitacion) room.getSelectedItem();
                if (selected == null) throw new IllegalArgumentException("Selecciona el cliente para quien se registrará la estadía.");
                if (h == null) throw new IllegalArgumentException("No hay una habitación disponible para estas fechas. Cambia el rango y vuelve a consultar.");
                Cliente c = selected.cliente();
                BigDecimal d;
                try { d = new BigDecimal(discount.getText().trim()); }
                catch (Exception ex) { throw new IllegalArgumentException("Escribe un descuento válido."); }
                if (d.signum() < 0) throw new IllegalArgumentException("El descuento no puede ser negativo. Ingresa 0.00 o un monto positivo.");
                int[] id = {0};
                executeSql(() -> id[0] = DAO.crearReserva(c.id(), day(in), day(out), (Integer) guests.getValue(), d,
                        observations.getText().trim(), h.id(), user.id()));
                load.run();
                message(parent, "Reserva #" + id[0] + " creada correctamente.", false);
            });
        } catch (Exception ex) {
            message(parent, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
        }
    }

    private static JPanel disponibilidad() throws SQLException {
        JPanel page = page("Consulta el estado de las habitaciones para un rango de fechas y la ocupación mensual.", null);
        JSpinner in = date(LocalDate.now()), out = date(LocalDate.now().plusDays(1));
        JComboBox<HabitacionDao.Opcion> type = new JComboBox<>();
        type.addItem(new HabitacionDao.Opcion(0, "Todos los tipos"));
        for (var x : HABITACIONES.tipos()) type.addItem(x);

        JButton search = HotelTheme.createPrimaryButton("Consultar");
        int filterColumns = Toolkit.getDefaultToolkit().getScreenSize().width < 900 ? 2 : 4;
        JPanel filters = new JPanel(new GridLayout(0, filterColumns, 12, 8));
        filters.setOpaque(false);
        filters.add(labeledControl("Entrada", in));
        filters.add(labeledControl("Salida", out));
        filters.add(labeledControl("Tipo de habitación", type));
        JPanel searchSlot = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 22));
        searchSlot.setOpaque(false);
        searchSlot.add(search);
        filters.add(searchSlot);
        FormValidation filterValidation = FormValidation.attach(filters);

        DefaultTableModel m = model("Habitación", "Tipo", "Capacidad", "Tarifa / noche", "Estado en el rango", "Descripción");
        JTable t = table(m);
        JScrollPane tableScroll = scroll(t);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JLabel monthTitle = new JLabel("", SwingConstants.CENTER);
        monthTitle.setFont(HotelTheme.TITLE_MD);
        monthTitle.setForeground(HotelTheme.TEXT);
        JPanel calendarGrid = new JPanel(new GridLayout(0, 7, 6, 6));
        calendarGrid.setBackground(HotelTheme.SURFACE);
        JButton previous = HotelTheme.createSecondaryButton("‹");
        JButton next = HotelTheme.createSecondaryButton("›");
        previous.setPreferredSize(new Dimension(44, HotelTheme.BUTTON_HEIGHT));
        next.setPreferredSize(new Dimension(44, HotelTheme.BUTTON_HEIGHT));

        JPanel monthHeader = new JPanel(new BorderLayout(8, 0));
        monthHeader.setOpaque(false);
        monthHeader.add(previous, BorderLayout.WEST);
        monthHeader.add(monthTitle, BorderLayout.CENTER);
        monthHeader.add(next, BorderLayout.EAST);

        JPanel calendarContent = new JPanel(new BorderLayout(8, 12));
        calendarContent.setBackground(HotelTheme.SURFACE);
        calendarContent.add(monthHeader, BorderLayout.NORTH);
        calendarContent.add(calendarGrid, BorderLayout.CENTER);

        JPanel freeBody = new JPanel(new BorderLayout(0, 10));
        freeBody.setOpaque(false);
        freeBody.add(filters, BorderLayout.NORTH);
        freeBody.add(tableScroll, BorderLayout.CENTER);

        stack.add(card("Ocupación mensual", "Haz clic en un día para consultar disponibilidad inmediata", null, calendarContent));
        stack.add(Box.createVerticalStrut(14));
        stack.add(card("Estado de habitaciones por rango", "Se muestran habitaciones disponibles, reservadas u ocupadas en las fechas seleccionadas.", null, freeBody));
        page.add(stack, BorderLayout.CENTER);

        YearMonth[] visibleMonth = {YearMonth.now()};
        Runnable find = () -> {
            try {
                if (day(in).isBefore(LocalDate.now())) throw new IllegalArgumentException("La entrada no puede ser anterior a hoy.");
                if (!day(out).isAfter(day(in))) throw new IllegalArgumentException("La salida debe ser posterior a la entrada.");
                m.setRowCount(0);
                int typeId = ((HabitacionDao.Opcion) type.getSelectedItem()).id();
                for (Habitacion h : DAO.disponibilidadPorRango(day(in), day(out))) {
                    if (typeId == 0 || h.tipoId() == typeId) {
                        m.addRow(new Object[]{h.numero(), h.tipo(), h.capacidad(), MONEY.format(h.precio()), h.estado(), h.descripcion()});
                    }
                }
                emptyState(t, tableScroll, "No hay habitaciones para mostrar con esos filtros.");
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        };

        Runnable drawCalendar = () -> {
            try {
                var month = visibleMonth[0];
                String monthName = month.atDay(1).getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-PA"));
                monthTitle.setText(monthName.substring(0, 1).toUpperCase(Locale.ROOT) + monthName.substring(1) + " " + month.getYear());
                calendarGrid.removeAll();
                for (String label : new String[]{"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"}) {
                    JLabel dayName = new JLabel(label, SwingConstants.CENTER);
                    dayName.setForeground(HotelTheme.MUTED);
                    dayName.setFont(HotelTheme.LABEL_SM);
                    calendarGrid.add(dayName);
                }
                var counts = DAO.ocupacionMensual(month);
                int total = DAO.totalHabitacionesOperativas();
                int offset = month.atDay(1).getDayOfWeek().getValue() - 1;
                for (int i = 0; i < offset; i++) calendarGrid.add(new JLabel(""));
                for (int n = 1; n <= month.lengthOfMonth(); n++) {
                    LocalDate date = month.atDay(n);
                    int occupied = counts.getOrDefault(date, 0);
                    int pct = total == 0 ? 0 : (int) Math.round(occupied * 100.0 / total);
                    JButton cell = new JButton("<html><center><b>" + n + "</b><br><span style='font-size:10px'>" + occupied + "/" + total + "</span></center></html>");
                    cell.setUI(new javax.swing.plaf.basic.BasicButtonUI());
                    cell.setFont(HotelTheme.BODY_SM);
                    cell.setFocusPainted(false);
                    cell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    cell.setOpaque(true);
                    cell.setContentAreaFilled(true);
                    cell.putClientProperty("hotelsys.styled", Boolean.TRUE);
                    cell.setPreferredSize(new Dimension(74, 48));
                    cell.setBorder(new HotelTheme.RoundedBorder(HotelTheme.BORDER, HotelTheme.RADIUS_SM, 1));
                    cell.setBackground(total == 0 ? HotelTheme.SURFACE_CONTAINER
                            : pct >= 85 ? HotelTheme.DANGER_BG
                            : pct >= 50 ? HotelTheme.WARNING_BG : HotelTheme.SUCCESS_BG);
                    cell.setForeground(total == 0 ? HotelTheme.MUTED
                            : pct >= 85 ? HotelTheme.DANGER_TEXT
                            : pct >= 50 ? HotelTheme.WARNING_TEXT : HotelTheme.SUCCESS_TEXT);
                    cell.setEnabled(!date.isBefore(LocalDate.now()));
                    cell.setToolTipText(date + " · " + occupied + " habitación(es) ocupada(s)");
                    cell.addActionListener(e -> { setDay(in, date); setDay(out, date.plusDays(1)); find.run(); });
                    calendarGrid.add(cell);
                }
                calendarGrid.revalidate();
                calendarGrid.repaint();
            } catch (Exception ex) { message(page, UiMessages.forProblem(ex), true); }
        };

        previous.addActionListener(e -> { visibleMonth[0] = visibleMonth[0].minusMonths(1); drawCalendar.run(); });
        next.addActionListener(e -> { visibleMonth[0] = visibleMonth[0].plusMonths(1); drawCalendar.run(); });
        search.addActionListener(e -> { if (filterValidation.validateVisible()) find.run(); });
        drawCalendar.run();
        find.run();
        return page;
    }

    private static JPanel servicios(Usuario user) throws SQLException {
        boolean canCreateService = RolePermissions.canPerform(user, RolePermissions.Module.SERVICIOS, RolePermissions.Action.CREATE);
        boolean canEditService = RolePermissions.canPerform(user, RolePermissions.Module.SERVICIOS, RolePermissions.Action.EDIT);
        boolean canDeleteService = RolePermissions.canPerform(user, RolePermissions.Module.SERVICIOS, RolePermissions.Action.DELETE);
        boolean canManageService = canCreateService || canEditService || canDeleteService;
        JButton newService = canCreateService ? HotelTheme.createPrimaryButton("+ Nuevo servicio") : null;
        JPanel page = page("Registra consumos adicionales y gestiona el catálogo del hotel.", newService);

        JComboBox<HotelOperationsDao.ReservaFila> reservation = new JComboBox<>(DAO.reservasAlojadas().toArray(HotelOperationsDao.ReservaFila[]::new));
        DefaultTableModel m = model("ID", "Servicio", "Cantidad", "Precio", "Subtotal", "Registrado");
        JTable t = table(m);
        JSpinner count = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        JComboBox<HotelOperationsDao.ServicioFila> service = new JComboBox<>(DAO.servicios(true).toArray(HotelOperationsDao.ServicioFila[]::new));

        JButton add = HotelTheme.createPrimaryButton("Agregar consumo");
        JButton remove = HotelTheme.createDangerButton("Quitar seleccionado");
        add.setEnabled(reservation.getItemCount()>0 && service.getItemCount()>0);
        remove.setEnabled(false);
        t.getSelectionModel().addListSelectionListener(e -> remove.setEnabled(!e.getValueIsAdjusting() && t.getSelectedRow()>=0));
        JButton refresh = HotelTheme.createSecondaryButton("Actualizar");

        JPanel selectors = new JPanel(new GridLayout(1, 3, 12, 0));
        selectors.setOpaque(false);
        selectors.add(labeledControl("Reserva activa", reservation));
        selectors.add(labeledControl("Servicio", service));
        selectors.add(labeledControl("Cantidad", count));
        FormValidation consumptionValidation = FormValidation.attach(selectors);

        JPanel selector = new JPanel(new BorderLayout(8, 10));
        selector.setOpaque(false);
        selector.add(selectors, BorderLayout.CENTER);
        selector.add(actions(add, remove, refresh), BorderLayout.SOUTH);

        JScrollPane tableScroll = scroll(t);
        JPanel body = new JPanel(new BorderLayout(10, 12));
        body.setOpaque(false);
        body.add(selector, BorderLayout.NORTH);
        body.add(tableScroll, BorderLayout.CENTER);

        JButton catalog = canManageService ? HotelTheme.createSecondaryButton("Administrar catálogo") : null;
        if (catalog != null) catalog.addActionListener(e -> catalogoServicios(page,user));

        page.add(card("Consumos de la reserva", "Cargos asociados a la estadía seleccionada", catalog, body), BorderLayout.CENTER);

        Runnable load = () -> {
            try {
                m.setRowCount(0);
                var r = (HotelOperationsDao.ReservaFila) reservation.getSelectedItem();
                if (r != null) {
                    for (var c : DAO.consumos(r.id())) {
                        m.addRow(new Object[]{c.id(), c.servicio(), c.cantidad(), MONEY.format(c.precio()), MONEY.format(c.subtotal()), c.fecha().toLocalDate()});
                    }
                }
                emptyState(t, tableScroll, "Esta reserva todavía no tiene consumos.");
            } catch (Exception ex) { message(page, UiMessages.forProblem(ex), true); }
        };
        reservation.addActionListener(e -> load.run());
        refresh.addActionListener(e -> {
            try {
                reservation.removeAllItems();
                for (var r : DAO.reservasAlojadas()) reservation.addItem(r);
                service.removeAllItems();
                for (var s : DAO.servicios(true)) service.addItem(s);
                load.run();
            } catch (Exception ex) { message(page, UiMessages.forProblem(ex), true); }
        });
        add.addActionListener(e -> {
            if (!consumptionValidation.validateVisible()) return;
            try {
                RolePermissions.requirePermission(user, RolePermissions.Module.SERVICIOS, RolePermissions.Action.CREATE);
                var r = (HotelOperationsDao.ReservaFila) reservation.getSelectedItem();
                var s = (HotelOperationsDao.ServicioFila) service.getSelectedItem();
                if (r == null || s == null) throw new IllegalArgumentException("Selecciona una reserva activa y un servicio.");
                DAO.agregarConsumo(r.id(), s.id(), (Integer) count.getValue());
                load.run();
                message(page, "Consumo agregado a la reserva.", false);
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        remove.addActionListener(e -> {
            try {
                RolePermissions.requirePermission(user, RolePermissions.Module.SERVICIOS, RolePermissions.Action.DELETE);
                int id = selectedId(t);
                if (JOptionPane.showConfirmDialog(page, "¿Quitar este consumo?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                DAO.quitarConsumo(id);
                load.run();
                message(page, "Consumo quitado de la reserva.", false);
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        if (canCreateService) newService.addActionListener(e -> {
            RolePermissions.requirePermission(user, RolePermissions.Module.SERVICIOS, RolePermissions.Action.CREATE);
            formServicio(page, null, () -> refresh.doClick());
        });
        load.run();
        return page;
    }

    private static void catalogoServicios(Component parent, Usuario user) {
        try {
            RolePermissions.requirePermission(user, RolePermissions.Module.SERVICIOS, RolePermissions.Action.VIEW);
            DefaultTableModel m = model("ID", "Servicio", "Descripción", "Precio", "Activo");
            JTable t = table(m);
            JScrollPane tableScroll = scroll(t);
            Runnable load = () -> {
                try {
                    m.setRowCount(0);
                    for (var s : DAO.servicios(false)) {
                        m.addRow(new Object[]{s.id(), s.nombre(), s.descripcion(), MONEY.format(s.precio()), s.activo() ? "Sí" : "No"});
                    }
                    emptyState(t, tableScroll, "No hay servicios en el catálogo.");
                } catch (Exception ex) { message(parent, UiMessages.forProblem(ex), true); }
            };
            load.run();
            boolean canCreate=RolePermissions.canPerform(user,RolePermissions.Module.SERVICIOS,RolePermissions.Action.CREATE);
            boolean canEdit=RolePermissions.canPerform(user,RolePermissions.Module.SERVICIOS,RolePermissions.Action.EDIT);
            boolean canDelete=RolePermissions.canPerform(user,RolePermissions.Module.SERVICIOS,RolePermissions.Action.DELETE);
            JButton add = HotelTheme.createPrimaryButton("Nuevo");
            JButton edit = HotelTheme.createSecondaryButton("Editar");
            JButton toggle = HotelTheme.createSecondaryButton("Activar / desactivar");
            JButton delete = HotelTheme.createDangerButton("Eliminar");
            add.setVisible(canCreate);edit.setVisible(canEdit);toggle.setVisible(canEdit);delete.setVisible(canDelete);
            JPanel panel = new JPanel(new BorderLayout(8, 12));
            panel.setBackground(HotelTheme.SURFACE);
            panel.add(actions(add, edit, toggle, delete), BorderLayout.NORTH);
            panel.add(tableScroll, BorderLayout.CENTER);
            JOptionPane option = new JOptionPane(panel, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION);
            JDialog dialog = option.createDialog(parent, "Catálogo de servicios");
            add.addActionListener(e -> {RolePermissions.requirePermission(user,RolePermissions.Module.SERVICIOS,RolePermissions.Action.CREATE);formServicio(dialog, null, load);});
            edit.addActionListener(e -> {
                try {
                    RolePermissions.requirePermission(user,RolePermissions.Module.SERVICIOS,RolePermissions.Action.EDIT);
                    int id = selectedId(t);
                    var s = DAO.servicios(false).stream().filter(x -> x.id() == id).findFirst().orElseThrow();
                    formServicio(dialog, s, load);
                } catch (Exception ex) { message(dialog, ex.getMessage(), true); }
            });
            toggle.addActionListener(e -> {
                try {
                    RolePermissions.requirePermission(user,RolePermissions.Module.SERVICIOS,RolePermissions.Action.EDIT);
                    int id = selectedId(t);
                    var s = DAO.servicios(false).stream().filter(x -> x.id() == id).findFirst().orElseThrow();
                    DAO.guardarServicio(new HotelOperationsDao.ServicioFila(s.id(), s.nombre(), s.descripcion(), s.precio(), !s.activo()));
                    load.run();
                } catch (Exception ex) { message(dialog, ex.getMessage(), true); }
            });
            delete.addActionListener(e -> {
                try {
                    RolePermissions.requirePermission(user,RolePermissions.Module.SERVICIOS,RolePermissions.Action.DELETE);
                    int id = selectedId(t);
                    if (JOptionPane.showConfirmDialog(dialog, "¿Eliminar el servicio seleccionado?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                    DAO.eliminarServicio(id);
                    load.run();
                } catch (Exception ex) {
                    message(dialog, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
                }
            });
            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            dialog.setSize(Math.min(780, screen.width - 60), Math.min(480, screen.height - 100));
            dialog.setLocationRelativeTo(parent);
            dialog.setVisible(true);
        } catch (Exception ex) { message(parent, UiMessages.forProblem(ex), true); }
    }

    private static void formServicio(Component parent, HotelOperationsDao.ServicioFila old, Runnable reload) {
        JTextField name = new JTextField(old == null ? "" : old.nombre());
        JTextField price = new JTextField(old == null ? "" : old.precio().toPlainString());
        JTextArea desc = new JTextArea(old == null ? "" : old.descripcion());
        JPanel f = fields(new Object[][]{{"Nombre del servicio", name}, {"Precio", price}, {"Descripción", desc}});
        showForm(parent, old == null ? "Nuevo servicio" : "Editar servicio", f, () -> {
            BigDecimal v;
            try { v = new BigDecimal(price.getText().trim()); }
            catch (Exception ex) { throw new IllegalArgumentException("Escribe un precio válido."); }
            executeSql(() -> DAO.guardarServicio(new HotelOperationsDao.ServicioFila(
                    old == null ? 0 : old.id(), name.getText().trim(), desc.getText().trim(), v, old == null || old.activo())));
            reload.run();
        });
    }

    private static JPanel checks(Usuario user, boolean checkin) throws SQLException {
        String state = checkin ? "Pendiente|Confirmada" : "En curso";
        JPanel page = page(checkin ? "Registra la llegada de huéspedes con reserva activa."
                : "Revisa la cuenta, registra el pago pendiente y confirma la salida del huésped.", null);
        DefaultTableModel m = model("ID", "Cliente", "Entrada", "Salida", "Huéspedes", "Habitación", "Total de cuenta", "Estado");
        JTable t = table(m);
        JButton action = HotelTheme.createPrimaryButton(checkin ? "Registrar check-in" : "Registrar check-out");
        JButton registerPayment = HotelTheme.createSecondaryButton("Registrar pago del huésped");
        JButton refresh = HotelTheme.createSecondaryButton("Actualizar");
        action.setEnabled(false);
        registerPayment.setVisible(!checkin);
        registerPayment.setEnabled(false);

        JScrollPane tableScroll = scroll(t);
        JPanel body = new JPanel(new BorderLayout(10, 12));
        body.setOpaque(false);
        body.add(tableScroll, BorderLayout.CENTER);
        page.add(card(checkin ? "Llegadas pendientes" : "Huéspedes alojados",
                checkin ? "Seleccione una reserva para procesar" : "Seleccione al huésped; puede registrar su pago antes de confirmar el Check-out.",
                actions(refresh, registerPayment, action), body), BorderLayout.CENTER);

        Runnable load = () -> {
            try {
                m.setRowCount(0);
                for (var r : DAO.reservasConEstado(state)) {
                    m.addRow(new Object[]{r.id(), r.cliente(), r.entrada(), r.salida(), r.huespedes(), r.habitacion(), MONEY.format(r.total()), r.estado()});
                }
                emptyState(t, tableScroll, checkin ? "No hay llegadas pendientes de check-in." : "No hay huéspedes alojados ahora.");
            } catch (Exception ex) { message(page, UiMessages.forProblem(ex), true); }
        };
        t.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selected=t.getSelectedRow()>=0;
                action.setEnabled(selected);
                registerPayment.setEnabled(!checkin&&selected);
            }
        });
        refresh.addActionListener(e -> load.run());
        registerPayment.addActionListener(e -> {
            try {
                RolePermissions.requirePermission(user,RolePermissions.Module.PAGOS,RolePermissions.Action.CREATE);
                int reservationId=selectedId(t);
                Runnable reloadAndReselect=()->{
                    load.run();
                    for(int row=0;row<m.getRowCount();row++)if(((Number)m.getValueAt(row,0)).intValue()==reservationId){
                        t.setRowSelectionInterval(row,row);break;
                    }
                };
                nuevoPago(page,user,load,reservationId,reloadAndReselect);
            } catch(Exception ex) { message(page,ex instanceof SQLException?UiMessages.forProblem(ex):ex.getMessage(),true); }
        });
        action.addActionListener(e -> {
            try {
                RolePermissions.requirePermission(user,checkin?RolePermissions.Module.CHECK_IN:RolePermissions.Module.CHECK_OUT,RolePermissions.Action.CREATE);
                int id = selectedId(t);
                HotelOperationsDao.Saldo deudaPendiente=null;
                if(!checkin){
                    deudaPendiente=DAO.reservasConSaldo().stream().filter(x->x.reservaId()==id).findFirst().orElse(null);
                    if(deudaPendiente!=null){
                        Object[] options={"Registrar pago ahora","Cerrar con saldo pendiente","Volver"};
                        int choice=JOptionPane.showOptionDialog(page,
                                "La cuenta de esta estadía mantiene un saldo de "+MONEY.format(deudaPendiente.pendiente())+".\n\n"+
                                        "Elige si deseas cobrar antes de cerrar o dejar el saldo pendiente en Pagos.",
                                "Saldo pendiente",JOptionPane.DEFAULT_OPTION,JOptionPane.WARNING_MESSAGE,null,options,options[0]);
                        if(choice==0){
                            RolePermissions.requirePermission(user,RolePermissions.Module.PAGOS,RolePermissions.Action.CREATE);
                            Runnable reloadAndReselect=()->{load.run();for(int row=0;row<m.getRowCount();row++)if(((Number)m.getValueAt(row,0)).intValue()==id){t.setRowSelectionInterval(row,row);break;}};
                            nuevoPago(page,user,load,id,reloadAndReselect);return;
                        }
                        if(choice!=1)return;
                    }
                }
                String notice = checkin ? DAO.realizarCheckIn(id, user.id()) : DAO.realizarCheckOut(id, user.id());
                load.run();
                String debtNotice=!checkin&&deudaPendiente!=null?" La cuenta conserva un saldo de "+MONEY.format(deudaPendiente.pendiente())+" y sigue disponible en Pagos.":"";
                message(page, (checkin ? "Check-in registrado. La habitación está ocupada."
                        : "Check-out registrado. La habitación quedó pendiente de limpieza.")+debtNotice + (notice.isBlank() ? "" : " " + notice), false);
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        load.run();
        return page;
    }

    private static JPanel pagos(Usuario user) throws SQLException {
        JButton newPayment = HotelTheme.createPrimaryButton("+ Registrar pago");
        JPanel page = page("Consulta el historial completo y liquida saldos pendientes.", newPayment);

        DefaultTableModel pendingModel = model("Reserva", "Cliente", "Total", "Pagado", "Pendiente", "Estado");
        JTable pendingTable = table(pendingModel);
        JScrollPane pendingScroll = scroll(pendingTable);
        JButton paySelected = HotelTheme.createPrimaryButton("Registrar pago de la cuenta seleccionada");
        paySelected.setEnabled(false);

        DefaultTableModel m = model("Pago", "Reserva", "Cliente", "Fecha", "Monto", "Método");
        JTable t = table(m);
        JScrollPane tableScroll = scroll(t);
        JButton refresh = HotelTheme.createSecondaryButton("Actualizar");

        JTabbedPane tabs=new JTabbedPane();
        JPanel pendingBody=new JPanel(new BorderLayout(10,12));pendingBody.setOpaque(false);
        pendingBody.add(HotelTheme.createAlertBanner("Aquí aparecen las reservas con saldo por cobrar. Selecciona al huésped para registrar su pago.","info",null),BorderLayout.NORTH);
        pendingBody.add(pendingScroll,BorderLayout.CENTER);
        pendingBody.add(actions(paySelected),BorderLayout.SOUTH);
        tabs.addTab("Cuentas pendientes",pendingBody);
        JPanel historyBody=new JPanel(new BorderLayout());historyBody.setOpaque(false);historyBody.add(tableScroll,BorderLayout.CENTER);
        tabs.addTab("Historial de pagos",historyBody);
        page.add(card("Cuentas y pagos", "Saldos por cobrar y transacciones registradas", refresh, tabs), BorderLayout.CENTER);

        Runnable load = () -> {
            try {
                pendingTable.clearSelection();
                paySelected.setEnabled(false);
                pendingModel.setRowCount(0);
                for(var balance:DAO.reservasConSaldo())pendingModel.addRow(new Object[]{balance.reservaId(),balance.cliente(),MONEY.format(balance.total()),MONEY.format(balance.pagado()),MONEY.format(balance.pendiente()),balance.estado()});
                emptyState(pendingTable,pendingScroll,"No hay cuentas pendientes de pago.");
                m.setRowCount(0);
                for (var p : DAO.pagosRecientes()) {
                    m.addRow(new Object[]{p.id(), p.reservaId(), p.cliente(), p.fecha().toLocalDate(), MONEY.format(p.monto()), p.metodo()});
                }
                emptyState(t, tableScroll, "Todavía no se han registrado pagos.");
            } catch (Exception ex) { message(page, UiMessages.forProblem(ex), true); }
        };
        pendingTable.getSelectionModel().addListSelectionListener(e->paySelected.setEnabled(!e.getValueIsAdjusting()&&pendingTable.getSelectedRow()>=0));
        refresh.addActionListener(e -> load.run());
        newPayment.addActionListener(e -> {
            RolePermissions.requirePermission(user,RolePermissions.Module.PAGOS,RolePermissions.Action.CREATE);
            nuevoPago(page, user, load);
        });
        paySelected.addActionListener(e->{
            RolePermissions.requirePermission(user,RolePermissions.Module.PAGOS,RolePermissions.Action.CREATE);
            int row=pendingTable.getSelectedRow();if(row<0)return;
            int reservationId=((Number)pendingModel.getValueAt(row,0)).intValue();
            nuevoPago(page,user,load,reservationId,null);
        });
        load.run();
        return page;
    }

    private static void nuevoPago(Component parent, Usuario user, Runnable load) {
        nuevoPago(parent,user,load,null,null);
    }

    private static void nuevoPago(Component parent, Usuario user, Runnable load, Integer preselectedReservation, Runnable afterPayment) {
        try {
            RolePermissions.requirePermission(user,RolePermissions.Module.PAGOS,RolePermissions.Action.CREATE);
            List<HotelOperationsDao.Saldo> balances = DAO.reservasConSaldo();
            if (balances.isEmpty()) {
                message(parent, "No hay reservas con saldo pendiente.", false);
                return;
            }
            List<HotelOperationsDao.Opcion> methods = DAO.metodosPago();
            if (methods.isEmpty()) throw new IllegalArgumentException("No hay métodos de pago configurados.");

            JComboBox<HotelOperationsDao.Saldo> reserva = new JComboBox<>(balances.toArray(HotelOperationsDao.Saldo[]::new));
            if(preselectedReservation!=null){
                int matchingIndex=pendingBalanceIndex(balances,preselectedReservation);
                if(matchingIndex<0){
                    message(parent,"La reserva seleccionada no tiene saldo pendiente. No se abrió el pago para evitar cobrar otra cuenta.",true);
                    return;
                }
                reserva.setSelectedIndex(matchingIndex);
                reserva.setEnabled(false);
            }
            JComboBox<HotelOperationsDao.Opcion> metodo = new JComboBox<>(methods.toArray(HotelOperationsDao.Opcion[]::new));
            JTextField recibido = new JTextField(), cardNumber = new JTextField(), holder = new JTextField(),
                    expiry = new JTextField(), authorization = new JTextField(), reference = new JTextField();
            JLabel saldo = new JLabel();
            saldo.setFont(HotelTheme.TITLE_LG);
            saldo.setForeground(HotelTheme.PRIMARY);
            JComboBox<HotelOperationsDao.CuentaBanco> cuenta = new JComboBox<>(DAO.cuentasBanco().toArray(HotelOperationsDao.CuentaBanco[]::new));

            reserva.addActionListener(e -> {
                var x = (HotelOperationsDao.Saldo) reserva.getSelectedItem();
                saldo.setText(x == null ? "—" : MONEY.format(x.pendiente()));
            });
            HotelOperationsDao.Saldo initialBalance=(HotelOperationsDao.Saldo)reserva.getSelectedItem();
            if(initialBalance!=null)saldo.setText(MONEY.format(initialBalance.pendiente()));

            JPanel common = fields(new Object[][]{{"Reserva con saldo", reserva}, {"Saldo a cancelar", saldo}, {"Método de pago", metodo}});
            JPanel methodDetails = new JPanel(new CardLayout());
            methodDetails.setOpaque(false);
            methodDetails.add(fields(new Object[][]{{"Efectivo recibido", recibido}}), "cash");
            methodDetails.add(fields(new Object[][]{
                    {"Número de tarjeta (16 dígitos)", cardNumber}, {"Titular", holder},
                    {"Vencimiento (MM/AA)", expiry}, {"Autorización", authorization}
            }), "card");
            methodDetails.add(fields(new Object[][]{
                    {"Cuenta bancaria del hotel", cuenta}, {"Referencia de transferencia", reference}
            }), "transfer");
            methodDetails.add(notice("Este método no requiere datos adicionales."), "other");

            Runnable switchMethod = () -> {
                String n = ((HotelOperationsDao.Opcion) metodo.getSelectedItem()).nombre().toLowerCase(Locale.ROOT);
                String key = n.equals("efectivo") ? "cash" : n.startsWith("tarjeta") ? "card" : n.equals("transferencia") ? "transfer" : "other";
                ((CardLayout) methodDetails.getLayout()).show(methodDetails, key);
            };
            metodo.addActionListener(e -> switchMethod.run());
            switchMethod.run();

            JPanel form = new JPanel();
            form.setBackground(HotelTheme.SURFACE);
            form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
            form.add(common);
            form.add(methodDetails);

            showForm(parent, "Registrar pago", form, () -> {
                var r = (HotelOperationsDao.Saldo) reserva.getSelectedItem();
                var pm = (HotelOperationsDao.Opcion) metodo.getSelectedItem();
                if (r == null || pm == null) throw new IllegalArgumentException("Selecciona reserva y método de pago.");
                String n = pm.nombre().toLowerCase(Locale.ROOT);
                BigDecimal cash = null;
                if (n.equals("efectivo")) {
                    try { cash = new BigDecimal(recibido.getText().trim()); }
                    catch (Exception ex) { throw new IllegalArgumentException("Ingresa el efectivo recibido."); }
                }
                HotelOperationsDao.CuentaBanco bank = (HotelOperationsDao.CuentaBanco) cuenta.getSelectedItem();
                HotelOperationsDao.DetallePago detail = new HotelOperationsDao.DetallePago(
                        cash, cardNumber.getText(), holder.getText(), expiry.getText(), authorization.getText(), bank, reference.getText());
                BigDecimal[] change = {BigDecimal.ZERO};
                executeSql(() -> change[0] = DAO.registrarPago(r.reservaId(), pm.id(), user.id(), detail));
                if(afterPayment!=null)afterPayment.run();else load.run();
                message(parent, "Pago registrado por " + MONEY.format(r.pendiente())
                        + (cash != null ? " · cambio: " + MONEY.format(change[0]) : ""), false);
            });
        } catch (Exception ex) {
            message(parent, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
        }
    }

    static int pendingBalanceIndex(List<HotelOperationsDao.Saldo> balances, int reservationId) {
        for(int i=0;i<balances.size();i++)if(balances.get(i).reservaId()==reservationId)return i;
        return -1;
    }

    private static JPanel reportes() throws SQLException {
        JPanel page = page("Consulta ingresos, reservas y ocupación por periodo.", null);
        JSpinner from = date(LocalDate.now().withDayOfMonth(1)), to = date(LocalDate.now());
        JButton run = HotelTheme.createPrimaryButton("Generar reporte");
        int dateColumns = Toolkit.getDefaultToolkit().getScreenSize().width < 900 ? 2 : 3;
        JPanel filters = new JPanel(new GridLayout(0, dateColumns, 12, 8));
        filters.setOpaque(false);
        filters.add(labeledControl("Desde", from));
        filters.add(labeledControl("Hasta", to));
        JPanel runSlot = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 22));
        runSlot.setOpaque(false);
        runSlot.add(run);
        filters.add(runSlot);
        FormValidation dateValidation = FormValidation.attach(filters);

        JPanel metrics = new JPanel(new GridLayout(0, 3, 12, 12));
        metrics.setOpaque(false);
        JLabel income = new JLabel("—"), reservations = new JLabel("—"), rooms = new JLabel("—"),
                services = new JLabel("—"), occupancy = new JLabel("—"), available = new JLabel("—"),
                reserved = new JLabel("—"), occupied = new JLabel("—"), maintenance = new JLabel("—");
        metrics.add(metric("Ingresos cobrados", income, HotelTheme.SUCCESS));
        metrics.add(metric("Reservas del periodo", reservations, HotelTheme.PRIMARY));
        metrics.add(metric("Ocupación promedio", occupancy, HotelTheme.PRIMARY));
        metrics.add(metric("Hospedaje facturado", rooms, HotelTheme.MUTED));
        metrics.add(metric("Servicios y recargos", services, HotelTheme.MUTED));
        metrics.add(metric("Habitaciones disponibles", available, HotelTheme.SUCCESS));
        metrics.add(metric("Habitaciones reservadas", reserved, HotelTheme.WARNING));
        metrics.add(metric("Habitaciones ocupadas", occupied, HotelTheme.PRIMARY));
        metrics.add(metric("Limpieza / mantenimiento", maintenance, HotelTheme.DANGER));

        JTextField clientFilter = new JTextField(12), roomFilter = new JTextField(8);
        InputFilters.install(clientFilter, "(?s).*", 80);
        InputFilters.install(roomFilter, "[A-Za-z0-9-]*", 20);
        HotelTheme.styleField(clientFilter);
        HotelTheme.styleField(roomFilter);
        clientFilter.setPreferredSize(new Dimension(200, HotelTheme.FIELD_HEIGHT));
        roomFilter.setPreferredSize(new Dimension(110, HotelTheme.FIELD_HEIGHT));
        JComboBox<String> stateFilter = new JComboBox<>(new String[]{
                "Todos los estados", "Pendiente", "Confirmada", "Cancelada", "En curso", "Finalizada"
        });
        JButton apply = HotelTheme.createSecondaryButton("Filtrar");
        JButton history = HotelTheme.createSecondaryButton("Historial del cliente");
        JPanel reservationFilters = actions(HotelTheme.createLabel("Cliente"), clientFilter,
                HotelTheme.createLabel("Estado"), stateFilter,
                HotelTheme.createLabel("Habitación"), roomFilter, apply, history);

        DefaultTableModel m = model("ID", "Cliente", "Habitación", "Entrada", "Salida", "Total", "Estado");
        JTable t = table(m);
        JScrollPane tableScroll = scroll(t);

        JPanel summary = new JPanel(new BorderLayout(12, 12));
        summary.setOpaque(false);
        summary.add(filters, BorderLayout.NORTH);
        summary.add(metrics, BorderLayout.CENTER);
        summary.add(reservationFilters, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(12, 14));
        center.setOpaque(false);
        center.add(summary, BorderLayout.NORTH);
        center.add(card("Detalle de reservas", "Reservas comprendidas en el periodo seleccionado", null, tableScroll), BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);

        Runnable report = () -> {
            try {
                LocalDate a = day(from), b = day(to);
                if (b.isBefore(a)) throw new IllegalArgumentException("La fecha Hasta debe ser igual o posterior a Desde.");
                var x = DAO.reporte(a, b);
                income.setText(MONEY.format(x.ingresos()));
                reservations.setText(String.valueOf(x.reservas()));
                rooms.setText(MONEY.format(x.hospedaje()));
                services.setText(MONEY.format(x.servicios()));
                occupancy.setText(x.ocupacion().toPlainString() + "%");
                available.setText(String.valueOf(x.disponibles()));
                reserved.setText(String.valueOf(x.reservadas()));
                occupied.setText(String.valueOf(x.ocupadas()));
                maintenance.setText(String.valueOf(x.mantenimiento()));
                applyReportFilters(m, DAO.reservas(), a, b, clientFilter.getText(),
                        (String) stateFilter.getSelectedItem(), roomFilter.getText());
                emptyState(t, tableScroll, "No hay reservas para los filtros consultados.");
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        };
        run.addActionListener(e -> { if (dateValidation.validateVisible()) report.run(); });
        apply.addActionListener(e -> { if (dateValidation.validateVisible()) report.run(); });
        history.addActionListener(e -> {
            try {
                int id = selectedId(t);
                int customerId = DAO.reservas().stream().filter(r -> r.id() == id).findFirst().orElseThrow().clienteId();
                showHistory(page, DAO.reservas().stream().filter(r -> r.clienteId() == customerId).toList());
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        report.run();
        return page;
    }

    private static void applyReportFilters(DefaultTableModel model, List<HotelOperationsDao.ReservaFila> rows,
                                           LocalDate from, LocalDate to, String client, String state, String room) {
        model.setRowCount(0);
        String q = client == null ? "" : client.trim().toLowerCase(Locale.ROOT);
        String h = room == null ? "" : room.trim().toLowerCase(Locale.ROOT);
        for (var r : rows) {
            // Reservations occupy nights in [entry, exit); include any stay overlapping the inclusive report range.
            if (r.entrada().isAfter(to) || !r.salida().isAfter(from)) continue;
            if (!q.isBlank() && !r.cliente().toLowerCase(Locale.ROOT).contains(q)) continue;
            if (!h.isBlank() && !r.habitacion().toLowerCase(Locale.ROOT).contains(h)) continue;
            if (state != null && !state.equals("Todos los estados") && !r.estado().equalsIgnoreCase(state)) continue;
            model.addRow(new Object[]{r.id(), r.cliente(), r.habitacion(), r.entrada(), r.salida(), MONEY.format(r.total()), r.estado()});
        }
    }

    private static void showHistory(Component parent, List<HotelOperationsDao.ReservaFila> rows) {
        DefaultTableModel m = model("Reserva", "Entrada", "Salida", "Habitación", "Total", "Estado");
        for (var r : rows) m.addRow(new Object[]{r.id(), r.entrada(), r.salida(), r.habitacion(), MONEY.format(r.total()), r.estado()});
        JTable t = table(m);
        JOptionPane.showMessageDialog(parent, scroll(t), "Historial del cliente", JOptionPane.PLAIN_MESSAGE);
    }

    private static JPanel metric(String title, JLabel value, Color accent) {
        HotelTheme.RoundedPanel p = new HotelTheme.RoundedPanel(HotelTheme.SURFACE, HotelTheme.BORDER, HotelTheme.RADIUS_MD);
        p.setLayout(new BorderLayout(4, 6));
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel label = new JLabel(title);
        label.setFont(HotelTheme.LABEL);
        label.setForeground(HotelTheme.MUTED);
        value.setForeground(accent == HotelTheme.MUTED ? HotelTheme.TEXT : HotelTheme.TEXT);
        value.setFont(HotelTheme.HEADLINE);
        p.add(label, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private static JPanel usuarios(Usuario current) throws SQLException {
        JButton add = HotelTheme.createPrimaryButton("+ Nuevo usuario");
        JPanel page = page("Administra accesos, perfiles y roles del sistema.", add);

        DefaultTableModel m = model("ID", "Usuario", "Nombre completo", "Correo", "Rol", "Estado");
        JTable t = table(m);
        JScrollPane tableScroll = scroll(t);
        JButton edit = HotelTheme.createSecondaryButton("Editar");
        JButton toggle = HotelTheme.createSecondaryButton("Activar / desactivar");
        edit.setEnabled(false);
        toggle.setEnabled(false);

        JPanel body = new JPanel(new BorderLayout(10, 12));
        body.setOpaque(false);
        body.add(tableScroll, BorderLayout.CENTER);
        page.add(card("Cuentas de usuario", "Seleccione una cuenta para editar su rol o estado",
                actions(edit, toggle), body), BorderLayout.CENTER);

        Runnable load = () -> {
            try {
                m.setRowCount(0);
                for (var u : DAO.usuarios()) {
                    m.addRow(new Object[]{u.id(), u.username(), u.nombre(), u.correo(), u.rol(), u.activo() ? "Activo" : "Inactivo"});
                }
                emptyState(t, tableScroll, "No hay usuarios registrados.");
            } catch (Exception ex) { message(page, UiMessages.forProblem(ex), true); }
        };
        t.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean hasRow = t.getSelectedRow() >= 0;
                edit.setEnabled(hasRow);
                toggle.setEnabled(hasRow);
            }
        });
        add.addActionListener(e -> formUsuario(page, null, load, current));
        edit.addActionListener(e -> {
            try {
                int id = selectedId(t);
                var u = DAO.usuarios().stream().filter(x -> x.id() == id).findFirst().orElseThrow();
                formUsuario(page, u, load, current);
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        toggle.addActionListener(e -> {
            try {
                int id = selectedId(t);
                if (id == current.id()) throw new IllegalArgumentException("No puedes desactivar la cuenta que estás usando.");
                var users = DAO.usuarios();
                var u = users.stream().filter(x -> x.id() == id).findFirst().orElseThrow();
                if (u.activo() && u.rol().equalsIgnoreCase("Administrador")
                        && users.stream().filter(x -> x.activo() && x.rol().equalsIgnoreCase("Administrador")).count() <= 1) {
                    throw new IllegalArgumentException("Debe quedar al menos una cuenta administradora activa.");
                }
                if (JOptionPane.showConfirmDialog(page,
                        (u.activo() ? "¿Desactivar" : "¿Activar") + " la cuenta " + u.username() + "?",
                        "Confirmar cambio de acceso", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                DAO.cambiarEstadoUsuario(id, !u.activo());
                load.run();
            } catch (Exception ex) {
                message(page, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
            }
        });
        load.run();
        return page;
    }

    private static void formUsuario(Component parent, HotelOperationsDao.UsuarioFila old, Runnable load, Usuario current) {
        try {
            JTextField username = new JTextField(old == null ? "" : old.username());
            JTextField name = new JTextField(old == null ? "" : old.nombre());
            JTextField email = new JTextField(old == null ? "" : old.correo());
            username.setEditable(old == null);
            JPasswordField password = new JPasswordField();
            JComboBox<HotelOperationsDao.Opcion> role = new JComboBox<>(DAO.roles().toArray(HotelOperationsDao.Opcion[]::new));
            if (old != null) {
                for (int i = 0; i < role.getItemCount(); i++) {
                    if (role.getItemAt(i).id() == old.rolId()) role.setSelectedIndex(i);
                }
            }
            if (old != null && old.id() == current.id()) role.setEnabled(false);
            username.putClientProperty("hotelsys.currentUsername", old == null ? "" : old.username());

            JPanel f = fields(new Object[][]{
                    {"Nombre de usuario", username}, {"Nombre completo", name}, {"Correo", email},
                    {"Rol", role}, {old == null ? "Contraseña (mínimo 12)" : "Nueva contraseña (opcional)", password}
            });
            JPanel userForm = new JPanel(new BorderLayout(0, 8));
            userForm.setBackground(HotelTheme.SURFACE);
            userForm.add(f, BorderLayout.CENTER);
            if (old == null) {
                JLabel guidance = new JLabel("<html>Usa al menos 12 caracteres, con letras y números. El máximo seguro es 72 bytes.</html>");
                guidance.setForeground(HotelTheme.MUTED);
                guidance.setFont(HotelTheme.BODY_SM);
                guidance.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, HotelTheme.BORDER),
                        BorderFactory.createEmptyBorder(10, 20, 8, 20)));
                userForm.add(guidance, BorderLayout.SOUTH);
            }
            showForm(parent, old == null ? "Nuevo usuario" : "Editar usuario", userForm, () -> {
                var r = (HotelOperationsDao.Opcion) role.getSelectedItem();
                if (r == null) throw new IllegalArgumentException("Selecciona un rol.");
                if (old != null && !old.rol().equalsIgnoreCase(r.nombre())) {
                    boolean grantingAdmin = r.nombre().equalsIgnoreCase("Administrador");
                    if (JOptionPane.showConfirmDialog(parent,
                            grantingAdmin ? "¿Asignar permisos de administrador a esta cuenta?" : "¿Cambiar el rol de esta cuenta?",
                            "Confirmar cambio de rol", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                        throw new CancelledFormAction();
                    }
                }
                char[] pw = password.getPassword();
                try {
                    executeSql(() -> {
                        if (old != null && old.activo() && old.rol().equalsIgnoreCase("Administrador")
                                && !r.nombre().equalsIgnoreCase("Administrador")
                                && DAO.usuarios().stream().filter(x -> x.activo() && x.rol().equalsIgnoreCase("Administrador")).count() <= 1) {
                            throw new IllegalArgumentException("Debe quedar al menos una cuenta administradora activa.");
                        }
                        DAO.guardarUsuario(new HotelOperationsDao.UsuarioFila(
                                old == null ? 0 : old.id(), username.getText().trim(), name.getText().trim(),
                                email.getText().trim(), r.id(), r.nombre(), old == null || old.activo()), pw);
                    });
                    load.run();
                    message(parent, "Usuario guardado correctamente.", false);
                } finally {
                    java.util.Arrays.fill(pw, '\0');
                    password.setText("");
                }
            });
        } catch (Exception ex) {
            message(parent, ex instanceof SQLException ? UiMessages.forProblem(ex) : ex.getMessage(), true);
        }
    }
}
