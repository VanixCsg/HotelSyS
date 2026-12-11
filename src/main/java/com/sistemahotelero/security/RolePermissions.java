package com.sistemahotelero.security;

import com.sistemahotelero.model.Usuario;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Matriz centralizada de permisos por rol (denegación por defecto).
 * Protege tanto la visibilidad en la interfaz como la ejecución en servicios y paneles.
 */
public final class RolePermissions {

    public enum Module {
        DASHBOARD,
        RESERVAS,
        DISPONIBILIDAD,
        CHECK_IN,
        CHECK_OUT,
        PAGOS,
        CLIENTES,
        HABITACIONES,
        TIPOS_HABITACION,
        SERVICIOS,
        ESTADOS_SISTEMA,
        CONTROL_LIMPIEZA,
        REPORTES,
        AUDITORIA,
        USUARIOS,
        CUENTAS_PAGOS,
        REGLAS_HOTEL,
        MI_CUENTA,
        MIS_RESERVAS,
        MIS_PAGOS,
        MANTENIMIENTO
    }

    public enum Action {
        VIEW,
        CREATE,
        EDIT,
        DELETE,
        EXPORT,
        UPDATE_CLEANING_STATUS
    }

    private static final Map<String, Map<Module, Set<Action>>> MATRIX = new HashMap<>();

    static {
        // Administrador: acceso operativo y administrativo completo
        Map<Module, Set<Action>> admin = new EnumMap<>(Module.class);
        for (Module m : Module.values()) {
            admin.put(m, EnumSet.allOf(Action.class));
        }
        MATRIX.put("ADMINISTRADOR", admin);

        // Supervisor: consulta para supervisar; no modifica operaciones ni catálogos
        Map<Module, Set<Action>> sup = new EnumMap<>(Module.class);
        sup.put(Module.DASHBOARD, EnumSet.of(Action.VIEW));
        sup.put(Module.REPORTES, EnumSet.of(Action.VIEW, Action.EXPORT));
        sup.put(Module.AUDITORIA, EnumSet.of(Action.VIEW, Action.EXPORT));
        sup.put(Module.REGLAS_HOTEL, EnumSet.of(Action.VIEW));
        sup.put(Module.MANTENIMIENTO, EnumSet.of(Action.VIEW));
        sup.put(Module.MI_CUENTA, EnumSet.of(Action.VIEW, Action.EDIT));
        MATRIX.put("SUPERVISOR", sup);

        // Recepcionista: operación + catálogos; no administra usuarios ni configuración financiera
        Map<Module, Set<Action>> rec = new EnumMap<>(Module.class);
        Set<Action> crud = EnumSet.of(Action.VIEW, Action.CREATE, Action.EDIT, Action.DELETE);
        rec.put(Module.DASHBOARD, EnumSet.of(Action.VIEW));
        rec.put(Module.RESERVAS, crud);
        rec.put(Module.DISPONIBILIDAD, EnumSet.of(Action.VIEW));
        rec.put(Module.CHECK_IN, EnumSet.of(Action.VIEW, Action.CREATE, Action.EDIT));
        rec.put(Module.CHECK_OUT, EnumSet.of(Action.VIEW, Action.CREATE, Action.EDIT));
        rec.put(Module.PAGOS, EnumSet.of(Action.VIEW, Action.CREATE));
        rec.put(Module.CLIENTES, EnumSet.of(Action.VIEW, Action.CREATE, Action.EDIT));
        rec.put(Module.HABITACIONES, crud);
        rec.put(Module.TIPOS_HABITACION, crud);
        rec.put(Module.SERVICIOS, crud);
        rec.put(Module.ESTADOS_SISTEMA, EnumSet.of(Action.VIEW));
        rec.put(Module.MANTENIMIENTO, EnumSet.of(Action.VIEW, Action.CREATE));
        rec.put(Module.REGLAS_HOTEL, EnumSet.of(Action.VIEW));
        rec.put(Module.MI_CUENTA, EnumSet.of(Action.VIEW, Action.EDIT));
        MATRIX.put("RECEPCIONISTA", rec);

        // Consultor: solo lectura
        Map<Module, Set<Action>> con = new EnumMap<>(Module.class);
        con.put(Module.DASHBOARD, EnumSet.of(Action.VIEW));
        con.put(Module.DISPONIBILIDAD, EnumSet.of(Action.VIEW));
        con.put(Module.REPORTES, EnumSet.of(Action.VIEW, Action.EXPORT));
        con.put(Module.AUDITORIA, EnumSet.of(Action.VIEW, Action.EXPORT));
        con.put(Module.REGLAS_HOTEL, EnumSet.of(Action.VIEW));
        con.put(Module.MI_CUENTA, EnumSet.of(Action.VIEW, Action.EDIT));
        MATRIX.put("CONSULTOR", con);

        // Cajero: pagos, cuentas y reportes; no altera reservas, habitaciones ni usuarios
        Map<Module, Set<Action>> caj = new EnumMap<>(Module.class);
        caj.put(Module.DASHBOARD, EnumSet.of(Action.VIEW));
        caj.put(Module.PAGOS, EnumSet.of(Action.VIEW, Action.CREATE));
        caj.put(Module.CUENTAS_PAGOS, EnumSet.of(Action.VIEW, Action.CREATE, Action.EDIT));
        caj.put(Module.REPORTES, EnumSet.of(Action.VIEW, Action.EXPORT));
        caj.put(Module.AUDITORIA, EnumSet.of(Action.VIEW));
        caj.put(Module.REGLAS_HOTEL, EnumSet.of(Action.VIEW));
        caj.put(Module.MI_CUENTA, EnumSet.of(Action.VIEW, Action.EDIT));
        MATRIX.put("CAJERO", caj);

        // Limpieza: solo estado operativo de limpieza
        Map<Module, Set<Action>> limp = new EnumMap<>(Module.class);
        limp.put(Module.DASHBOARD, EnumSet.of(Action.VIEW));
        limp.put(Module.CONTROL_LIMPIEZA, EnumSet.of(Action.VIEW, Action.UPDATE_CLEANING_STATUS));
        limp.put(Module.ESTADOS_SISTEMA, EnumSet.of(Action.VIEW));
        limp.put(Module.REGLAS_HOTEL, EnumSet.of(Action.VIEW));
        limp.put(Module.MI_CUENTA, EnumSet.of(Action.VIEW, Action.EDIT));
        limp.put(Module.MANTENIMIENTO, EnumSet.of(Action.VIEW, Action.CREATE, Action.EDIT));
        MATRIX.put("LIMPIEZA", limp);

        // Personal de mantenimiento: consulta y actualiza únicamente órdenes asignadas
        // (el filtro por responsable se aplica adicionalmente en MantenimientoDao).
        Map<Module, Set<Action>> mantenimiento = new EnumMap<>(Module.class);
        mantenimiento.put(Module.MANTENIMIENTO, EnumSet.of(Action.VIEW, Action.CREATE, Action.EDIT));
        mantenimiento.put(Module.MI_CUENTA, EnumSet.of(Action.VIEW, Action.EDIT));
        MATRIX.put("MANTENIMIENTO", mantenimiento);

        // Cliente: autoservicio; sin Dashboard interno ni datos de otros huéspedes
        Map<Module, Set<Action>> cli = new EnumMap<>(Module.class);
        cli.put(Module.DISPONIBILIDAD, EnumSet.of(Action.VIEW));
        cli.put(Module.MIS_RESERVAS, EnumSet.of(Action.VIEW));
        cli.put(Module.MIS_PAGOS, EnumSet.of(Action.VIEW));
        cli.put(Module.REGLAS_HOTEL, EnumSet.of(Action.VIEW));
        cli.put(Module.MI_CUENTA, EnumSet.of(Action.VIEW, Action.EDIT));
        MATRIX.put("CLIENTE", cli);
    }

    private RolePermissions() {}

    public static boolean canAccess(Usuario usuario, Module module) {
        return canPerform(usuario, module, Action.VIEW);
    }

    public static boolean canPerform(Usuario usuario, Module module, Action action) {
        if (usuario == null || usuario.nombreRol() == null || module == null || action == null) {
            return false;
        }
        Map<Module, Set<Action>> perms = MATRIX.get(usuario.nombreRol().trim().toUpperCase());
        if (perms == null) {
            return false;
        }
        return perms.getOrDefault(module, Collections.emptySet()).contains(action);
    }

    public static void requirePermission(Usuario usuario, Module module, Action action) {
        if (!canPerform(usuario, module, action)) {
            throw new SecurityException("Acceso denegado: el rol '"
                    + (usuario != null ? usuario.nombreRol() : "desconocido")
                    + "' no tiene permiso " + action + " en " + module);
        }
    }
}
