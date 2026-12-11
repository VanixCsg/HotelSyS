package com.sistemahotelero.ui;

import com.sistemahotelero.config.Database;
import com.sistemahotelero.model.Usuario;
import com.sistemahotelero.security.RolePermissions;
import org.mindrot.jbcrypt.BCrypt;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * MÃ³dulos adicionales alineados al diseÃ±o Stitch de HotelSys:
 * - Reglas del hotel (editable)
 * - Tipos de habitaciÃ³n (CRUD)
 * - Cuentas bancarias y MÃ©todos de pago (CRUD)
 * - AuditorÃ­a del sistema (consulta, filtro y exportaciÃ³n CSV)
 * - Estados del sistema (consulta de estados de habitaciÃ³n y reserva)
 */
public final class ExtraModulesPanel {

    private static final String REGLAS_FILE = "reglas_hotel.properties";

    private ExtraModulesPanel() {}

    private static void require(Usuario usuario, RolePermissions.Module module, RolePermissions.Action action) {
        RolePermissions.requirePermission(usuario,module,action);
    }

    // =========================================================================
    // 1. REGLAS DEL HOTEL (EDITABLE)
    // =========================================================================
    public static JPanel crearPanelReglas() {
        return crearPanelReglas(null);
    }

    public static JPanel crearPanelReglas(Usuario usuario) {
        require(usuario,RolePermissions.Module.REGLAS_HOTEL,RolePermissions.Action.VIEW);
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(HotelTheme.BACKGROUND);

        JPanel card = card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        Properties props = cargarReglas();

        JTextField txtCheckIn = styledField(props.getProperty("checkin.hora", "15:00"));
        JTextField txtCheckOut = styledField(props.getProperty("checkout.hora", "12:00"));
        JTextField txtRecargoIn = styledField(props.getProperty("recargo.checkin_anticipado", "25"));
        JTextField txtRecargoOut = styledField(props.getProperty("recargo.checkout_tardio", "30"));
        JTextField txtImpuesto = styledField(props.getProperty("impuesto.itbms", "7"));
        JTextField txtCancelacion = styledField(props.getProperty("politica.cancelacion_horas", "24"));

        int row = 0;
        addFormRow(card, gbc, row++, "Hora estÃ¡ndar de Check-in (HH:mm):", txtCheckIn);
        addFormRow(card, gbc, row++, "Hora estÃ¡ndar de Check-out (HH:mm):", txtCheckOut);
        addFormRow(card, gbc, row++, "Recargo Check-in anticipado (%):", txtRecargoIn);
        addFormRow(card, gbc, row++, "Recargo Check-out tardÃ­o (%):", txtRecargoOut);
        addFormRow(card, gbc, row++, "Impuesto aplicable / ITBMS (%):", txtImpuesto);
        addFormRow(card, gbc, row++, "Horas mÃ­nimas para cancelaciÃ³n sin cargo:", txtCancelacion);

        boolean puedeEditar = usuario != null && RolePermissions.canPerform(usuario, RolePermissions.Module.REGLAS_HOTEL, RolePermissions.Action.EDIT);
        txtCheckIn.setEditable(puedeEditar);
        txtCheckOut.setEditable(puedeEditar);
        txtRecargoIn.setEditable(puedeEditar);
        txtRecargoOut.setEditable(puedeEditar);
        txtImpuesto.setEditable(puedeEditar);
        txtCancelacion.setEditable(puedeEditar);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnRestaurar = secondaryButton("Restaurar valores");
        JButton btnGuardar = primaryButton("Guardar reglas");
        btnRestaurar.setVisible(puedeEditar);
        btnGuardar.setVisible(puedeEditar);
        actions.add(btnRestaurar);
        actions.add(btnGuardar);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(16, 8, 4, 8);
        card.add(actions, gbc);

        btnRestaurar.addActionListener(e -> {
            txtCheckIn.setText("15:00");
            txtCheckOut.setText("12:00");
            txtRecargoIn.setText("25");
            txtRecargoOut.setText("30");
            txtImpuesto.setText("7");
            txtCancelacion.setText("24");
        });

        btnGuardar.addActionListener(e -> {
            RolePermissions.requirePermission(usuario, RolePermissions.Module.REGLAS_HOTEL, RolePermissions.Action.EDIT);
            if (txtCheckIn.getText().trim().isEmpty() || txtCheckOut.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(root, "Las horas de check-in y check-out son obligatorias.", "ValidaciÃ³n", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                Double.parseDouble(txtRecargoIn.getText().trim());
                Double.parseDouble(txtRecargoOut.getText().trim());
                Double.parseDouble(txtImpuesto.getText().trim());
                Integer.parseInt(txtCancelacion.getText().trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(root, "Los porcentajes y horas deben ser valores numÃ©ricos vÃ¡lidos.", "ValidaciÃ³n", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Properties p = new Properties();
            p.setProperty("checkin.hora", txtCheckIn.getText().trim());
            p.setProperty("checkout.hora", txtCheckOut.getText().trim());
            p.setProperty("recargo.checkin_anticipado", txtRecargoIn.getText().trim());
            p.setProperty("recargo.checkout_tardio", txtRecargoOut.getText().trim());
            p.setProperty("impuesto.itbms", txtImpuesto.getText().trim());
            p.setProperty("politica.cancelacion_horas", txtCancelacion.getText().trim());
            try (FileOutputStream fos = new FileOutputStream(REGLAS_FILE)) {
                p.store(fos, "Reglas operativas de HotelSys");
                JOptionPane.showMessageDialog(root, "Reglas del hotel guardadas correctamente.", "Ã‰xito", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(root, "No se pudieron guardar las reglas: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        root.add(card, BorderLayout.NORTH);
        return root;
    }

    private static Properties cargarReglas() {
        Properties p = new Properties();
        File f = new File(REGLAS_FILE);
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                p.load(fis);
            } catch (Exception ignored) {}
        }
        return p;
    }

    // =========================================================================
    // 2. TIPOS DE HABITACIÃ“N (CRUD)
    // =========================================================================
    public static JPanel crearPanelTiposHabitacion() { return crearPanelTiposHabitacion(null); }

    public static JPanel crearPanelTiposHabitacion(Usuario usuario) {
        require(usuario,RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.VIEW);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(HotelTheme.BACKGROUND);

        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Nombre del tipo", "Capacidad mÃ¡x.", "Precio base", "DescripciÃ³n"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);

        JButton btnNuevo = primaryButton("+ Nuevo tipo");
        JButton btnEditar = secondaryButton("Editar");
        JButton btnEliminar = dangerButton("Eliminar");
        JButton btnActualizar = secondaryButton("Actualizar");
        boolean canCreate=RolePermissions.canPerform(usuario,RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.CREATE);
        boolean canEdit=RolePermissions.canPerform(usuario,RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.EDIT);
        boolean canDelete=RolePermissions.canPerform(usuario,RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.DELETE);
        btnNuevo.setVisible(canCreate);btnEditar.setVisible(canEdit);btnEliminar.setVisible(canDelete);
        btnEditar.setEnabled(false);
        btnEliminar.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(e -> {
            boolean sel = table.getSelectedRow() >= 0;
            btnEditar.setEnabled(sel);
            btnEliminar.setEnabled(sel);
        });

        Runnable cargar = () -> {
            model.setRowCount(0);
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement("SELECT id_tipo_habitacion, nombre_tipo, capacidad_maxima, precio_base, descripcion FROM tipos_habitacion ORDER BY id_tipo_habitacion");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id_tipo_habitacion"),
                        rs.getString("nombre_tipo"),
                        rs.getInt("capacidad_maxima"),
                        rs.getBigDecimal("precio_base"),
                        rs.getString("descripcion")
                    });
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(root, "Error al cargar tipos de habitaciÃ³n: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };

        btnActualizar.addActionListener(e -> cargar.run());
        btnNuevo.addActionListener(e -> {
            require(usuario,RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.CREATE);
            if (mostrarDialogoTipo(root, null, "", 2, "0.00", "")) cargar.run();
        });
        btnEditar.addActionListener(e -> {
            require(usuario,RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.EDIT);
            int r = table.getSelectedRow();
            if (r < 0) return;
            Integer id = (Integer) model.getValueAt(r, 0);
            String nom = String.valueOf(model.getValueAt(r, 1));
            int cap = Integer.parseInt(String.valueOf(model.getValueAt(r, 2)));
            String precio = String.valueOf(model.getValueAt(r, 3));
            String desc = model.getValueAt(r, 4) == null ? "" : String.valueOf(model.getValueAt(r, 4));
            if (mostrarDialogoTipo(root, id, nom, cap, precio, desc)) cargar.run();
        });
        btnEliminar.addActionListener(e -> {
            require(usuario,RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.DELETE);
            int r = table.getSelectedRow();
            if (r < 0) return;
            int id = (Integer) model.getValueAt(r, 0);
            if (JOptionPane.showConfirmDialog(root, "Â¿Eliminar el tipo de habitaciÃ³n seleccionado?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement("DELETE FROM tipos_habitacion WHERE id_tipo_habitacion = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                cargar.run();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(root, "No se puede eliminar (puede estar en uso por habitaciones): " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(btnNuevo);
        toolbar.add(btnEditar);
        toolbar.add(btnEliminar);
        toolbar.add(btnActualizar);

        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);

        cargar.run();
        return root;
    }

    private static boolean mostrarDialogoTipo(Component parent, Integer id, String nomInit, int capInit, String precioInit, String descInit) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent), id == null ? "Nuevo tipo de habitaciÃ³n" : "Editar tipo de habitaciÃ³n", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new BorderLayout(12, 12));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField txtNombre = styledField(nomInit);
        JSpinner spCap = new JSpinner(new SpinnerNumberModel(capInit, 1, 20, 1));
        JTextField txtPrecio = styledField(precioInit);
        JTextField txtDesc = styledField(descInit);

        addFormRow(form, gbc, 0, "Nombre del tipo *:", txtNombre);
        addFormRow(form, gbc, 1, "Capacidad mÃ¡xima *:", spCap);
        addFormRow(form, gbc, 2, "Precio base *:", txtPrecio);
        addFormRow(form, gbc, 3, "DescripciÃ³n:", txtDesc);

        final boolean[] saved = {false};
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnCancelar = secondaryButton("Cancelar");
        JButton btnGuardar = primaryButton("Guardar");
        btnCancelar.addActionListener(e -> dlg.dispose());
        btnGuardar.addActionListener(e -> {
            if (txtNombre.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "El nombre es obligatorio.", "ValidaciÃ³n", JOptionPane.WARNING_MESSAGE);
                return;
            }
            BigDecimal precio;
            try {
                precio = new BigDecimal(txtPrecio.getText().trim());
                if (precio.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dlg, "Ingresa un precio base vÃ¡lido.", "ValidaciÃ³n", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try (Connection cn = Database.getConnection()) {
                if (id == null) {
                    try (PreparedStatement ps = cn.prepareStatement("INSERT INTO tipos_habitacion (nombre_tipo, capacidad_maxima, precio_base, descripcion) VALUES (?, ?, ?, ?)")) {
                        ps.setString(1, txtNombre.getText().trim());
                        ps.setInt(2, (Integer) spCap.getValue());
                        ps.setBigDecimal(3, precio);
                        ps.setString(4, txtDesc.getText().trim());
                        ps.executeUpdate();
                    }
                } else {
                    try (PreparedStatement ps = cn.prepareStatement("UPDATE tipos_habitacion SET nombre_tipo=?, capacidad_maxima=?, precio_base=?, descripcion=? WHERE id_tipo_habitacion=?")) {
                        ps.setString(1, txtNombre.getText().trim());
                        ps.setInt(2, (Integer) spCap.getValue());
                        ps.setBigDecimal(3, precio);
                        ps.setString(4, txtDesc.getText().trim());
                        ps.setInt(5, id);
                        ps.executeUpdate();
                    }
                }
                saved[0] = true;
                dlg.dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(dlg, "Error al guardar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        btns.add(btnCancelar);
        btns.add(btnGuardar);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(btns, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setLocationRelativeTo(parent);
        dlg.setVisible(true);
        return saved[0];
    }

    // =========================================================================
    // 3. CUENTAS BANCARIAS Y MÃ‰TODOS DE PAGO
    // =========================================================================
    public static JPanel crearPanelCuentasMetodos() { return crearPanelCuentasMetodos(null); }

    public static JPanel crearPanelCuentasMetodos(Usuario usuario) {
        require(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.VIEW);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(HotelTheme.BACKGROUND);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(HotelTheme.BODY);
        tabs.addTab("Cuentas bancarias", crearTabCuentas(usuario));
        tabs.addTab("MÃ©todos de pago", crearTabMetodos(usuario));

        root.add(tabs, BorderLayout.CENTER);
        return root;
    }

    private static JPanel crearTabCuentas(Usuario usuario) {
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));

        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Banco", "Tipo de cuenta", "NÃºmero de cuenta", "Estado"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);

        JButton btnNueva = primaryButton("+ Nueva cuenta");
        JButton btnToggle = secondaryButton("Activar / desactivar");
        JButton btnActualizar = secondaryButton("Actualizar");
        btnNueva.setVisible(RolePermissions.canPerform(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.CREATE));
        btnToggle.setVisible(RolePermissions.canPerform(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.EDIT));
        btnToggle.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(e -> btnToggle.setEnabled(table.getSelectedRow() >= 0));

        Runnable cargar = () -> {
            model.setRowCount(0);
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement("SELECT id_cuenta, banco, tipo_cuenta, numero_cuenta, activa FROM cuentas_banco ORDER BY id_cuenta");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id_cuenta"),
                        rs.getString("banco"),
                        rs.getString("tipo_cuenta"),
                        rs.getString("numero_cuenta"),
                        rs.getBoolean("activa") ? "Activa" : "Inactiva"
                    });
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(card, "Error al cargar cuentas: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };

        btnActualizar.addActionListener(e -> cargar.run());
        btnToggle.addActionListener(e -> {
            require(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.EDIT);
            int r = table.getSelectedRow();
            if (r < 0) return;
            int id = (Integer) model.getValueAt(r, 0);
            boolean activa = "Activa".equals(model.getValueAt(r, 4));
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement("UPDATE cuentas_banco SET activa = ? WHERE id_cuenta = ?")) {
                ps.setBoolean(1, !activa);
                ps.setInt(2, id);
                ps.executeUpdate();
                cargar.run();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(card, "Error al actualizar estado: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnNueva.addActionListener(e -> {
            require(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.CREATE);
            JTextField txtBanco = styledField("");
            JComboBox<String> cbTipo = new JComboBox<>(new String[]{"Corriente", "Ahorros"});
            JTextField txtNum = styledField("");
            JPanel p = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(4, 4, 4, 4);
            gbc.fill = GridBagConstraints.HORIZONTAL;
            addFormRow(p, gbc, 0, "Banco *:", txtBanco);
            addFormRow(p, gbc, 1, "Tipo de cuenta *:", cbTipo);
            addFormRow(p, gbc, 2, "NÃºmero de cuenta *:", txtNum);

            if (JOptionPane.showConfirmDialog(card, p, "Nueva cuenta bancaria", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                if (txtBanco.getText().trim().isEmpty() || txtNum.getText().trim().isEmpty()) {
                    JOptionPane.showMessageDialog(card, "Banco y nÃºmero de cuenta son obligatorios.", "ValidaciÃ³n", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                try (Connection cn = Database.getConnection();
                     PreparedStatement ps = cn.prepareStatement("INSERT INTO cuentas_banco (banco, tipo_cuenta, numero_cuenta, activa) VALUES (?, ?, ?, 1)")) {
                    ps.setString(1, txtBanco.getText().trim());
                    ps.setString(2, String.valueOf(cbTipo.getSelectedItem()));
                    ps.setString(3, txtNum.getText().trim());
                    ps.executeUpdate();
                    cargar.run();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(card, "Error al guardar cuenta: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(btnNueva);
        toolbar.add(btnToggle);
        toolbar.add(btnActualizar);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        cargar.run();
        return card;
    }

    private static JPanel crearTabMetodos(Usuario usuario) {
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));

        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "MÃ©todo de pago"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);

        JButton btnNuevo = primaryButton("+ Nuevo mÃ©todo");
        JButton btnEliminar = dangerButton("Eliminar");
        JButton btnActualizar = secondaryButton("Actualizar");
        btnNuevo.setVisible(RolePermissions.canPerform(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.CREATE));
        btnEliminar.setVisible(RolePermissions.canPerform(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.DELETE));
        btnEliminar.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(e -> btnEliminar.setEnabled(table.getSelectedRow() >= 0));

        Runnable cargar = () -> {
            model.setRowCount(0);
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement("SELECT id_metodo_pago, nombre_metodo FROM metodos_pago ORDER BY id_metodo_pago");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getInt("id_metodo_pago"), rs.getString("nombre_metodo")});
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(card, "Error al cargar mÃ©todos: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };

        btnActualizar.addActionListener(e -> cargar.run());
        btnNuevo.addActionListener(e -> {
            require(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.CREATE);
            String nombre = JOptionPane.showInputDialog(card, "Nombre del nuevo mÃ©todo de pago:", "Nuevo mÃ©todo", JOptionPane.PLAIN_MESSAGE);
            if (nombre == null || nombre.trim().isEmpty()) return;
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement("INSERT INTO metodos_pago (nombre_metodo) VALUES (?)")) {
                ps.setString(1, nombre.trim());
                ps.executeUpdate();
                cargar.run();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(card, "Error al guardar mÃ©todo: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnEliminar.addActionListener(e -> {
            require(usuario,RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.DELETE);
            int r = table.getSelectedRow();
            if (r < 0) return;
            int id = (Integer) model.getValueAt(r, 0);
            if (JOptionPane.showConfirmDialog(card, "Â¿Eliminar el mÃ©todo de pago seleccionado?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement("DELETE FROM metodos_pago WHERE id_metodo_pago = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                cargar.run();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(card, "No se puede eliminar (puede estar en uso): " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(btnNuevo);
        toolbar.add(btnEliminar);
        toolbar.add(btnActualizar);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        cargar.run();
        return card;
    }

    // =========================================================================
    // 4. AUDITORÃA DEL SISTEMA
    // =========================================================================
    public static JPanel crearPanelAuditoria() { return crearPanelAuditoria(null); }

    public static JPanel crearPanelAuditoria(Usuario usuario) {
        require(usuario,RolePermissions.Module.AUDITORIA,RolePermissions.Action.VIEW);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(HotelTheme.BACKGROUND);

        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));

        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Fecha/Hora", "Usuario", "AcciÃ³n", "Tabla", "Registro", "Detalle"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);

        JTextField txtFiltro = styledField("");
        txtFiltro.setPreferredSize(new Dimension(220, HotelTheme.FIELD_HEIGHT));
        JButton btnFiltrar = primaryButton("Filtrar");
        JButton btnActualizar = secondaryButton("Actualizar");
        JButton btnExportar = secondaryButton("Exportar CSV");

        Runnable cargar = () -> {
            model.setRowCount(0);
            String f = txtFiltro.getText().trim();
            String sql = "SELECT a.id_auditoria, a.fecha_hora, COALESCE(u.nombre_usuario, 'Sistema') AS usuario, " +
                         "a.accion, a.tabla_afectada, a.id_registro_afectado, a.detalle " +
                         "FROM auditoria a LEFT JOIN usuarios u ON a.id_usuario = u.id_usuario " +
                         (f.isEmpty() ? "" : "WHERE a.accion LIKE ? OR a.tabla_afectada LIKE ? OR u.nombre_usuario LIKE ? OR a.detalle LIKE ? ") +
                         "ORDER BY a.id_auditoria DESC LIMIT 200";
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement(sql)) {
                if (!f.isEmpty()) {
                    String like = "%" + f + "%";
                    ps.setString(1, like);
                    ps.setString(2, like);
                    ps.setString(3, like);
                    ps.setString(4, like);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{
                            rs.getLong("id_auditoria"),
                            rs.getTimestamp("fecha_hora"),
                            rs.getString("usuario"),
                            rs.getString("accion"),
                            rs.getString("tabla_afectada"),
                            rs.getObject("id_registro_afectado"),
                            rs.getString("detalle")
                        });
                    }
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(root, "Error al consultar auditorÃ­a: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };

        btnFiltrar.addActionListener(e -> cargar.run());
        btnActualizar.addActionListener(e -> { txtFiltro.setText(""); cargar.run(); });
        btnExportar.setVisible(RolePermissions.canPerform(usuario,RolePermissions.Module.AUDITORIA,RolePermissions.Action.EXPORT));
        btnExportar.addActionListener(e -> {require(usuario,RolePermissions.Module.AUDITORIA,RolePermissions.Action.EXPORT);exportarTablaCsv(root, model, "auditoria_hotelsys.csv");});

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(new JLabel("Buscar:"));
        toolbar.add(txtFiltro);
        toolbar.add(btnFiltrar);
        toolbar.add(btnActualizar);
        toolbar.add(btnExportar);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        cargar.run();
        return root;
    }

    // =========================================================================
    // 5. EXTRA: ESTADOS DEL SISTEMA (CATÃLOGOS DE ESTADOS)
    // =========================================================================
    public static JPanel crearPanelEstados() { return crearPanelEstados(null); }

    public static JPanel crearPanelEstados(Usuario usuario) {
        require(usuario,RolePermissions.Module.ESTADOS_SISTEMA,RolePermissions.Action.VIEW);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(HotelTheme.BACKGROUND);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(HotelTheme.BODY);
        tabs.addTab("Situación actual de habitaciones", crearTabSituacionHabitaciones());
        tabs.addTab("Catálogo: Estados de habitación", crearTablaSimple("SELECT id_estado_habitacion AS ID, nombre_estado AS Estado FROM estados_habitacion ORDER BY id_estado_habitacion", new Object[]{"ID", "Estado"}));
        tabs.addTab("Catálogo: Estados de reserva", crearTablaSimple("SELECT id_estado_reserva AS ID, nombre_estado AS Estado FROM estados_reserva ORDER BY id_estado_reserva", new Object[]{"ID", "Estado"}));

        root.add(tabs, BorderLayout.CENTER);
        return root;
    }

    private static JPanel crearTabSituacionHabitaciones() {
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Habitación", "Tipo", "Capacidad", "Estado", "Reserva", "Huésped", "Entrada", "Salida"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);
        JButton btnActualizar = secondaryButton("Actualizar");
        Runnable cargar = () -> {
            model.setRowCount(0);
            String sql = "SELECT h.numero_habitacion, th.nombre_tipo, CONCAT(th.capacidad_maxima, ' personas') AS cap, " +
                         "eh.nombre_estado, r.id_reserva, CONCAT(c.nombre, ' ', c.apellido) AS huesped, " +
                         "r.fecha_entrada, r.fecha_salida " +
                         "FROM habitaciones h " +
                         "JOIN tipos_habitacion th ON h.id_tipo_habitacion = th.id_tipo_habitacion " +
                         "JOIN estados_habitacion eh ON h.id_estado_habitacion = eh.id_estado_habitacion " +
                         "LEFT JOIN (SELECT dr.id_habitacion, r.id_reserva, r.id_cliente, r.fecha_entrada, r.fecha_salida " +
                         "FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva " +
                         "JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva " +
                         "WHERE er.nombre_estado IN ('Confirmada','En curso','Finalizada')) r ON r.id_reserva = (" +
                         "SELECT MAX(r2.id_reserva) FROM detalle_reserva dr2 JOIN reservas r2 ON r2.id_reserva=dr2.id_reserva " +
                         "JOIN estados_reserva er2 ON er2.id_estado_reserva=r2.id_estado_reserva " +
                         "WHERE dr2.id_habitacion=h.id_habitacion AND (er2.nombre_estado IN ('Confirmada','En curso') " +
                         "OR (eh.nombre_estado='Pendiente de limpieza' AND er2.nombre_estado='Finalizada'))) " +
                         "LEFT JOIN clientes c ON c.id_cliente = r.id_cliente " +
                         "ORDER BY h.numero_habitacion";
            try (Connection cn = Database.getConnection();
                 Statement st = cn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    Object resId = rs.getObject("id_reserva");
                    model.addRow(new Object[]{
                        rs.getString("numero_habitacion"),
                        rs.getString("nombre_tipo"),
                        rs.getString("cap"),
                        rs.getString("nombre_estado"),
                        resId == null ? "-" : "#" + resId,
                        rs.getString("huesped") == null ? "-" : rs.getString("huesped"),
                        rs.getDate("fecha_entrada") == null ? "-" : rs.getDate("fecha_entrada"),
                        rs.getDate("fecha_salida") == null ? "-" : rs.getDate("fecha_salida")
                    });
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(card, "Error al cargar situación de habitaciones: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };
        btnActualizar.addActionListener(e -> cargar.run());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(btnActualizar);
        card.add(top, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        cargar.run();
        return card;
    }

    private static JPanel crearTablaSimple(String sql, Object[] cols) {
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);
        JButton btnActualizar = secondaryButton("Actualizar");
        Runnable cargar = () -> {
            model.setRowCount(0);
            try (Connection cn = Database.getConnection();
                 Statement st = cn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getInt(1), rs.getString(2)});
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(card, "Error al cargar catÃ¡logo: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };
        btnActualizar.addActionListener(e -> cargar.run());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(btnActualizar);
        card.add(top, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        cargar.run();
        return card;
    }

    private static void exportarTablaCsv(Component parent, DefaultTableModel model, String defaultName) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(defaultName));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter pw = new PrintWriter(new FileWriter(fc.getSelectedFile(), StandardCharsets.UTF_8))) {
            for (int c = 0; c < model.getColumnCount(); c++) {
                if (c > 0) pw.print(",");
                pw.print("\"" + model.getColumnName(c).replace("\"", "\"\"") + "\"");
            }
            pw.println();
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    if (c > 0) pw.print(",");
                    Object val = model.getValueAt(r, c);
                    String s = val == null ? "" : String.valueOf(val).replace("\"", "\"\"");
                    pw.print("\"" + s + "\"");
                }
                pw.println();
            }
            JOptionPane.showMessageDialog(parent, "Archivo CSV exportado correctamente.", "Ã‰xito", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Error al exportar CSV: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================================
    // 6. PORTAL CLIENTE: MIS RESERVAS Y MIS PAGOS
    // =========================================================================
    public static JPanel crearPanelClienteReservas(Usuario usuario) {
        require(usuario,RolePermissions.Module.MIS_RESERVAS,RolePermissions.Action.VIEW);
        int idUsuario=usuario.id();
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(HotelTheme.BACKGROUND);
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));

        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Habitación", "Entrada", "Salida", "Total de la cuenta", "Estado"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);

        JLabel lblEstado = new JLabel(" ", javax.swing.SwingConstants.CENTER);
        lblEstado.setFont(HotelTheme.BODY_SM);
        lblEstado.setForeground(HotelTheme.MUTED);
        lblEstado.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));

        JButton btnActualizar = secondaryButton("Actualizar");
        Runnable cargar = () -> {
            model.setRowCount(0);
            lblEstado.setText(" ");
            String sql = "SELECT r.id_reserva, COALESCE(GROUP_CONCAT(DISTINCT h.numero_habitacion ORDER BY h.numero_habitacion SEPARATOR ', '), '-') AS habs, " +
                         "r.fecha_entrada, r.fecha_salida, COALESCE(v.total, r.total, 0) AS total_cuenta, er.nombre_estado " +
                         "FROM reservas r " +
                         "JOIN clientes c ON r.id_cliente = c.id_cliente " +
                         "JOIN usuarios u ON c.correo_electronico = u.correo_electronico " +
                         "JOIN estados_reserva er ON r.id_estado_reserva = er.id_estado_reserva " +
                         "LEFT JOIN vista_saldo_reservas v ON v.id_reserva = r.id_reserva " +
                         "LEFT JOIN detalle_reserva dr ON r.id_reserva = dr.id_reserva " +
                         "LEFT JOIN habitaciones h ON dr.id_habitacion = h.id_habitacion " +
                         "WHERE u.id_usuario = ? " +
                         "GROUP BY r.id_reserva ORDER BY r.id_reserva DESC";
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setInt(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{
                            rs.getInt("id_reserva"), rs.getString("habs"),
                            rs.getDate("fecha_entrada"), rs.getDate("fecha_salida"),
                            rs.getBigDecimal("total_cuenta"), rs.getString("nombre_estado")
                        });
                    }
                }
                if (model.getRowCount() == 0) {
                    lblEstado.setForeground(HotelTheme.MUTED);
                    lblEstado.setText("No tienes reservas todavía. Cuando hagas una reserva, aparecerá aquí. Puedes consultar la disponibilidad desde el menú.");
                }
            } catch (SQLException ex) {
                lblEstado.setForeground(HotelTheme.DANGER_TEXT);
                lblEstado.setText("No se pudieron cargar tus reservas en este momento.");
            }
        };
        btnActualizar.addActionListener(e -> cargar.run());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(btnActualizar);
        card.add(top, BorderLayout.NORTH);
        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setOpaque(false);
        contenido.add(new JScrollPane(table), BorderLayout.CENTER);
        contenido.add(lblEstado, BorderLayout.SOUTH);
        card.add(contenido, BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        cargar.run();
        return root;
    }

    public static JPanel crearPanelClientePagos(Usuario usuario) {
        require(usuario,RolePermissions.Module.MIS_PAGOS,RolePermissions.Action.VIEW);
        int idUsuario=usuario.id();
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(HotelTheme.BACKGROUND);
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));

        DefaultTableModel model = new DefaultTableModel(new Object[]{"Pago", "Reserva", "Fecha", "Monto", "Método"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);

        JLabel lblEstadoPagos = new JLabel(" ");
        lblEstadoPagos.setFont(HotelTheme.BODY_SM);
        lblEstadoPagos.setForeground(HotelTheme.MUTED);

        JButton btnActualizar = secondaryButton("Actualizar");
        Runnable cargar = () -> {
            model.setRowCount(0);
            lblEstadoPagos.setText(" ");
            String sql = "SELECT p.id_pago, p.id_reserva, p.fecha_pago, p.monto, mp.nombre_metodo " +
                         "FROM pagos p " +
                         "JOIN reservas r ON p.id_reserva = r.id_reserva " +
                         "JOIN clientes c ON r.id_cliente = c.id_cliente " +
                         "JOIN usuarios u ON c.correo_electronico = u.correo_electronico " +
                         "JOIN metodos_pago mp ON p.id_metodo_pago = mp.id_metodo_pago " +
                         "WHERE u.id_usuario = ? ORDER BY p.id_pago DESC";
            try (Connection cn = Database.getConnection();
                 PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setInt(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{
                            rs.getInt("id_pago"), rs.getInt("id_reserva"),
                            rs.getTimestamp("fecha_pago"), rs.getBigDecimal("monto"),
                            rs.getString("nombre_metodo")
                        });
                    }
                }
                if (model.getRowCount() == 0) {
                    lblEstadoPagos.setForeground(HotelTheme.MUTED);
                    lblEstadoPagos.setText("Aún no tienes pagos registrados.");
                }
            } catch (SQLException ex) {
                lblEstadoPagos.setForeground(HotelTheme.DANGER_TEXT);
                lblEstadoPagos.setText("No se pudieron cargar tus pagos en este momento.");
            }
        };
        btnActualizar.addActionListener(e -> cargar.run());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(btnActualizar);
        top.add(lblEstadoPagos);
        card.add(top, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        cargar.run();
        return root;
    }

    // =========================================================================
    // 7. LIMPIEZA / MANTENIMIENTO (HOUSEKEEPING)
    // =========================================================================
    public static JPanel crearPanelLimpieza() {
        return crearPanelLimpieza(null);
    }

    public static JPanel crearPanelLimpieza(Usuario usuario) {
        require(usuario,RolePermissions.Module.CONTROL_LIMPIEZA,RolePermissions.Action.VIEW);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(HotelTheme.BACKGROUND);
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 12));

        DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Habitación", "Tipo", "Estado actual"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styledTable(table);

        JButton btnCambiar = primaryButton("Cambiar estado");
        JButton btnActualizar = secondaryButton("Actualizar");
        btnCambiar.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(e -> btnCambiar.setEnabled(table.getSelectedRow() >= 0));

        Runnable cargar = () -> {
            model.setRowCount(0);
            String sql = "SELECT h.id_habitacion, h.numero_habitacion, th.nombre_tipo, eh.nombre_estado " +
                         "FROM habitaciones h " +
                         "JOIN tipos_habitacion th ON h.id_tipo_habitacion = th.id_tipo_habitacion " +
                         "JOIN estados_habitacion eh ON h.id_estado_habitacion = eh.id_estado_habitacion " +
                         "ORDER BY h.numero_habitacion";
            try (Connection cn = Database.getConnection();
                 Statement st = cn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("id_habitacion"), rs.getString("numero_habitacion"),
                        rs.getString("nombre_tipo"), rs.getString("nombre_estado")
                    });
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(root, "Error al cargar habitaciones: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        };

        btnActualizar.addActionListener(e -> cargar.run());
        btnCambiar.addActionListener(e -> {
            RolePermissions.requirePermission(usuario, RolePermissions.Module.CONTROL_LIMPIEZA, RolePermissions.Action.UPDATE_CLEANING_STATUS);
            int r = table.getSelectedRow();
            if (r < 0) return;
            int idHab = (Integer) model.getValueAt(r, 0);
            String numHab = String.valueOf(model.getValueAt(r, 1));
            String estadoActual = String.valueOf(model.getValueAt(r, 3));
            if (!"Pendiente de limpieza".equalsIgnoreCase(estadoActual)) {
                JOptionPane.showMessageDialog(root, "Desde Control de limpieza solo puedes marcar como disponible una habitación pendiente de limpieza. El estado actual es: " + estadoActual + ".", "Operación no permitida", JOptionPane.WARNING_MESSAGE);
                return;
            }
            JComboBox<String> cb = new JComboBox<>();
            try (Connection cn = Database.getConnection();
                 Statement st = cn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id_estado_habitacion, nombre_estado FROM estados_habitacion WHERE nombre_estado='Disponible' ORDER BY id_estado_habitacion")) {
                while (rs.next()) cb.addItem(rs.getInt(1) + " - " + rs.getString(2));
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(root, "Error al cargar estados: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if(cb.getItemCount()==0){
                JOptionPane.showMessageDialog(root,"El estado Disponible no está configurado en el catálogo.","Configuración requerida",JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (JOptionPane.showConfirmDialog(root, cb, "Nuevo estado operativo (Hab. " + numHab + ")", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                String sel = String.valueOf(cb.getSelectedItem());
                int idEstado = Integer.parseInt(sel.split(" - ")[0]);
                try (Connection cn = Database.getConnection();
                     PreparedStatement ps = cn.prepareStatement("UPDATE habitaciones SET id_estado_habitacion = ? WHERE id_habitacion = ? AND id_estado_habitacion = (SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado='Pendiente de limpieza')")) {
                    ps.setInt(1, idEstado);
                    ps.setInt(2, idHab);
                    if(ps.executeUpdate()!=1)throw new IllegalStateException("El estado de la habitación cambió; actualiza la lista e inténtalo de nuevo.");
                    registrarAuditoria(cn, usuario != null ? usuario.id() : null, "LIMPIEZA_ESTADO", "habitaciones", (long) idHab, "Habitación " + numHab + " -> " + sel);
                    cargar.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(root, "No se pudo actualizar el estado: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(btnCambiar);
        top.add(btnActualizar);
        card.add(top, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);
        cargar.run();
        return root;
    }

    // =========================================================================
    // 8. REGISTRO PÚBLICO DE CLIENTES (CON VINCULACIÓN VERIFICABLE)
    // =========================================================================
    public static void mostrarRegistroClienteDialog(Component parent) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(parent), "HotelSys — Registro de cliente", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.getContentPane().setBackground(HotelTheme.BACKGROUND);
        dlg.setLayout(new BorderLayout());

        JPanel wrapper = new JPanel(new BorderLayout(0, 14));
        wrapper.setBackground(HotelTheme.BACKGROUND);
        wrapper.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Header
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Crear cuenta de huésped");
        title.setFont(HotelTheme.HEADLINE);
        title.setForeground(HotelTheme.TEXT);
        JLabel subtitle = new JLabel("Regístrate para consultar disponibilidad, tus reservas y pagos.");
        subtitle.setFont(HotelTheme.BODY_SM);
        subtitle.setForeground(HotelTheme.MUTED);
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        wrapper.add(header, BorderLayout.NORTH);

        // Card form
        JPanel card = card();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        JTextField txtNombre = styledField("");
        JTextField txtApellido = styledField("");
        JTextField txtCedula = styledField("");
        JTextField txtCorreo = styledField("");
        JTextField txtUsuario = styledField("");
        javax.swing.JPasswordField txtPass = HotelTheme.createPasswordField();
        Dimension fieldDim = new Dimension(340, HotelTheme.FIELD_HEIGHT);
        for (JTextField f : new JTextField[]{txtNombre, txtApellido, txtCedula, txtCorreo, txtUsuario, txtPass}) {
            f.setPreferredSize(fieldDim);
        }

        int r = 0;
        r = addStackedField(card, gbc, r, "Nombre *", txtNombre);
        r = addStackedField(card, gbc, r, "Apellido *", txtApellido);
        r = addStackedField(card, gbc, r, "Cédula *", txtCedula);
        r = addStackedField(card, gbc, r, "Correo electrónico *", txtCorreo);
        r = addStackedField(card, gbc, r, "Nombre de usuario *", txtUsuario);
        r = addStackedField(card, gbc, r, "Contraseña *", txtPass);

        JLabel hint = new JLabel("Mínimo 12 caracteres, combinando letras y números (máx. 72 bytes).");
        hint.setFont(HotelTheme.BODY_SM);
        hint.setForeground(HotelTheme.MUTED);
        gbc.gridy = r++;
        gbc.insets = new Insets(2, 0, 4, 0);
        card.add(hint, gbc);

        wrapper.add(card, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton btnCancelar = secondaryButton("Cancelar");
        JButton btnRegistrar = primaryButton("Crear cuenta");
        btnCancelar.addActionListener(e -> dlg.dispose());
        btnRegistrar.addActionListener(e -> {
            String nom = txtNombre.getText().trim();
            String ape = txtApellido.getText().trim();
            String ced = txtCedula.getText().trim();
            String cor = txtCorreo.getText().trim();
            String usr = txtUsuario.getText().trim();
            String pwd = new String(txtPass.getPassword());

            if (nom.isEmpty() || ape.isEmpty() || ced.isEmpty() || cor.isEmpty() || usr.isEmpty() || pwd.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "Todos los campos son obligatorios.", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!cor.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                JOptionPane.showMessageDialog(dlg, "Ingresa un correo electrónico válido.", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (pwd.length() < 12 || !pwd.matches(".*[A-Za-z].*") || !pwd.matches(".*\\d.*") || pwd.getBytes(StandardCharsets.UTF_8).length > 72) {
                JOptionPane.showMessageDialog(dlg, "La contraseña debe tener al menos 12 caracteres, incluir letras y números, y no exceder 72 bytes.", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String hash = BCrypt.hashpw(pwd, BCrypt.gensalt());
            try (Connection cn = Database.getConnection()) {
                cn.setAutoCommit(false);
                try {
                    // Verificar duplicados en usuarios
                    try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM usuarios WHERE nombre_usuario = ? OR correo_electronico = ?")) {
                        ps.setString(1, usr);
                        ps.setString(2, cor);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                JOptionPane.showMessageDialog(dlg, "El nombre de usuario o correo ya está registrado.", "Duplicado", JOptionPane.WARNING_MESSAGE);
                                cn.rollback();
                                return;
                            }
                        }
                    }

                    // Verificar si existe cliente con ese documento_identidad: solo vincular si el correo también coincide
                    boolean clienteExiste = false;
                    try (PreparedStatement ps = cn.prepareStatement("SELECT correo_electronico FROM clientes WHERE documento_identidad = ?")) {
                        ps.setString(1, ced);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                String correoExistente = rs.getString("correo_electronico");
                                if (correoExistente == null || !correoExistente.equalsIgnoreCase(cor)) {
                                    JOptionPane.showMessageDialog(dlg, "Ya existe un huésped con esa cédula y otro correo. Acude a recepción para vincular tu cuenta.", "Verificación requerida", JOptionPane.WARNING_MESSAGE);
                                    cn.rollback();
                                    return;
                                }
                                clienteExiste = true;
                            }
                        }
                    }

                    if (!clienteExiste) {
                        try (PreparedStatement ps = cn.prepareStatement("INSERT INTO clientes (nombre, apellido, documento_identidad, correo_electronico) VALUES (?, ?, ?, ?)")) {
                            ps.setString(1, nom);
                            ps.setString(2, ape);
                            ps.setString(3, ced);
                            ps.setString(4, cor);
                            ps.executeUpdate();
                        }
                    }

                    int idRolCliente = -1;
                    try (PreparedStatement ps = cn.prepareStatement("SELECT id_rol FROM roles WHERE nombre_rol = 'Cliente' LIMIT 1");
                         ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) idRolCliente = rs.getInt(1);
                    }
                    if (idRolCliente < 0) {
                        JOptionPane.showMessageDialog(dlg, "El rol Cliente no está configurado en la base de datos.", "Error", JOptionPane.ERROR_MESSAGE);
                        cn.rollback();
                        return;
                    }

                    long idUsuarioNuevo = 0;
                    try (PreparedStatement ps = cn.prepareStatement(
                            "INSERT INTO usuarios (nombre_usuario, contrasena_hash, primer_nombre, primer_apellido, correo_electronico, id_rol, activo) VALUES (?, ?, ?, ?, ?, ?, 1)",
                            Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, usr);
                        ps.setString(2, hash);
                        ps.setString(3, nom);
                        ps.setString(4, ape);
                        ps.setString(5, cor);
                        ps.setInt(6, idRolCliente);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) idUsuarioNuevo = keys.getLong(1);
                        }
                    }

                    registrarAuditoria(cn, (int) idUsuarioNuevo, "REGISTRO_CLIENTE", "usuarios", idUsuarioNuevo, "Registro público de cliente: " + usr);
                    cn.commit();
                    JOptionPane.showMessageDialog(dlg, "Cuenta creada correctamente. Ya puedes iniciar sesión.", "Registro exitoso", JOptionPane.INFORMATION_MESSAGE);
                    dlg.dispose();
                } catch (SQLException ex) {
                    cn.rollback();
                    throw ex;
                } finally {
                    cn.setAutoCommit(true);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(dlg, "Error al registrar cliente: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        btns.add(btnCancelar);
        btns.add(btnRegistrar);
        wrapper.add(btns, BorderLayout.SOUTH);
        dlg.add(wrapper, BorderLayout.CENTER);
        dlg.pack();
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(parent);
        dlg.setVisible(true);
    }

    private static int addStackedField(JPanel panel, GridBagConstraints gbc, int row, String labelText, Component field) {
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(HotelTheme.LABEL);
        lbl.setForeground(HotelTheme.TEXT);
        gbc.gridy = row++;
        gbc.insets = new Insets(6, 0, 3, 0);
        panel.add(lbl, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 6, 0);
        panel.add(field, gbc);
        return row;
    }

    private static void registrarAuditoria(Connection cn, Integer idUsuario, String accion, String tabla, Long idReg, String detalle) {
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO auditoria (id_usuario, accion, tabla_afectada, id_registro_afectado, detalle) VALUES (?, ?, ?, ?, ?)")) {
            if (idUsuario == null) ps.setNull(1, java.sql.Types.INTEGER);
            else ps.setInt(1, idUsuario);
            ps.setString(2, accion);
            ps.setString(3, tabla);
            if (idReg == null) ps.setNull(4, java.sql.Types.BIGINT);
            else ps.setLong(4, idReg);
            ps.setString(5, detalle);
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }

    private static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(HotelTheme.SURFACE);
        p.setBorder(BorderFactory.createCompoundBorder(
                new HotelTheme.RoundedBorder(HotelTheme.BORDER, HotelTheme.RADIUS_MD, 1),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        return p;
    }

    private static JTextField styledField(String text) {
        JTextField f = HotelTheme.createTextField();
        f.setText(text == null ? "" : text);
        return f;
    }

    private static JButton primaryButton(String text) { return HotelTheme.createPrimaryButton(text); }
    private static JButton secondaryButton(String text) { return HotelTheme.createSecondaryButton(text); }
    private static JButton dangerButton(String text) { return HotelTheme.createDangerButton(text); }
    private static void styledTable(JTable t) { HotelTheme.styleTable(t); }

    private static void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        JLabel lbl = new JLabel(label);
        lbl.setFont(HotelTheme.BODY);
        lbl.setForeground(HotelTheme.TEXT);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(comp, gbc);
    }
}
