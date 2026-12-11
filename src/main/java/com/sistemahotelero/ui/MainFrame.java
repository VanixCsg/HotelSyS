package com.sistemahotelero.ui;

import com.sistemahotelero.dao.ClienteDao;
import com.sistemahotelero.dao.DashboardDao;
import com.sistemahotelero.dao.HabitacionDao;
import com.sistemahotelero.model.Cliente;
import com.sistemahotelero.model.DashboardResumen;
import com.sistemahotelero.model.Habitacion;
import com.sistemahotelero.model.OcupacionActual;
import com.sistemahotelero.model.Usuario;
import com.sistemahotelero.security.RolePermissions;
import com.sistemahotelero.service.AutenticacionService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Main desktop shell and core views aligned with the HotelSys Stitch design system. */
public class MainFrame extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(MainFrame.class.getName());
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-PA"));

    private final Usuario usuario;
    private final DashboardDao dashboardDao = new DashboardDao();
    private final ClienteDao clienteDao = new ClienteDao();
    private final HabitacionDao habitacionDao = new HabitacionDao();
    private final AutenticacionService autenticacionService = new AutenticacionService();

    private final JPanel contenido = new JPanel(new BorderLayout(16, 16));
    private final JLabel tituloPagina = new JLabel("Dashboard");
    private final Map<String, Runnable> accionesNavegacion = new LinkedHashMap<>();
    private final JComboBox<String> navegacionCompacta = new JComboBox<>();
    private final Map<JTextField, JLabel> clienteFeedback = new WeakHashMap<>();

    private JPanel sidebar;
    private JPanel identidadChip;
    private JButton cuentaBtn;
    private JButton opcionNavegacionActiva;

    public MainFrame(Usuario usuario) {
        super("HotelSys — Gestión Hotelera");
        this.usuario = usuario;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int windowWidth = Math.max(820, Math.min(1320, screen.width - 48));
        int windowHeight = Math.max(580, Math.min(840, screen.height - 72));
        setSize(windowWidth, windowHeight);
        setMinimumSize(new Dimension(Math.min(760, windowWidth), Math.min(540, windowHeight)));
        setLocationRelativeTo(null);
        getContentPane().setBackground(HotelTheme.BACKGROUND);
        setLayout(new BorderLayout());

        add(crearSidebar(), BorderLayout.WEST);
        add(crearZonaPrincipal(), BorderLayout.CENTER);
        estilizarArbol(getContentPane());

        navegacionCompacta.addActionListener(e -> {
            Runnable action = accionesNavegacion.get(navegacionCompacta.getSelectedItem());
            if (action != null) action.run();
        });
        ajustarParaResolucion();
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) { ajustarParaResolucion(); }
        });
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { cerrarSesion(); }
        });
        if (usuario.tieneRol("Cliente")) {
            mostrarClienteReservas();
        } else if (usuario.tieneRol("MANTENIMIENTO")) {
            abrir("Mantenimiento");
        } else {
            cargarDashboard();
        }
    }

    private JPanel crearSidebar() {
        sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(228, 0));
        sidebar.setBackground(HotelTheme.SIDEBAR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, HotelTheme.BORDER));

        JPanel cabecera = new JPanel(new BorderLayout(10, 0));
        cabecera.setOpaque(false);
        cabecera.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, HotelTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 14)));

        HotelTheme.RoundedPanel marca = new HotelTheme.RoundedPanel(HotelTheme.PRIMARY, null, 8);
        marca.setLayout(new BorderLayout());
        marca.setPreferredSize(new Dimension(36, 36));
        JLabel marcaTxt = new JLabel("H", SwingConstants.CENTER);
        marcaTxt.setForeground(Color.WHITE);
        marcaTxt.setFont(HotelTheme.TITLE_LG.deriveFont(Font.BOLD, 18f));
        marca.add(marcaTxt, BorderLayout.CENTER);
        cabecera.add(marca, BorderLayout.WEST);

        JPanel marcaTexto = new JPanel(new GridLayout(2, 1));
        marcaTexto.setOpaque(false);
        JLabel nombre = new JLabel("HotelSys");
        nombre.setForeground(HotelTheme.TEXT);
        nombre.setFont(HotelTheme.TITLE_LG);
        JLabel subtitulo = new JLabel("Gestión Hotelera");
        subtitulo.setForeground(HotelTheme.MUTED);
        subtitulo.setFont(HotelTheme.BODY_SM);
        marcaTexto.add(nombre);
        marcaTexto.add(subtitulo);
        cabecera.add(marcaTexto, BorderLayout.CENTER);
        sidebar.add(cabecera, BorderLayout.NORTH);

        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        boolean cliente = usuario.tieneRol("Cliente") && !usuario.tieneRol("Administrador") && !usuario.tieneRol("Recepcionista");
        boolean dashboardVisible = RolePermissions.canPerform(usuario, RolePermissions.Module.DASHBOARD, RolePermissions.Action.VIEW);
        if (dashboardVisible) {
            seccion(menu, "PRINCIPAL");
            item(menu, "Dashboard", "dashboard", this::cargarDashboard);
        }

        boolean recepcion = usuario.tieneRol("Administrador") || usuario.tieneRol("Recepcionista");
        if (recepcion) {
            seccion(menu, "OPERACIÓN");
            item(menu, "Reservas", "reservas", () -> abrir("Reservas"));
            item(menu, "Disponibilidad", "disponibilidad", () -> abrir("Disponibilidad"));
            item(menu, "Check-in", "check-in", () -> abrir("Check-in"));
            item(menu, "Check-out", "check-out", () -> abrir("Check-out"));
            item(menu, "Pagos", "pagos", () -> abrir("Pagos"));

            seccion(menu, "CATÁLOGOS");
            item(menu, "Clientes", "clientes", this::cargarClientes);
            item(menu, "Habitaciones", "habitaciones", this::cargarHabitaciones);
            item(menu, "Tipos de habitación", "habitaciones", this::mostrarTiposHabitacion);
            item(menu, "Servicios", "servicios", () -> abrir("Servicios"));
            item(menu, "Estados del sistema", "reglas", this::mostrarEstados);
        }

        boolean administracionVisible = usuario.tieneRol("Administrador") || usuario.tieneRol("Supervisor") || usuario.tieneRol("Consultor") || usuario.tieneRol("Cajero");
        if (administracionVisible) {
            seccion(menu, "ADMINISTRACIÓN");
            item(menu, "Reportes", "reportes", () -> abrir("Reportes"));
            item(menu, "Auditoría", "reportes", this::mostrarAuditoria);
        }
        if (usuario.tieneRol("Consultor") && !recepcion) {
            item(menu, "Disponibilidad", "disponibilidad", () -> abrir("Disponibilidad"));
        }
        if (usuario.tieneRol("Cajero") && !recepcion) {
            item(menu, "Pagos", "pagos", () -> abrir("Pagos"));
            item(menu, "Cuentas y pagos", "pagos", this::mostrarCuentasMetodos);
        }
        if (usuario.tieneRol("Limpieza") && !recepcion) {
            seccion(menu, "HOUSEKEEPING");
            item(menu, "Control de habitaciones", "habitaciones", this::mostrarLimpieza);
            item(menu, "Estados del sistema", "reglas", this::mostrarEstados);
        }
        if (RolePermissions.canPerform(usuario, RolePermissions.Module.MANTENIMIENTO, RolePermissions.Action.VIEW)) {
            seccion(menu, "INSTALACIONES");
            item(menu, "Mantenimiento", "habitaciones", () -> abrir("Mantenimiento"));
        }
        if (cliente) {
            seccion(menu, "MIS TAREAS");
            item(menu, "Disponibilidad", "disponibilidad", () -> abrir("Disponibilidad"));
            item(menu, "Mis reservas", "reservas", this::mostrarClienteReservas);
            item(menu, "Mis pagos", "pagos", this::mostrarClientePagos);
        }
        if (usuario.tieneRol("Administrador")) {
            item(menu, "Usuarios", "usuarios", () -> abrir("Usuarios"));
            item(menu, "Cuentas y pagos", "pagos", this::mostrarCuentasMetodos);
        }
        if (cliente) {
            item(menu, "Reglas del hotel", "reglas", this::mostrarReglas);
            item(menu, "Mi cuenta", "mi cuenta", this::cargarMiCuenta);
        } else {
            seccion(menu, "MI CUENTA");
            item(menu, "Reglas del hotel", "reglas", this::mostrarReglas);
            item(menu, "Mi cuenta", "mi cuenta", this::cargarMiCuenta);
        }

        JScrollPane menuScroll = new JScrollPane(menu, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        menuScroll.setBorder(BorderFactory.createEmptyBorder());
        menuScroll.getViewport().setBackground(HotelTheme.SIDEBAR);
        sidebar.add(menuScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, HotelTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 10, 12, 10)));
        JButton salir = new JButton("Cerrar sesión", HotelTheme.vectorIcon("logout", 15, HotelTheme.DANGER_TEXT));
        salir.setHorizontalAlignment(SwingConstants.LEFT);
        salir.setIconTextGap(10);
        salir.setFont(HotelTheme.BODY.deriveFont(Font.BOLD, 13f));
        salir.setForeground(HotelTheme.DANGER_TEXT);
        salir.setBackground(HotelTheme.SIDEBAR);
        salir.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        salir.setFocusPainted(false);
        salir.setContentAreaFilled(false);
        salir.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        salir.putClientProperty("hotelsys.styled", Boolean.TRUE);
        salir.addActionListener(e -> cerrarSesion());
        footer.add(salir, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void seccion(JPanel menu, String texto) {
        JLabel label = new JLabel(texto);
        label.setForeground(HotelTheme.MUTED);
        label.setFont(HotelTheme.LABEL_SM);
        label.setBorder(BorderFactory.createEmptyBorder(14, 10, 5, 0));
        label.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(label);
    }

    private void item(JPanel menu, String texto, String iconKey, Runnable accion) {
        JButton boton = new JButton(texto) {
            @Override protected void paintComponent(Graphics g) {
                boolean selected = Boolean.TRUE.equals(getClientProperty("hotelsys.selectedNavigation"));
                boolean hover = getModel().isRollover();
                if (selected || hover) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(selected ? HotelTheme.PRIMARY_TINT : HotelTheme.SURFACE_CONTAINER);
                    g2.fill(new RoundRectangle2D.Float(0, 1, getWidth(), getHeight() - 2, HotelTheme.RADIUS_SM, HotelTheme.RADIUS_SM));
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        boton.setHorizontalAlignment(SwingConstants.LEFT);
        boton.setIconTextGap(10);
        boton.setFocusPainted(false);
        boton.setBorderPainted(false);
        boton.setContentAreaFilled(false);
        boton.setOpaque(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        boton.setPreferredSize(new Dimension(204, 36));
        boton.putClientProperty("hotelsys.sidebarButton", Boolean.TRUE);
        boton.putClientProperty("hotelsys.iconKey", iconKey);

        if (opcionNavegacionActiva == null) {
            opcionNavegacionActiva = boton;
            boton.putClientProperty("hotelsys.selectedNavigation", Boolean.TRUE);
        }
        Runnable seleccionarYAccionar = () -> {
            if (opcionNavegacionActiva != null) {
                opcionNavegacionActiva.putClientProperty("hotelsys.selectedNavigation", Boolean.FALSE);
            }
            opcionNavegacionActiva = boton;
            boton.putClientProperty("hotelsys.selectedNavigation", Boolean.TRUE);
            if (!texto.equals(navegacionCompacta.getSelectedItem())) navegacionCompacta.setSelectedItem(texto);
            estilizarArbol(sidebar);
            sidebar.repaint();
            accion.run();
        };
        boton.setAlignmentX(LEFT_ALIGNMENT);
        boton.addActionListener(e -> seleccionarYAccionar.run());
        actualizarEstiloNavegacion(boton);
        menu.add(boton);
        accionesNavegacion.put(texto, seleccionarYAccionar);
        navegacionCompacta.addItem(texto);
    }

    private JPanel crearZonaPrincipal() {
        JPanel zona = new JPanel(new BorderLayout());
        zona.setBackground(HotelTheme.BACKGROUND);

        JPanel topbar = new JPanel(new BorderLayout(16, 0));
        topbar.setBackground(HotelTheme.SURFACE);
        topbar.setPreferredSize(new Dimension(0, 56));
        topbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, HotelTheme.BORDER),
                BorderFactory.createEmptyBorder(8, 24, 8, 24)));

        JPanel leftBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        leftBar.setOpaque(false);
        tituloPagina.setForeground(HotelTheme.TEXT);
        tituloPagina.setFont(HotelTheme.HEADLINE);
        leftBar.add(tituloPagina);

        HotelTheme.RoundedPanel datePill = new HotelTheme.RoundedPanel(HotelTheme.SURFACE_CONTAINER, HotelTheme.BORDER, 99);
        datePill.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 3));
        JLabel fecha = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("es-PA"))));
        fecha.setFont(HotelTheme.MONO.deriveFont(12f));
        fecha.setForeground(HotelTheme.MUTED);
        datePill.add(fecha);
        leftBar.add(datePill);
        topbar.add(leftBar, BorderLayout.WEST);

        navegacionCompacta.setVisible(false);
        navegacionCompacta.setPreferredSize(new Dimension(210, 36));
        navegacionCompacta.setFont(HotelTheme.BODY);
        topbar.add(navegacionCompacta, BorderLayout.CENTER);

        JPanel rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 3));
        rightBar.setOpaque(false);

        identidadChip = new HotelTheme.RoundedPanel(HotelTheme.SURFACE_LOW, HotelTheme.BORDER, 99);
        identidadChip.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        HotelTheme.RoundedPanel avatar = new HotelTheme.RoundedPanel(HotelTheme.PRIMARY_TINT, null, 99);
        avatar.setLayout(new BorderLayout());
        avatar.setPreferredSize(new Dimension(26, 26));
        JLabel iniciales = new JLabel(iniciales(usuario.nombreCompleto()), SwingConstants.CENTER);
        iniciales.setForeground(HotelTheme.PRIMARY);
        iniciales.setFont(HotelTheme.LABEL_SM);
        avatar.add(iniciales, BorderLayout.CENTER);
        identidadChip.add(avatar);

        JLabel userInfo = new JLabel(usuario.nombreCompleto() + " · " + usuario.nombreRol());
        userInfo.setFont(HotelTheme.BODY_SM.deriveFont(Font.BOLD, 12f));
        userInfo.setForeground(HotelTheme.TEXT);
        identidadChip.add(userInfo);

        cuentaBtn = HotelTheme.createSecondaryButton("Mi cuenta");
        cuentaBtn.addActionListener(e -> seleccionarYEjecutar("Mi cuenta"));

        rightBar.add(identidadChip);
        rightBar.add(cuentaBtn);
        topbar.add(rightBar, BorderLayout.EAST);

        zona.add(topbar, BorderLayout.NORTH);

        contenido.setBackground(HotelTheme.BACKGROUND);
        contenido.setBorder(BorderFactory.createEmptyBorder(22, 24, 28, 24));
        JScrollPane bodyScroll = new JScrollPane(contenido);
        bodyScroll.setBorder(BorderFactory.createEmptyBorder());
        bodyScroll.getViewport().setBackground(HotelTheme.BACKGROUND);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(16);
        zona.add(bodyScroll, BorderLayout.CENTER);
        return zona;
    }

    private void seleccionarYEjecutar(String navKey) {
        Runnable r = accionesNavegacion.get(navKey);
        if (r != null) r.run();
    }

    private void ajustarParaResolucion() {
        boolean compact = getWidth() < 930;
        if (sidebar != null) sidebar.setVisible(!compact);
        navegacionCompacta.setVisible(compact);
        if (identidadChip != null) identidadChip.setVisible(!compact);
        if (cuentaBtn != null) cuentaBtn.setVisible(!compact);
        if (getContentPane() != null) {
            getContentPane().revalidate();
            getContentPane().repaint();
        }
    }

    private void actualizarEstiloNavegacion(JButton button) {
        boolean selected = Boolean.TRUE.equals(button.getClientProperty("hotelsys.selectedNavigation"));
        String iconKey = (String) button.getClientProperty("hotelsys.iconKey");
        Color fg = selected ? HotelTheme.PRIMARY : HotelTheme.TEXT;
        button.setForeground(fg);
        button.setFont(HotelTheme.BODY.deriveFont(selected ? Font.BOLD : Font.PLAIN, 13f));
        button.setIcon(HotelTheme.vectorIcon(iconKey, 15, selected ? HotelTheme.PRIMARY : HotelTheme.MUTED));
        button.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 10));
    }

    private String iniciales(String nombre) {
        if (nombre == null || nombre.isBlank()) return "HS";
        String[] partes = nombre.trim().split("\\s+");
        return partes.length == 1
                ? partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase(Locale.ROOT)
                : (partes[0].substring(0, 1) + partes[partes.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private void cargarDashboard() {
        if(!authorize(RolePermissions.Module.DASHBOARD,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Dashboard");
        contenido.removeAll();

        JPanel panel = new JPanel(new BorderLayout(16, 16));
        panel.setBackground(HotelTheme.BACKGROUND);

        // Top action bar
        JPanel hero = new JPanel(new BorderLayout(12, 0));
        hero.setOpaque(false);
        JLabel desc = new JLabel("Resumen operativo de recepción, ocupación e ingresos al día de hoy.");
        desc.setFont(HotelTheme.BODY);
        desc.setForeground(HotelTheme.MUTED);
        hero.add(desc, BorderLayout.WEST);

        JButton nuevaReserva = HotelTheme.createPrimaryButton("+ Nueva reserva");
        nuevaReserva.addActionListener(e -> seleccionarYEjecutar("Reservas"));
        JPanel heroActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        heroActions.setOpaque(false);
        heroActions.add(nuevaReserva);
        hero.add(heroActions, BorderLayout.EAST);
        panel.add(hero, BorderLayout.NORTH);

        JPanel cuerpo = new JPanel();
        cuerpo.setBackground(HotelTheme.BACKGROUND);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));

        try {
            DashboardResumen resumen = dashboardDao.obtenerResumen();
            int total = Math.max(0, resumen.totalHabitaciones());
            int ocupadas = Math.max(0, resumen.ocupadas());
            int pct = total == 0 ? 0 : (int) Math.round((ocupadas * 100.0) / total);

            // 4 KPI Cards
            JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 14));
            kpiGrid.setOpaque(false);
            kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
            kpiGrid.add(HotelTheme.createKpiCard("Ocupación hoy", pct + "%",
                    ocupadas + " de " + total + " habitaciones ocupadas", HotelTheme.PRIMARY));
            kpiGrid.add(HotelTheme.createKpiCard("Reservas hoy", String.valueOf(resumen.reservasHoy()),
                    resumen.pendientes() + " pendientes · " + resumen.confirmadas() + " confirmadas", HotelTheme.WARNING));
            kpiGrid.add(HotelTheme.createKpiCard("Ingresos hoy", MONEY.format(resumen.ingresosDia()),
                    "Mes: " + MONEY.format(resumen.ingresosMes()), HotelTheme.SUCCESS));
            kpiGrid.add(HotelTheme.createKpiCard("Disponibles", String.valueOf(resumen.disponibles()),
                    resumen.mantenimiento() + " en mantenimiento", HotelTheme.SUCCESS));
            cuerpo.add(kpiGrid);
            cuerpo.add(Box.createVerticalStrut(16));

            // 2-Column split: Left (Table), Right (Room Status + Frequent Actions)
            JPanel split = new JPanel(new GridBagLayout());
            split.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridy = 0;
            gbc.fill = GridBagConstraints.BOTH;
            gbc.anchor = GridBagConstraints.NORTHWEST;

            JButton irPagos = HotelTheme.createSecondaryButton("Ir a Pagos");
            irPagos.addActionListener(e -> seleccionarYEjecutar("Pagos"));
            JPanel ocupacionCard = HotelTheme.createCard("Ocupación actual — habitaciones asignadas",
                    "Huéspedes alojados actualmente en el hotel", irPagos);
            DefaultTableModel modelo = new DefaultTableModel(new Object[]{"Hab.", "Tipo", "Huésped", "Sale el", "Estado"}, 0) {
                @Override public boolean isCellEditable(int row, int column) { return false; }
            };
            for (OcupacionActual fila : dashboardDao.obtenerOcupacionActual()) {
                modelo.addRow(new Object[]{
                        fila.habitacion(),
                        fila.tipo(),
                        fila.huesped(),
                        fila.fechaSalida().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        "Ocupada"
                });
            }
            JTable tabla = new JTable(modelo);
            HotelTheme.styleTable(tabla);
            JScrollPane ocupacionScroll = HotelTheme.createTableScroll(tabla);
            actualizarEstadoVacio(tabla, ocupacionScroll, "No hay habitaciones ocupadas en este momento.");
            ocuparAlturaDeFilas(tabla, ocupacionScroll, ocupacionCard);
            ocupacionCard.add(ocupacionScroll, BorderLayout.CENTER);

            gbc.gridx = 0;
            gbc.weightx = 0.65;
            gbc.weighty = 1.0;
            gbc.insets = new Insets(0, 0, 0, 14);
            split.add(ocupacionCard, gbc);

            // Right Stack
            JPanel rightStack = new JPanel();
            rightStack.setOpaque(false);
            rightStack.setLayout(new BoxLayout(rightStack, BoxLayout.Y_AXIS));

            JLabel totalPill = new JLabel(total + " total");
            totalPill.setFont(HotelTheme.LABEL_SM);
            totalPill.setForeground(HotelTheme.MUTED);
            JPanel roomStatusCard = HotelTheme.createCard("Estado de habitaciones", null, totalPill);
            JPanel statusRows = new JPanel(new GridLayout(0, 1, 0, 8));
            statusRows.setOpaque(false);
            statusRows.add(statusSummaryRow("Disponibles", resumen.disponibles(), HotelTheme.SUCCESS));
            statusRows.add(statusSummaryRow("Ocupadas", resumen.ocupadas(), HotelTheme.PRIMARY));
            statusRows.add(statusSummaryRow("Limpieza / mantenimiento", resumen.mantenimiento(), HotelTheme.DANGER));
            statusRows.add(statusSummaryRow("Semana cobrada", MONEY.format(resumen.ingresosSemana()), HotelTheme.MUTED));
            roomStatusCard.add(statusRows, BorderLayout.CENTER);
            roomStatusCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));
            rightStack.add(roomStatusCard);
            rightStack.add(Box.createVerticalStrut(14));

            JPanel quickCard = HotelTheme.createCard("Accesos frecuentes", null, null);
            JPanel quickList = new JPanel(new GridLayout(0, 1, 0, 8));
            quickList.setOpaque(false);
            quickList.add(quickActionRow("pagos", "Registrar pago", "Liquidar saldo pendiente", () -> seleccionarYEjecutar("Pagos")));
            quickList.add(quickActionRow("disponibilidad", "Consultar disponibilidad", "Ver habitaciones libres por fecha", () -> seleccionarYEjecutar("Disponibilidad")));
            quickList.add(quickActionRow("check-in", "Registrar Check-in", "Ingreso de huéspedes con reserva", () -> seleccionarYEjecutar("Check-in")));
            quickList.add(quickActionRow("check-out", "Registrar Check-out", "Salida y liberación de habitación", () -> seleccionarYEjecutar("Check-out")));
            quickList.add(quickActionRow("clientes", "Nuevo cliente", "Agregar huésped al directorio", () -> formularioCliente(null, this::cargarClientes)));
            quickCard.add(quickList, BorderLayout.CENTER);
            rightStack.add(quickCard);

            gbc.gridx = 1;
            gbc.weightx = 0.35;
            gbc.insets = new Insets(0, 0, 0, 0);
            split.add(rightStack, gbc);

            cuerpo.add(split);
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "No fue posible cargar el dashboard", ex);
            cuerpo.add(HotelTheme.createAlertBanner(
                    "No pudimos cargar los datos del panel. Revisa tu conexión e inténtalo de nuevo.", "error", null));
        }

        panel.add(cuerpo, BorderLayout.CENTER);
        contenido.add(panel, BorderLayout.CENTER);
        estilizarArbol(contenido);
        contenido.revalidate();
        contenido.repaint();
    }

    private JPanel statusSummaryRow(String label, Object value, Color dotColor) {
        HotelTheme.RoundedPanel row = new HotelTheme.RoundedPanel(HotelTheme.SURFACE_LOW, HotelTheme.BORDER, HotelTheme.RADIUS_SM);
        row.setLayout(new BorderLayout(8, 0));
        row.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JPanel dot = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(dotColor);
                g2.fillOval(0, 3, 8, 8);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(10, 14));
        JLabel lbl = new JLabel(label);
        lbl.setFont(HotelTheme.BODY_SM.deriveFont(Font.BOLD, 13f));
        lbl.setForeground(HotelTheme.TEXT);
        left.add(dot);
        left.add(lbl);

        JLabel val = new JLabel(String.valueOf(value));
        val.setFont(HotelTheme.MONO.deriveFont(Font.BOLD, 13f));
        val.setForeground(HotelTheme.TEXT);

        row.add(left, BorderLayout.CENTER);
        row.add(val, BorderLayout.EAST);
        return row;
    }

    private JButton quickActionRow(String iconKey, String title, String subtitle, Runnable action) {
        JButton btn = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? HotelTheme.SURFACE_CONTAINER : HotelTheme.SURFACE_LOW);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1f, getHeight() - 1f, HotelTheme.RADIUS_SM, HotelTheme.RADIUS_SM));
                g2.setColor(getModel().isRollover() ? HotelTheme.OUTLINE : HotelTheme.BORDER);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1.5f, getHeight() - 1.5f, HotelTheme.RADIUS_SM, HotelTheme.RADIUS_SM));
                g2.dispose();
            }
        };
        btn.setLayout(new BorderLayout(10, 0));
        btn.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty("hotelsys.styled", Boolean.TRUE);

        JLabel icon = new JLabel(HotelTheme.vectorIcon(iconKey, 16, HotelTheme.PRIMARY));
        JPanel txt = new JPanel(new GridLayout(2, 1));
        txt.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(HotelTheme.LABEL);
        t.setForeground(HotelTheme.TEXT);
        JLabel s = new JLabel(subtitle);
        s.setFont(HotelTheme.BODY_SM);
        s.setForeground(HotelTheme.MUTED);
        txt.add(t);
        txt.add(s);

        JLabel chev = new JLabel(HotelTheme.vectorIcon("chevron", 14, HotelTheme.MUTED));
        btn.add(icon, BorderLayout.WEST);
        btn.add(txt, BorderLayout.CENTER);
        btn.add(chev, BorderLayout.EAST);
        btn.addActionListener(e -> action.run());
        return btn;
    }

    private void abrir(String modulo) {
        tituloPagina.setText(modulo);
        contenido.removeAll();
        try {
            JPanel migrated = HotelModuleViews.create(modulo, usuario);
            if (migrated != null) {
                contenido.add(migrated, BorderLayout.CENTER);
                estilizarArbol(contenido);
                contenido.revalidate();
                contenido.repaint();
                return;
            }
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "No fue posible cargar el módulo " + modulo, ex);
            contenido.add(HotelTheme.createAlertBanner(UiMessages.forProblem(ex), "error", null), BorderLayout.NORTH);
            contenido.revalidate();
            contenido.repaint();
            return;
        }
        JPanel estado = HotelTheme.createCard(modulo, "Vista " + modulo + " · HotelSys Gestión Hotelera", null);
        JLabel nota = new JLabel("Este apartado todavía no está disponible en la aplicación Java.");
        nota.setForeground(HotelTheme.MUTED);
        estado.add(nota, BorderLayout.CENTER);
        contenido.add(estado, BorderLayout.CENTER);
        estilizarArbol(contenido);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarReglas() {
        if(!authorize(RolePermissions.Module.REGLAS_HOTEL,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Reglas del hotel");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelReglas(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarTiposHabitacion() {
        if(!authorize(RolePermissions.Module.TIPOS_HABITACION,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Tipos de habitación");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelTiposHabitacion(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarCuentasMetodos() {
        if(!authorize(RolePermissions.Module.CUENTAS_PAGOS,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Cuentas bancarias y métodos de pago");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelCuentasMetodos(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarAuditoria() {
        if(!authorize(RolePermissions.Module.AUDITORIA,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Auditoría del sistema");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelAuditoria(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarEstados() {
        if(!authorize(RolePermissions.Module.ESTADOS_SISTEMA,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Estados del sistema");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelEstados(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarLimpieza() {
        if(!authorize(RolePermissions.Module.CONTROL_LIMPIEZA,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Control de habitaciones (Limpieza)");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelLimpieza(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarClienteReservas() {
        if(!authorize(RolePermissions.Module.MIS_RESERVAS,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Mis reservas");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelClienteReservas(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarClientePagos() {
        if(!authorize(RolePermissions.Module.MIS_PAGOS,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Mis pagos");
        contenido.removeAll();
        contenido.add(ExtraModulesPanel.crearPanelClientePagos(usuario), BorderLayout.CENTER);
        contenido.revalidate();
        contenido.repaint();
    }

    private void mostrarReglasLegacy() {
        tituloPagina.setText("Reglas del hotel");
        contenido.removeAll();

        JPanel page = new JPanel(new BorderLayout(12, 16));
        page.setBackground(HotelTheme.BACKGROUND);

        JLabel desc = new JLabel("Políticas generales de operación, horarios y normas de convivencia para recepción.");
        desc.setFont(HotelTheme.BODY);
        desc.setForeground(HotelTheme.MUTED);
        page.add(desc, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, contenido.getWidth() < 900 ? 1 : 2, 14, 14));
        grid.setBackground(HotelTheme.BACKGROUND);
        grid.add(regla("Horarios y estadía",
                "• Check-in estándar: desde las 15:00 con documento de identidad vigente.\n\n"
                        + "• Check-out estándar: hasta las 12:00. La salida tardía puede generar recargo.\n\n"
                        + "• Salida el mismo día: se cobra una noche de tarifa.\n\n"
                        + "• Cancelación sin costo hasta 24 horas antes de la entrada."));
        grid.add(regla("Capacidad por habitación",
                "• Sencilla: 1 huésped.\n\n"
                        + "• Doble estándar: de 1 a 2 huéspedes.\n\n"
                        + "• Suite: de 1 a 2 huéspedes.\n\n"
                        + "• Familiar: de 4 a 6 huéspedes."));
        grid.add(regla("Servicios y pagos",
                "• Todo consumo adicional se suma a la cuenta de la reserva.\n\n"
                        + "• El registro de pago liquida el saldo pendiente completo.\n\n"
                        + "• El check-out desglosa la estadía y cada servicio cargado."));
        grid.add(regla("Convivencia y cuidado",
                "• Prohibido fumar dentro de las habitaciones.\n\n"
                        + "• Horario de silencio en pasillos: de 22:00 a 07:00.\n\n"
                        + "• No se permiten visitas después de las 21:00 ni mascotas sin autorización.\n\n"
                        + "• Los daños a las instalaciones se cargan a la reserva."));

        page.add(grid, BorderLayout.CENTER);
        page.addComponentListener(new ComponentAdapter() {
            private int columns = contenido.getWidth() < 900 ? 1 : 2;
            @Override public void componentResized(ComponentEvent e) {
                int next = page.getWidth() < 900 ? 1 : 2;
                if (next != columns) {
                    columns = next;
                    grid.setLayout(new GridLayout(0, columns, 14, 14));
                    grid.revalidate();
                }
            }
        });
        contenido.add(page);
        estilizarArbol(contenido);
        contenido.revalidate();
        contenido.repaint();
    }

    private JPanel regla(String titulo, String texto) {
        JPanel p = HotelTheme.createCard(titulo, null, new HotelTheme.StatusBadge("Vigente"));
        JTextArea area = new JTextArea(texto);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(HotelTheme.SURFACE);
        area.setForeground(HotelTheme.TEXT);
        area.setFont(HotelTheme.BODY);
        JScrollPane scroll = new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private void cargarMiCuenta() {
        if(!authorize(RolePermissions.Module.MI_CUENTA,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Mi cuenta");
        contenido.removeAll();

        JPanel page = new JPanel();
        page.setBackground(HotelTheme.BACKGROUND);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        // 1. Profile Header Card
        HotelTheme.RoundedPanel profileBanner = new HotelTheme.RoundedPanel(HotelTheme.SURFACE, HotelTheme.BORDER, HotelTheme.RADIUS_MD);
        profileBanner.setLayout(new BorderLayout(16, 0));
        profileBanner.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        profileBanner.setAlignmentX(LEFT_ALIGNMENT);
        profileBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        JPanel profileLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        profileLeft.setOpaque(false);

        HotelTheme.RoundedPanel bigAvatar = new HotelTheme.RoundedPanel(HotelTheme.PRIMARY_TINT, null, 99);
        bigAvatar.setLayout(new BorderLayout());
        bigAvatar.setPreferredSize(new Dimension(56, 56));
        JLabel bigInitials = new JLabel(iniciales(usuario.nombreCompleto()), SwingConstants.CENTER);
        bigInitials.setFont(HotelTheme.HEADLINE);
        bigInitials.setForeground(HotelTheme.PRIMARY);
        bigAvatar.add(bigInitials, BorderLayout.CENTER);
        profileLeft.add(bigAvatar);

        JPanel identityStack = new JPanel();
        identityStack.setOpaque(false);
        identityStack.setLayout(new BoxLayout(identityStack, BoxLayout.Y_AXIS));
        JLabel fullName = new JLabel(usuario.nombreCompleto());
        fullName.setFont(HotelTheme.HEADLINE);
        fullName.setForeground(HotelTheme.TEXT);

        JPanel metaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        metaRow.setOpaque(false);
        JLabel userHandle = new JLabel("@" + usuario.nombreUsuario());
        userHandle.setFont(HotelTheme.MONO.deriveFont(12f));
        userHandle.setForeground(HotelTheme.MUTED);
        metaRow.add(userHandle);
        metaRow.add(new HotelTheme.StatusBadge(usuario.nombreRol()));
        metaRow.add(new HotelTheme.StatusBadge("Activo"));

        identityStack.add(fullName);
        identityStack.add(metaRow);
        profileLeft.add(identityStack);

        JButton signOutBtn = HotelTheme.createDangerButton("Cerrar sesión");
        signOutBtn.addActionListener(e -> cerrarSesion());
        JPanel profileRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 10));
        profileRight.setOpaque(false);
        profileRight.add(signOutBtn);

        profileBanner.add(profileLeft, BorderLayout.CENTER);
        profileBanner.add(profileRight, BorderLayout.EAST);

        page.add(profileBanner);
        page.add(Box.createVerticalStrut(16));

        // 2. Two-column content: Left (Account details & Permissions), Right (Security & Password)
        JPanel columns = new JPanel(new GridBagLayout());
        columns.setOpaque(false);
        columns.setAlignmentX(LEFT_ALIGNMENT);

        // Left Stack
        JPanel leftStack = new JPanel();
        leftStack.setOpaque(false);
        leftStack.setLayout(new BoxLayout(leftStack, BoxLayout.Y_AXIS));

        JPanel datos = HotelTheme.createCard("Datos de la cuenta", "Información general de tu perfil", null);
        JPanel filas = new JPanel();
        filas.setOpaque(false);
        filas.setLayout(new BoxLayout(filas, BoxLayout.Y_AXIS));
        filas.add(filaCuenta("Nombre completo", usuario.nombreCompleto(), false));
        filas.add(Box.createVerticalStrut(10));
        filas.add(filaCuenta("Nombre de usuario", usuario.nombreUsuario(), true));
        filas.add(Box.createVerticalStrut(10));
        filas.add(filaCuenta("Rol asignado", usuario.nombreRol(), false));
        datos.add(filas, BorderLayout.CENTER);
        datos.setAlignmentX(LEFT_ALIGNMENT);
        leftStack.add(datos);
        leftStack.add(Box.createVerticalStrut(14));

        JPanel permisosCard = HotelTheme.createCard("Permisos del rol", "Módulos habilitados para " + usuario.nombreRol(), null);
        JPanel permisosList = new JPanel(new GridLayout(0, 1, 0, 8));
        permisosList.setOpaque(false);
        if (usuario.tieneRol("Administrador")) {
            permisosList.add(permisoItem("Operación diaria: Reservas, Disponibilidad, Check-in y Check-out"));
            permisosList.add(permisoItem("Catálogos: Clientes, Habitaciones (incluye eliminar) y Servicios"));
            permisosList.add(permisoItem("Finanzas y Análisis: Pagos y Reportes gerenciales"));
            permisosList.add(permisoItem("Administración: Gestión de cuentas de usuario y roles"));
        } else if (usuario.tieneRol("Supervisor")) {
            permisosList.add(permisoItem("Panel principal: Resumen de ocupación e ingresos"));
            permisosList.add(permisoItem("Análisis: Consulta de reportes e historial de reservas"));
            permisosList.add(permisoItem("Ayuda: Reglas del hotel y gestión de cuenta personal"));
        } else {
            permisosList.add(permisoItem("Operación diaria: Reservas, Disponibilidad, Check-in y Check-out"));
            permisosList.add(permisoItem("Catálogos: Registro y edición de Clientes y Habitaciones"));
            permisosList.add(permisoItem("Cobros: Registro de pagos y consulta de consumos"));
        }
        permisosCard.add(permisosList, BorderLayout.CENTER);
        permisosCard.setAlignmentX(LEFT_ALIGNMENT);
        leftStack.add(permisosCard);

        // Right Column: Security & Password
        JPanel clave = HotelTheme.createCard("Seguridad y contraseña", "Actualice su clave de acceso periódicamente", null);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JPanel alertSlot = new JPanel(new BorderLayout());
        alertSlot.setOpaque(false);
        alertSlot.setAlignmentX(LEFT_ALIGNMENT);
        alertSlot.setVisible(false);
        form.add(alertSlot);

        JPasswordField actual = HotelTheme.createPasswordField();
        JPasswordField nueva = HotelTheme.createPasswordField();
        JPasswordField confirmar = HotelTheme.createPasswordField();

        JLabel actualError = labelValidacion();
        JLabel nuevaError = labelValidacion();
        JLabel confirmarError = labelValidacion();

        JPanel actualGroup = campoCuentaConOjo("Contraseña actual", actual);
        actualGroup.add(actualError);
        JPanel nuevaGroup = campoCuentaConOjo("Nueva contraseña", nueva);
        nuevaGroup.add(nuevaError);
        JPanel confirmGroup = campoCuentaConOjo("Confirmar nueva contraseña", confirmar);
        confirmGroup.add(confirmarError);

        form.add(actualGroup);
        form.add(Box.createVerticalStrut(10));
        form.add(nuevaGroup);
        form.add(Box.createVerticalStrut(8));

        // Live requirements checklist
        HotelTheme.RoundedPanel reqBox = new HotelTheme.RoundedPanel(HotelTheme.SURFACE_LOW, HotelTheme.BORDER, HotelTheme.RADIUS_SM);
        reqBox.setLayout(new GridLayout(2, 2, 10, 6));
        reqBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        reqBox.setAlignmentX(LEFT_ALIGNMENT);
        reqBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        JLabel reqLen = requisitoClave("Mínimo 12 caracteres");
        JLabel reqLetter = requisitoClave("Al menos una letra");
        JLabel reqDigit = requisitoClave("Al menos un número");
        JLabel reqMatch = requisitoClave("Las contraseñas coinciden");
        reqBox.add(reqLen);
        reqBox.add(reqLetter);
        reqBox.add(reqDigit);
        reqBox.add(reqMatch);
        form.add(reqBox);
        form.add(Box.createVerticalStrut(12));
        form.add(confirmGroup);

        JButton limpiarBtn = HotelTheme.createSecondaryButton("Limpiar");
        JButton cambiar = HotelTheme.createPrimaryButton("Guardar cambios");
        limpiarBtn.addActionListener(e -> {
            actual.setText("");
            nueva.setText("");
            confirmar.setText("");
            alertSlot.setVisible(false);
            limpiarValidacion(actualError, actual);
            limpiarValidacion(nuevaError, nueva);
            limpiarValidacion(confirmarError, confirmar);
            actualizarRequisito(reqLen, false);
            actualizarRequisito(reqLetter, false);
            actualizarRequisito(reqDigit, false);
            actualizarRequisito(reqMatch, false);
        });

        cambiar.addActionListener(e -> {
            char[] a = actual.getPassword(), n = nueva.getPassword(), c = confirmar.getPassword();
            try {
                alertSlot.setVisible(false);
                if (a.length == 0) {
                    mostrarValidacion(actualError, actual, "Ingresa la contraseña actual.", true);
                    return;
                }
                String passwordProblem = com.sistemahotelero.service.PasswordPolicy.problem(n);
                if (passwordProblem != null) {
                    mostrarValidacion(nuevaError, nueva, passwordProblem, true);
                    return;
                }
                if (java.util.Arrays.equals(a, n)) {
                    mostrarValidacion(nuevaError, nueva, "La nueva contraseña debe ser distinta de la actual.", true);
                    return;
                }
                if (!java.util.Arrays.equals(n, c)) {
                    mostrarValidacion(confirmarError, confirmar, "Las contraseñas no coinciden.", true);
                    return;
                }
                if (autenticacionService.cambiarClave(usuario.id(), a, n)) {
                    alertSlot.removeAll();
                    alertSlot.add(HotelTheme.createAlertBanner("Tu contraseña se actualizó correctamente.", "success",
                            () -> { alertSlot.setVisible(false); form.revalidate(); }), BorderLayout.CENTER);
                    alertSlot.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
                    alertSlot.setVisible(true);
                    actual.setText("");
                    nueva.setText("");
                    confirmar.setText("");
                    limpiarValidacion(actualError, actual);
                    limpiarValidacion(nuevaError, nueva);
                    limpiarValidacion(confirmarError, confirmar);
                    actualizarRequisito(reqLen, false);
                    actualizarRequisito(reqLetter, false);
                    actualizarRequisito(reqDigit, false);
                    actualizarRequisito(reqMatch, false);
                    form.revalidate();
                } else {
                    mostrarValidacion(actualError, actual, "La contraseña actual es incorrecta.", true);
                }
            } catch (Exception ex) {
                error(ex);
            } finally {
                java.util.Arrays.fill(a, '\0');
                java.util.Arrays.fill(n, '\0');
                java.util.Arrays.fill(c, '\0');
            }
        });

        Runnable updateChecklist = () -> {
            char[] n = nueva.getPassword();
            char[] c = confirmar.getPassword();
            boolean hasLen = n.length >= 12;
            boolean hasLetter = false;
            boolean hasDigit = false;
            for (char ch : n) {
                if (Character.isLetter(ch)) hasLetter = true;
                if (Character.isDigit(ch)) hasDigit = true;
            }
            boolean matches = n.length > 0 && java.util.Arrays.equals(n, c);
            actualizarRequisito(reqLen, hasLen);
            actualizarRequisito(reqLetter, hasLetter);
            actualizarRequisito(reqDigit, hasDigit);
            actualizarRequisito(reqMatch, matches);
            java.util.Arrays.fill(n, '\0');
            java.util.Arrays.fill(c, '\0');
        };

        actual.getDocument().addDocumentListener(validacionClave(alertSlot, actualError, actual, null));
        nueva.getDocument().addDocumentListener(validacionClave(alertSlot, nuevaError, nueva, () -> {
            updateChecklist.run();
            char[] value = nueva.getPassword();
            String problem = com.sistemahotelero.service.PasswordPolicy.problem(value);
            int length = value.length;
            java.util.Arrays.fill(value, '\0');
            if (length > 0 && problem != null) mostrarValidacion(nuevaError, nueva, problem, false);
            else limpiarValidacion(nuevaError, nueva);
            if (confirmar.getPassword().length > 0 && !java.util.Arrays.equals(nueva.getPassword(), confirmar.getPassword())) {
                mostrarValidacion(confirmarError, confirmar, "Las contraseñas no coinciden.", false);
            } else {
                limpiarValidacion(confirmarError, confirmar);
            }
        }));
        confirmar.getDocument().addDocumentListener(validacionClave(alertSlot, confirmarError, confirmar, () -> {
            updateChecklist.run();
            if (confirmar.getPassword().length > 0 && !java.util.Arrays.equals(nueva.getPassword(), confirmar.getPassword())) {
                mostrarValidacion(confirmarError, confirmar, "Las contraseñas no coinciden.", false);
            } else {
                limpiarValidacion(confirmarError, confirmar);
            }
        }));

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.setAlignmentX(LEFT_ALIGNMENT);
        acciones.add(limpiarBtn);
        acciones.add(cambiar);
        form.add(Box.createVerticalStrut(10));
        form.add(acciones);
        clave.add(form, BorderLayout.NORTH);

        Runnable organizarTarjetas = () -> {
            columns.removeAll();
            if (contenido.getWidth() < 960) {
                columns.setLayout(new BoxLayout(columns, BoxLayout.Y_AXIS));
                leftStack.setAlignmentX(LEFT_ALIGNMENT);
                clave.setAlignmentX(LEFT_ALIGNMENT);
                columns.add(leftStack);
                columns.add(Box.createVerticalStrut(14));
                columns.add(clave);
            } else {
                columns.setLayout(new GridBagLayout());
                GridBagConstraints gbc = new GridBagConstraints();
                gbc.gridy = 0;
                gbc.anchor = GridBagConstraints.NORTHWEST;
                gbc.fill = GridBagConstraints.HORIZONTAL;
                gbc.weightx = 0.44;
                gbc.insets = new Insets(0, 0, 0, 14);
                columns.add(leftStack, gbc);
                gbc.gridx = 1;
                gbc.weightx = 0.56;
                gbc.insets = new Insets(0, 0, 0, 0);
                columns.add(clave, gbc);
            }
            columns.revalidate();
            columns.repaint();
        };
        organizarTarjetas.run();
        columns.addComponentListener(new ComponentAdapter() {
            private boolean compact = contenido.getWidth() < 960;
            @Override public void componentResized(ComponentEvent e) {
                boolean next = columns.getWidth() < 960;
                if (next != compact) { compact = next; organizarTarjetas.run(); }
            }
        });
        page.add(columns);
        contenido.add(page, BorderLayout.NORTH);
        estilizarArbol(contenido);
        contenido.revalidate();
        contenido.repaint();
    }

    private JPanel filaCuenta(String etiqueta, String valor, boolean mono) {
        JPanel fila = new JPanel(new BorderLayout(12, 3));
        fila.setOpaque(false);
        JLabel label = HotelTheme.createLabel(etiqueta);
        label.setForeground(HotelTheme.MUTED);
        JLabel dato = new JLabel(valor == null || valor.isBlank() ? "—" : valor);
        dato.setForeground(HotelTheme.TEXT);
        dato.setFont(mono ? HotelTheme.MONO.deriveFont(Font.BOLD, 13f) : HotelTheme.BODY.deriveFont(Font.BOLD, 14f));
        fila.add(label, BorderLayout.NORTH);
        fila.add(dato, BorderLayout.CENTER);
        fila.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, HotelTheme.BORDER),
                BorderFactory.createEmptyBorder(0, 0, 8, 0)));
        return fila;
    }

    private JPanel permisoItem(String text) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        JLabel icon = new JLabel(HotelTheme.vectorIcon("check", 14, HotelTheme.SUCCESS));
        JLabel lbl = new JLabel("<html>" + text + "</html>");
        lbl.setFont(HotelTheme.BODY_SM);
        lbl.setForeground(HotelTheme.TEXT);
        row.add(icon, BorderLayout.WEST);
        row.add(lbl, BorderLayout.CENTER);
        return row;
    }

    private JPanel campoCuentaConOjo(String etiqueta, JPasswordField campo) {
        JPanel grupo = new JPanel();
        grupo.setOpaque(false);
        grupo.setLayout(new BoxLayout(grupo, BoxLayout.Y_AXIS));
        grupo.setAlignmentX(LEFT_ALIGNMENT);

        JLabel label = HotelTheme.createLabel(etiqueta);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.setOpaque(false);
        inputRow.setAlignmentX(LEFT_ALIGNMENT);
        inputRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, HotelTheme.FIELD_HEIGHT));
        inputRow.add(campo, BorderLayout.CENTER);

        JButton toggle = new JButton(HotelTheme.vectorIcon("eye", 16, HotelTheme.MUTED));
        toggle.setToolTipText("Mostrar u ocultar contraseña");
        toggle.setPreferredSize(new Dimension(36, HotelTheme.FIELD_HEIGHT));
        toggle.setBackground(HotelTheme.SURFACE);
        toggle.setBorder(new HotelTheme.RoundedBorder(HotelTheme.BORDER, HotelTheme.RADIUS_SM, 1));
        toggle.setFocusPainted(false);
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.putClientProperty("hotelsys.styled", Boolean.TRUE);
        toggle.addActionListener(e -> {
            boolean hidden = campo.getEchoChar() != (char) 0;
            campo.setEchoChar(hidden ? (char) 0 : '•');
            toggle.setIcon(HotelTheme.vectorIcon("eye", 16, hidden ? HotelTheme.PRIMARY : HotelTheme.MUTED));
        });
        inputRow.add(toggle, BorderLayout.EAST);

        grupo.add(label);
        grupo.add(inputRow);
        return grupo;
    }

    private JLabel requisitoClave(String text) {
        JLabel lbl = new JLabel(text, HotelTheme.vectorIcon("info", 13, HotelTheme.MUTED), SwingConstants.LEFT);
        lbl.setIconTextGap(6);
        lbl.setFont(HotelTheme.BODY_SM);
        lbl.setForeground(HotelTheme.MUTED);
        return lbl;
    }

    private void actualizarRequisito(JLabel lbl, boolean ok) {
        lbl.setIcon(HotelTheme.vectorIcon(ok ? "check" : "info", 13, ok ? HotelTheme.SUCCESS : HotelTheme.MUTED));
        lbl.setForeground(ok ? HotelTheme.SUCCESS_TEXT : HotelTheme.MUTED);
    }

    private JLabel labelValidacion() {
        JLabel label = new JLabel(" ");
        label.setFont(HotelTheme.LABEL_SM);
        label.setForeground(HotelTheme.MUTED);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private DocumentListener validacionClave(JPanel alertSlot, JLabel feedback, JPasswordField field, Runnable update) {
        return new DocumentListener() {
            private void changed() {
                if (alertSlot.isVisible()) alertSlot.setVisible(false);
                if (update != null) update.run();
                else limpiarValidacion(feedback, field);
            }
            @Override public void insertUpdate(DocumentEvent e) { changed(); }
            @Override public void removeUpdate(DocumentEvent e) { changed(); }
            @Override public void changedUpdate(DocumentEvent e) { changed(); }
        };
    }

    private void limpiarValidacion(JLabel feedback, JPasswordField campo) {
        feedback.setText(" ");
        feedback.setForeground(HotelTheme.MUTED);
        campo.putClientProperty("hotelsys.validationError", Boolean.FALSE);
        campo.setBorder(HotelTheme.fieldBorder(HotelTheme.BORDER));
    }

    private void mostrarValidacion(JLabel feedback, JPasswordField campo, String mensaje, boolean focus) {
        feedback.setForeground(HotelTheme.DANGER);
        feedback.setText(mensaje);
        campo.putClientProperty("hotelsys.validationError", Boolean.TRUE);
        campo.setBorder(HotelTheme.fieldBorder(HotelTheme.DANGER));
        if (focus) campo.requestFocusInWindow();
    }

    private void cargarClientes() {
        if(!authorize(RolePermissions.Module.CLIENTES,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Clientes");
        contenido.removeAll();

        JPanel pagina = new JPanel(new BorderLayout(12, 16));
        pagina.setBackground(HotelTheme.BACKGROUND);

        JPanel hero = new JPanel(new BorderLayout(12, 0));
        hero.setOpaque(false);
        JLabel d = new JLabel("Directorio de huéspedes registrados y datos de contacto.");
        d.setFont(HotelTheme.BODY);
        d.setForeground(HotelTheme.MUTED);
        hero.add(d, BorderLayout.WEST);

        JButton editar = HotelTheme.createSecondaryButton("Editar seleccionado");
        editar.setEnabled(false);
        JButton desactivar = HotelTheme.createSecondaryButton("Desactivar seleccionado");
        desactivar.setEnabled(false);
        JButton reactivar = HotelTheme.createSecondaryButton("Reactivar seleccionado");
        reactivar.setEnabled(false);
        reactivar.setVisible(false);
        JButton nuevo = HotelTheme.createPrimaryButton("+ Nuevo cliente");
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(editar);
        acciones.add(desactivar);
        acciones.add(reactivar);
        acciones.add(nuevo);
        hero.add(acciones, BorderLayout.EAST);
        pagina.add(hero, BorderLayout.NORTH);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setOpaque(false);
        JTextField query = HotelTheme.createTextField();
        query.setPreferredSize(new Dimension(280, HotelTheme.FIELD_HEIGHT));
        query.setToolTipText("Buscar por nombre, apellido o cédula");
        JButton buscar = HotelTheme.createSecondaryButton("Buscar");
        JButton refrescar = HotelTheme.createSecondaryButton("Actualizar");
        JComboBox<String> estadoFiltro = new JComboBox<>(new String[]{"Activos", "Desactivados"});
        searchBar.add(new JLabel(HotelTheme.vectorIcon("search", 16, HotelTheme.MUTED)));
        searchBar.add(query);
        searchBar.add(buscar);
        searchBar.add(refrescar);
        searchBar.add(new JLabel("Mostrar:"));
        searchBar.add(estadoFiltro);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Nombre", "Apellido", "Cédula", "Nacionalidad", "Teléfono", "Correo"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        HotelTheme.styleTable(table);
        JScrollPane tableScroll = HotelTheme.createTableScroll(table);

        JPanel tableCard = HotelTheme.createCard("Directorio de huéspedes", "Doble clic en una fila para editar", searchBar);
        tableCard.add(tableScroll, BorderLayout.CENTER);
        pagina.add(tableCard, BorderLayout.CENTER);

        Runnable reload = () -> {
            try {
                model.setRowCount(0);
                boolean activos = estadoFiltro.getSelectedIndex() == 0;
                for (Cliente c : clienteDao.buscar(query.getText(), activos)) {
                    model.addRow(new Object[]{c.id(), c.nombre(), c.apellido(), c.documento(), c.nacionalidad(), c.telefono(), c.correo()});
                }
                actualizarEstadoVacio(table, tableScroll,
                        query.getText().isBlank()
                                ? (activos ? "Todavía no hay clientes activos." : "No hay clientes desactivados.")
                                : "No encontramos clientes con ese criterio.");
            } catch (Exception e) { error(e); }
        };

        query.addActionListener(e -> reload.run());
        buscar.addActionListener(e -> reload.run());
        refrescar.addActionListener(e -> reload.run());
        estadoFiltro.addActionListener(e -> {
            boolean activos = estadoFiltro.getSelectedIndex() == 0;
            editar.setVisible(activos);
            desactivar.setVisible(activos);
            reactivar.setVisible(!activos);
            editar.setEnabled(false);
            desactivar.setEnabled(false);
            reactivar.setEnabled(false);
            reload.run();
            acciones.revalidate();
            acciones.repaint();
        });
        nuevo.addActionListener(e -> formularioCliente(null, reload));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean seleccionado = table.getSelectedRow() >= 0;
                boolean activos = estadoFiltro.getSelectedIndex() == 0;
                editar.setEnabled(seleccionado && activos);
                desactivar.setEnabled(seleccionado && activos);
                reactivar.setEnabled(seleccionado && !activos);
            }
        });
        editar.addActionListener(e -> {
            try {
                int row = table.getSelectedRow();
                if (row < 0) return;
                int id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).intValue();
                Cliente c = clienteDao.buscar("").stream().filter(x -> x.id() == id).findFirst().orElse(null);
                if (c != null) formularioCliente(c, reload);
            } catch (Exception ex) { error(ex); }
        });
        desactivar.addActionListener(e -> {
            if (!authorize(RolePermissions.Module.CLIENTES, RolePermissions.Action.EDIT)) return;
            try {
                int row = table.getSelectedRow();
                if (row < 0) return;
                int id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).intValue();
                String nombre = model.getValueAt(table.convertRowIndexToModel(row), 1) + " "
                        + model.getValueAt(table.convertRowIndexToModel(row), 2);
                int confirmacion = JOptionPane.showConfirmDialog(this,
                        "¿Deseas desactivar a " + nombre.trim() + "? El registro y su historial se conservarán.",
                        "Confirmar desactivación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (confirmacion != JOptionPane.YES_OPTION) return;
                clienteDao.desactivar(id);
                reload.run();
                JOptionPane.showMessageDialog(this, "Cliente desactivado. Ya no aparecerá en las listas de clientes activos.",
                        "Cliente desactivado", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) { error(ex); }
        });
        reactivar.addActionListener(e -> {
            if (!authorize(RolePermissions.Module.CLIENTES, RolePermissions.Action.EDIT)) return;
            try {
                int row = table.getSelectedRow();
                if (row < 0) return;
                int modelRow = table.convertRowIndexToModel(row);
                int id = ((Number) model.getValueAt(modelRow, 0)).intValue();
                String nombre = model.getValueAt(modelRow, 1) + " " + model.getValueAt(modelRow, 2);
                int confirmacion = JOptionPane.showConfirmDialog(this,
                        "¿Deseas reactivar a " + nombre.trim() + "? Volverá a aparecer en las listas de clientes activos.",
                        "Confirmar reactivación", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (confirmacion != JOptionPane.YES_OPTION) return;
                clienteDao.reactivar(id);
                estadoFiltro.setSelectedIndex(0);
                reload.run();
                JOptionPane.showMessageDialog(this, "Cliente reactivado correctamente.",
                        "Cliente reactivado", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) { error(ex); }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) editar.doClick();
            }
        });

        contenido.add(pagina);
        estilizarArbol(contenido);
        contenido.revalidate();
        contenido.repaint();
        reload.run();
    }

    private void formularioCliente(Cliente actual, Runnable recargar) {
        if(!authorize(RolePermissions.Module.CLIENTES,actual==null?RolePermissions.Action.CREATE:RolePermissions.Action.EDIT))return;
        JTextField nombre = crearCampoCliente(actual == null ? "" : actual.nombre(), 50, "[\\p{L} '-]*");
        JTextField apellido = crearCampoCliente(actual == null ? "" : actual.apellido(), 50, "[\\p{L} '-]*");
        JTextField doc = crearCampoCliente(actual == null ? "" : actual.documento(), 14, "[0-9-]*");
        doc.putClientProperty("hotelsys.originalDocument", actual == null ? null : actual.documento());
        JTextField nac = crearCampoCliente(actual == null ? "" : nullToEmpty(actual.nacionalidad()), 60, ".*");
        JTextField tel = crearCampoCliente(actual == null ? "" : nullToEmpty(actual.telefono()), 20, "\\+?[0-9 -]*");
        JTextField correo = crearCampoCliente(actual == null ? "" : nullToEmpty(actual.correo()), 120, "[^\\s]*");
        JTextField direccion = crearCampoCliente(actual == null ? "" : nullToEmpty(actual.direccion()), 180, ".*");

        Map<JTextField, JLabel> feedback = new LinkedHashMap<>();
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setBackground(HotelTheme.SURFACE);
        fields.setBorder(BorderFactory.createEmptyBorder(18, 22, 12, 22));
        GridBagConstraints cell = new GridBagConstraints();
        cell.insets = new Insets(0, 0, 12, 14);
        cell.anchor = GridBagConstraints.NORTHWEST;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.weightx = 1;
        cell.gridx = 0;
        cell.gridy = 0;
        fields.add(grupoCampoCliente("Nombre *", nombre, "Solo letras, espacios, guion y apóstrofe. 2–50 caracteres.", feedback), cell);
        cell.gridx = 1;
        cell.insets = new Insets(0, 0, 12, 0);
        fields.add(grupoCampoCliente("Apellido *", apellido, "Solo letras, espacios, guion y apóstrofe. 2–50 caracteres.", feedback), cell);
        cell.gridy++;
        cell.gridx = 0;
        cell.insets = new Insets(0, 0, 12, 14);
        fields.add(grupoCampoCliente("Cédula *", doc, "7–12 dígitos; admite guiones en formato panameño.", feedback), cell);
        cell.gridx = 1;
        cell.insets = new Insets(0, 0, 12, 0);
        fields.add(grupoCampoCliente("Teléfono", tel, "Opcional · 7–15 dígitos; + inicial permitido.", feedback), cell);
        cell.gridy++;
        cell.gridx = 0;
        cell.gridwidth = 2;
        cell.insets = new Insets(0, 0, 12, 0);
        fields.add(grupoCampoCliente("Correo electrónico", correo, "Opcional · formato usuario@dominio.ext.", feedback), cell);
        cell.gridy++;
        cell.gridwidth = 1;
        cell.gridx = 0;
        cell.insets = new Insets(0, 0, 12, 14);
        fields.add(grupoCampoCliente("Nacionalidad", nac, "Opcional · máximo 60 caracteres.", feedback), cell);
        cell.gridx = 1;
        cell.insets = new Insets(0, 0, 12, 0);
        fields.add(grupoCampoCliente("Dirección", direccion, "Opcional · máximo 180 caracteres.", feedback), cell);

        JDialog dialog = new JDialog(this, actual == null ? "Nuevo cliente" : "Editar cliente", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout(0, 0));
        dialog.getContentPane().setBackground(HotelTheme.SURFACE);

        JPanel heading = new JPanel(new BorderLayout(4, 4));
        heading.setBackground(HotelTheme.SURFACE);
        heading.setBorder(BorderFactory.createEmptyBorder(18, 22, 12, 22));
        JLabel title = new JLabel(actual == null ? "Registrar huésped" : "Editar huésped");
        title.setFont(HotelTheme.HEADLINE);
        title.setForeground(HotelTheme.TEXT);
        JLabel subtitle = new JLabel("Completa los datos para mantener actualizado el directorio.");
        subtitle.setFont(HotelTheme.BODY_SM);
        subtitle.setForeground(HotelTheme.MUTED);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);
        dialog.add(heading, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(fields);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, HotelTheme.BORDER));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        dialog.add(scroll, BorderLayout.CENTER);

        JButton cancel = HotelTheme.createSecondaryButton("Cancelar");
        JButton save = HotelTheme.createPrimaryButton("Guardar cliente");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setBackground(HotelTheme.SURFACE);
        actions.setBorder(BorderFactory.createEmptyBorder(14, 22, 16, 22));
        actions.add(cancel);
        actions.add(save);
        dialog.add(actions, BorderLayout.SOUTH);

        for (JTextField field : feedback.keySet()) {
            field.getDocument().addDocumentListener(new DocumentListener() {
                private void update() {
                    JLabel label = feedback.get(field);
                    String message = validacionCliente(field, nombre, apellido, doc, tel, correo);
                    label.setText(message.isEmpty() ? " " : message);
                    label.setForeground(message.isEmpty() ? HotelTheme.MUTED : HotelTheme.DANGER);
                    actualizarBordeCliente(field, label);
                }
                @Override public void insertUpdate(DocumentEvent e) { update(); }
                @Override public void removeUpdate(DocumentEvent e) { update(); }
                @Override public void changedUpdate(DocumentEvent e) { update(); }
            });
        }
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            JTextField firstInvalid = null;
            for (Map.Entry<JTextField, JLabel> entry : feedback.entrySet()) {
                String message = validacionCliente(entry.getKey(), nombre, apellido, doc, tel, correo);
                entry.getValue().setText(message.isEmpty() ? " " : message);
                entry.getValue().setForeground(HotelTheme.DANGER);
                actualizarBordeCliente(entry.getKey(), entry.getValue());
                if (firstInvalid == null && !message.isEmpty()) firstInvalid = entry.getKey();
            }
            if (firstInvalid != null) { firstInvalid.requestFocusInWindow(); return; }
            try {
                String documento = doc.getText().trim();
                boolean duplicado = clienteDao.buscar(documento).stream()
                        .anyMatch(c -> c.documento().equalsIgnoreCase(documento) && (actual == null || c.id() != actual.id()));
                if (duplicado) {
                    JLabel message = feedback.get(doc);
                    message.setText("Esta cédula ya está registrada.");
                    message.setForeground(HotelTheme.DANGER);
                    actualizarBordeCliente(doc, message);
                    doc.requestFocusInWindow();
                    return;
                }
                clienteDao.guardar(new Cliente(actual == null ? 0 : actual.id(), nombre.getText().trim(), apellido.getText().trim(),
                        documento, nac.getText().trim(), tel.getText().trim(), correo.getText().trim(), direccion.getText().trim()));
                dialog.dispose();
                recargar.run();
            } catch (Exception ex) { error(ex); }
        });

        dialog.getRootPane().setDefaultButton(save);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int dialogWidth = Math.min(680, Math.max(540, screen.width - 80));
        int dialogHeight = Math.min(660, Math.max(400, screen.height - 100));
        dialog.setMinimumSize(new Dimension(Math.min(620, dialogWidth), Math.min(400, dialogHeight)));
        dialog.setSize(dialogWidth, dialogHeight);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JTextField crearCampoCliente(String value, int maxLength, String allowedPattern) {
        JTextField field = new JTextField(value);
        InputFilters.install(field, allowedPattern, maxLength);
        field.setFont(HotelTheme.BODY);
        field.setForeground(HotelTheme.TEXT);
        field.setBackground(HotelTheme.SURFACE);
        field.setCaretColor(HotelTheme.PRIMARY);
        field.setPreferredSize(new Dimension(260, HotelTheme.FIELD_HEIGHT));
        field.setMinimumSize(new Dimension(HotelTheme.FIELD_MIN_WIDTH, HotelTheme.FIELD_HEIGHT));
        field.setBorder(HotelTheme.fieldBorder(HotelTheme.BORDER));
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { actualizarBordeCliente(field, clienteFeedback.get(field)); }
            @Override public void focusLost(FocusEvent e) { actualizarBordeCliente(field, clienteFeedback.get(field)); }
        });
        return field;
    }

    private JPanel grupoCampoCliente(String title, JTextField field, String hint, Map<JTextField, JLabel> feedback) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        JLabel label = HotelTheme.createLabel(title);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 1, 5, 0));
        JLabel message = new JLabel(" ");
        message.setFont(HotelTheme.LABEL_SM);
        message.setForeground(HotelTheme.MUTED);
        message.setAlignmentX(LEFT_ALIGNMENT);
        JLabel helper = new JLabel(hint.startsWith("Solo letras")
                ? "<html>Solo letras, espacios, guion y apóstrofe.<br>Longitud: 2–50 caracteres.</html>" : hint);
        helper.setFont(HotelTheme.BODY_SM.deriveFont(11f));
        helper.setForeground(HotelTheme.MUTED);
        helper.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);
        feedback.put(field, message);
        clienteFeedback.put(field, message);
        group.add(label);
        group.add(field);
        group.add(message);
        group.add(helper);
        group.setMinimumSize(new Dimension(190, 100));
        group.setPreferredSize(new Dimension(280, 100));
        return group;
    }

    private String validacionCliente(JTextField field, JTextField nombre, JTextField apellido, JTextField doc, JTextField telefono, JTextField correo) {
        String value = field.getText().trim();
        if (field == nombre || field == apellido) {
            if (value.isEmpty()) return "Este campo es obligatorio.";
            if (!value.matches("[\\p{L} '-]{2,50}")) return "Ingresa de 2 a 50 letras.";
        } else if (field == doc) {
            if (value.isEmpty()) return "La cédula es obligatoria.";
            String original = (String) doc.getClientProperty("hotelsys.originalDocument");
            int digits = value.replaceAll("\\D", "").length();
            boolean panama = value.matches("(?:[0-9]{7,12}|[0-9]{1,2}-[0-9]{2,4}-[0-9]{3,4})");
            if (!panama && !value.equals(original)) return "Ingresa de 7 a 12 dígitos; acepta guiones en formato panameño.";
            if (digits < 7 || digits > 12) return "La cédula debe tener de 7 a 12 dígitos.";
        } else if (field == telefono && !value.isEmpty()) {
            if (!value.matches("\\+?[0-9][0-9 -]*") || value.replaceAll("\\D", "").length() < 7 || value.replaceAll("\\D", "").length() > 15) {
                return "Usa de 7 a 15 dígitos.";
            }
        } else if (field == correo && !value.isEmpty() && !value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "Ingresa un correo válido.";
        }
        return "";
    }

    private void actualizarBordeCliente(JTextField field, JLabel feedback) {
        boolean focused = field.hasFocus();
        boolean hasError = feedback != null && !feedback.getText().isBlank() && !feedback.getText().equals(" ");
        Color color = hasError ? HotelTheme.DANGER : focused ? HotelTheme.PRIMARY : HotelTheme.BORDER;
        field.setBorder(HotelTheme.fieldBorder(color));
    }

    private void cargarHabitaciones() {
        if(!authorize(RolePermissions.Module.HABITACIONES,RolePermissions.Action.VIEW))return;
        tituloPagina.setText("Habitaciones");
        contenido.removeAll();

        JPanel page = new JPanel(new BorderLayout(12, 16));
        page.setBackground(HotelTheme.BACKGROUND);

        JPanel hero = new JPanel(new BorderLayout(12, 0));
        hero.setOpaque(false);
        JLabel d = new JLabel("Estado actual del inventario; la disponibilidad por fechas se consulta en Disponibilidad.");
        d.setFont(HotelTheme.BODY);
        d.setForeground(HotelTheme.MUTED);
        hero.add(d, BorderLayout.WEST);

        JButton editar = HotelTheme.createSecondaryButton("Editar");
        editar.setEnabled(false);
        JButton eliminar = HotelTheme.createDangerButton("Eliminar");
        eliminar.setToolTipText("Eliminar habitación seleccionada");
        eliminar.setEnabled(false);
        JButton nuevo = HotelTheme.createPrimaryButton("+ Nueva habitación");
        JPanel roomAction = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        roomAction.setOpaque(false);
        roomAction.add(editar);
        if (usuario.tieneRol("Administrador")) roomAction.add(eliminar);
        roomAction.add(nuevo);
        hero.add(roomAction, BorderLayout.EAST);
        page.add(hero, BorderLayout.NORTH);

        JPanel bodyStack = new JPanel(new BorderLayout(0, 12));
        bodyStack.setOpaque(false);
        JPanel alertSlot = new JPanel(new BorderLayout());
        alertSlot.setOpaque(false);
        alertSlot.setVisible(false);
        bodyStack.add(alertSlot, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "N.º", "Tipo", "Capacidad", "Tarifa / noche", "Estado", "Descripción"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        HotelTheme.styleTable(table);
        JScrollPane tableScroll = HotelTheme.createTableScroll(table);

        JPanel card = HotelTheme.createCard("Inventario de habitaciones", "Seleccione una habitación para editar o eliminar", null);
        card.add(tableScroll, BorderLayout.CENTER);
        bodyStack.add(card, BorderLayout.CENTER);
        page.add(bodyStack, BorderLayout.CENTER);

        Runnable reload = () -> {
            try {
                model.setRowCount(0);
                for (Habitacion h : habitacionDao.listar()) {
                    model.addRow(new Object[]{h.id(), h.numero(), h.tipo(), h.capacidad(), MONEY.format(h.precio()), h.estado(), h.descripcion()});
                }
                actualizarEstadoVacio(table, tableScroll, "Aún no hay habitaciones en el inventario.");
            } catch (Exception e) { error(e); }
        };

        nuevo.addActionListener(e -> formularioHabitacion(null, reload));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selected = table.getSelectedRow() >= 0;
                editar.setEnabled(selected);
                eliminar.setEnabled(selected && usuario.tieneRol("Administrador"));
            }
        });
        editar.addActionListener(e -> {
            try {
                int row = table.getSelectedRow();
                if (row < 0) return;
                int id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).intValue();
                Habitacion h = habitacionDao.listar().stream().filter(x -> x.id() == id).findFirst().orElse(null);
                if (h != null) formularioHabitacion(h, reload);
            } catch (Exception ex) { error(ex); }
        });
        eliminar.addActionListener(e -> {
            try {
                if(!authorize(RolePermissions.Module.HABITACIONES,RolePermissions.Action.DELETE))return;
                int row = table.getSelectedRow();
                if (row < 0) return;
                int modelRow = table.convertRowIndexToModel(row);
                int id = ((Number) model.getValueAt(modelRow, 0)).intValue();
                String numero = String.valueOf(model.getValueAt(modelRow, 1));
                int choice = JOptionPane.showConfirmDialog(this,
                        "¿Eliminar la habitación " + numero + "? Esta acción solo se permite si no tiene reservas vinculadas.",
                        "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) return;
                habitacionDao.eliminar(id);
                reload.run();
                alertSlot.removeAll();
                alertSlot.add(HotelTheme.createAlertBanner("La habitación " + numero + " fue eliminada.", "success",
                        () -> { alertSlot.setVisible(false); bodyStack.revalidate(); }), BorderLayout.CENTER);
                alertSlot.setVisible(true);
                bodyStack.revalidate();
            } catch (Exception ex) {
                alertSlot.removeAll();
                alertSlot.add(HotelTheme.createAlertBanner(UiMessages.forProblem(ex), "error",
                        () -> { alertSlot.setVisible(false); bodyStack.revalidate(); }), BorderLayout.CENTER);
                alertSlot.setVisible(true);
                bodyStack.revalidate();
            }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) editar.doClick();
            }
        });

        contenido.add(page);
        estilizarArbol(contenido);
        contenido.revalidate();
        contenido.repaint();
        reload.run();
    }

    private void formularioHabitacion(Habitacion actual, Runnable recargar) {
        if(!authorize(RolePermissions.Module.HABITACIONES,actual==null?RolePermissions.Action.CREATE:RolePermissions.Action.EDIT))return;
        try {
            List<HabitacionDao.Opcion> tipos = habitacionDao.tipos(), estados = habitacionDao.estados();
            JComboBox<HabitacionDao.Opcion> tipo = new JComboBox<>(tipos.toArray(HabitacionDao.Opcion[]::new));
            JComboBox<HabitacionDao.Opcion> estado = new JComboBox<>(estados.toArray(HabitacionDao.Opcion[]::new));
            seleccionar(tipo, actual == null ? 0 : actual.tipoId());
            seleccionar(estado, actual == null ? 0 : actual.estadoId());
            JTextField numero = new JTextField(actual == null ? "" : actual.numero());
            JTextField capacidad = new JTextField(actual == null ? "1" : String.valueOf(actual.capacidad()));
            JTextField precio = new JTextField(actual == null ? "0.00" : actual.precio().toPlainString());
            JTextArea desc = new JTextArea(actual == null ? "" : nullToEmpty(actual.descripcion()), 3, 25);

            JPanel form = crearFormulario(new Object[][]{
                    {"Número", numero}, {"Tipo", tipo}, {"Capacidad", capacidad},
                    {"Precio por noche", precio}, {"Estado", estado}, {"Descripción", desc}
            });
            estilizarArbol(form);
            FormValidation validation = FormValidation.attach(form);

            JDialog dialog = new JDialog(this, actual == null ? "Nueva habitación" : "Editar habitación", true);
            dialog.setLayout(new BorderLayout(10, 10));
            dialog.getContentPane().setBackground(HotelTheme.SURFACE);

            JScrollPane scroll = crearVistaFormulario(form);
            scroll.setPreferredSize(new Dimension(680, Math.min(470, Math.max(320, form.getPreferredSize().height))));
            dialog.add(scroll, BorderLayout.CENTER);

            JButton cancel = HotelTheme.createSecondaryButton("Cancelar");
            JButton save = HotelTheme.createPrimaryButton("Guardar habitación");
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            actions.setBackground(HotelTheme.SURFACE);
            actions.setBorder(BorderFactory.createEmptyBorder(0, 18, 16, 18));
            actions.add(cancel);
            actions.add(save);
            dialog.add(actions, BorderLayout.SOUTH);

            cancel.addActionListener(e -> dialog.dispose());
            save.addActionListener(e -> {
                if (!validation.validateVisible()) return;
                try {
                    String n = numero.getText().trim();
                    int cap = Integer.parseInt(capacidad.getText().trim());
                    BigDecimal price = new BigDecimal(precio.getText().trim());
                    boolean duplicate = habitacionDao.listar().stream()
                            .anyMatch(h -> h.numero().equalsIgnoreCase(n) && (actual == null || h.id() != actual.id()));
                    if (duplicate) {
                        validation.showBusinessError("Ya existe una habitación con ese número.");
                        numero.requestFocusInWindow();
                        return;
                    }
                    HabitacionDao.Opcion ti = (HabitacionDao.Opcion) tipo.getSelectedItem();
                    HabitacionDao.Opcion es = (HabitacionDao.Opcion) estado.getSelectedItem();
                    habitacionDao.guardar(new Habitacion(actual == null ? 0 : actual.id(), n, ti.id(), ti.nombre(), cap, price, es.id(), es.nombre(), desc.getText().trim()));
                    dialog.dispose();
                    recargar.run();
                } catch (Exception ex) {
                    if (ex instanceof IllegalArgumentException) validation.showBusinessError(ex.getMessage());
                    else error(ex);
                }
            });

            dialog.getRootPane().setDefaultButton(save);
            dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            int width = Math.min(740, Math.max(540, screen.width - 60));
            int height = Math.min(620, Math.max(380, screen.height - 100));
            dialog.setMinimumSize(new Dimension(Math.min(540, width), Math.min(380, height)));
            dialog.setSize(width, height);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        } catch (Exception e) { error(e); }
    }

    private JPanel crearFormulario(Object[][] campos) {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(HotelTheme.SURFACE);
        formulario.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        constraints.insets = new Insets(0, 0, 12, 12);
        int column = 0, row = 0;
        for (Object[] campo : campos) {
            String title = (String) campo[0];
            JPanel grupo = new JPanel();
            grupo.setOpaque(false);
            grupo.setLayout(new BoxLayout(grupo, BoxLayout.Y_AXIS));
            boolean required = title.equals("Número") || title.equals("Tipo") || title.equals("Capacidad")
                    || title.equals("Precio por noche") || title.equals("Estado");
            JLabel etiqueta = HotelTheme.createLabel(title + (required ? " *" : ""));
            etiqueta.setAlignmentX(LEFT_ALIGNMENT);
            etiqueta.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
            Component control = (Component) campo[1];
            JLabel feedback = new JLabel(" ");
            feedback.setAlignmentX(LEFT_ALIGNMENT);
            feedback.setFont(HotelTheme.LABEL_SM);
            if (control instanceof JTextField field) {
                String pattern = title.equals("Número") || title.equals("Capacidad") ? "[0-9]*"
                        : title.startsWith("Precio") ? "\\d*(?:\\.\\d{0,2})?" : "(?s).*";
                int max = title.equals("Número") ? 10 : title.equals("Capacidad") ? 2 : title.startsWith("Precio") ? 12 : 255;
                InputFilters.install(field, pattern, max);
            }
            if (control instanceof JTextArea area) {
                area.setLineWrap(true);
                area.setWrapStyleWord(true);
                area.setFont(HotelTheme.BODY);
                area.setBorder(BorderFactory.createCompoundBorder(
                        new HotelTheme.RoundedBorder(HotelTheme.BORDER, HotelTheme.RADIUS_SM, 1),
                        BorderFactory.createEmptyBorder(7, 9, 7, 9)));
                InputFilters.install(area, "(?s).*", 255);
            }
            if (control instanceof javax.swing.JComponent jc) {
                jc.setAlignmentX(LEFT_ALIGNMENT);
                jc.putClientProperty("hotelsys.fieldLabel", title);
                jc.putClientProperty("hotelsys.fieldFeedback", feedback);
                if (!(control instanceof JTextArea)) {
                    jc.setMinimumSize(new Dimension(HotelTheme.FIELD_MIN_WIDTH, HotelTheme.FIELD_HEIGHT));
                    jc.setMaximumSize(new Dimension(Integer.MAX_VALUE, HotelTheme.FIELD_HEIGHT));
                }
            }
            grupo.add(etiqueta);
            if (control instanceof JTextArea area) {
                JScrollPane areaScroll = new JScrollPane(area);
                areaScroll.setAlignmentX(LEFT_ALIGNMENT);
                areaScroll.setPreferredSize(new Dimension(620, 100));
                areaScroll.setMinimumSize(new Dimension(220, 100));
                grupo.add(areaScroll);
            } else {
                grupo.add(control);
            }
            grupo.add(feedback);
            grupo.setAlignmentX(LEFT_ALIGNMENT);
            int groupHeight = control instanceof JTextArea ? 144 : 78;
            grupo.setMinimumSize(new Dimension(220, groupHeight));
            grupo.setPreferredSize(new Dimension(320, groupHeight));
            boolean wide = title.equals("Descripción");
            if (wide && column == 1) { column = 0; row++; }
            constraints.gridx = wide ? 0 : column;
            constraints.gridy = row;
            constraints.gridwidth = wide ? 2 : 1;
            formulario.add(grupo, constraints);
            if (wide) { column = 0; row++; }
            else if (++column >= 2) { column = 0; row++; }
        }
        int rowsUsed = row + (column > 0 ? 1 : 0);
        formulario.setPreferredSize(new Dimension(680, Math.max(180, rowsUsed * 90 + 28)));
        return formulario;
    }

    private JScrollPane crearVistaFormulario(JPanel formulario) {
        JScrollPane scroll = new JScrollPane(formulario, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(480, Math.min(420, formulario.getPreferredSize().height + 4)));
        return scroll;
    }

    private void seleccionar(JComboBox<HabitacionDao.Opcion> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id() == id) { combo.setSelectedIndex(i); return; }
        }
    }

    private String nullToEmpty(String value) { return value == null ? "" : value; }

    private void estilizarArbol(Container parent) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton button) {
                if (Boolean.TRUE.equals(button.getClientProperty("hotelsys.sidebarButton"))) {
                    actualizarEstiloNavegacion(button);
                } else if (!Boolean.TRUE.equals(button.getClientProperty("hotelsys.styled"))) {
                    HotelTheme.styleButton(button,
                            Boolean.TRUE.equals(button.getClientProperty("hotelsys.primaryButton")),
                            Boolean.TRUE.equals(button.getClientProperty("hotelsys.dangerButton")));
                }
            } else if (component instanceof JTextField field) {
                if (!Boolean.TRUE.equals(field.getClientProperty("hotelsys.styled"))) {
                    HotelTheme.styleField(field);
                }
            } else if (component instanceof JComboBox<?> combo) {
                combo.setFont(HotelTheme.BODY);
                combo.setBackground(HotelTheme.SURFACE);
                combo.setPreferredSize(new Dimension(Math.max(HotelTheme.FIELD_MIN_WIDTH, combo.getPreferredSize().width), HotelTheme.FIELD_HEIGHT));
                combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, HotelTheme.FIELD_HEIGHT));
            } else if (component instanceof javax.swing.JSpinner spinner) {
                spinner.setFont(HotelTheme.BODY);
                spinner.setPreferredSize(new Dimension(Math.max(HotelTheme.FIELD_SHORT_WIDTH, spinner.getPreferredSize().width), HotelTheme.FIELD_HEIGHT));
            } else if (component instanceof JTable table) {
                HotelTheme.styleTable(table);
            }
            if (component instanceof Container child) estilizarArbol(child);
        }
    }

    private void error(Exception e) {
        LOGGER.log(Level.WARNING, "No se pudo completar una acción de la interfaz", e);
        JOptionPane.showMessageDialog(this,
                HotelTheme.createAlertBanner(UiMessages.forProblem(e), "error", null),
                "HotelSys · Aviso", JOptionPane.PLAIN_MESSAGE);
    }

    private void ocuparAlturaDeFilas(JTable tabla, JScrollPane scroll, JPanel tarjeta) {
        int filasVisibles = Math.max(2, Math.min(8, tabla.getRowCount()));
        int altoTabla = tabla.getTableHeader().getPreferredSize().height + filasVisibles * tabla.getRowHeight() + 8;
        int ancho = Math.max(460, Math.min(900, contenido.getWidth() - 60));
        tabla.setPreferredScrollableViewportSize(new Dimension(ancho, altoTabla));
        scroll.setPreferredSize(new Dimension(ancho, altoTabla + 2));
        int altoTarjeta = altoTabla + 76;
        tarjeta.setPreferredSize(new Dimension(ancho, altoTarjeta));
    }

    private void actualizarEstadoVacio(JTable tabla, JScrollPane scroll, String mensaje) {
        if (tabla.getRowCount() > 0) { scroll.setViewportView(tabla); return; }
        JPanel empty = new JPanel(new BorderLayout());
        empty.setBackground(HotelTheme.SURFACE);
        empty.setBorder(BorderFactory.createEmptyBorder(28, 12, 28, 12));
        JLabel texto = new JLabel(mensaje, SwingConstants.CENTER);
        texto.setForeground(HotelTheme.MUTED);
        texto.setFont(HotelTheme.BODY);
        empty.add(texto, BorderLayout.CENTER);
        scroll.setViewportView(empty);
    }

    private boolean authorize(RolePermissions.Module module, RolePermissions.Action action) {
        if (RolePermissions.canPerform(usuario, module, action)) return true;
        JOptionPane.showMessageDialog(this, "Tu rol no tiene permiso para esta operación.", "Acceso denegado", JOptionPane.WARNING_MESSAGE);
        return false;
    }

    private void cerrarSesion() {
        dispose();
        new LoginFrame().setVisible(true);
    }
}
