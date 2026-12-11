package com.sistemahotelero.dao;

import com.sistemahotelero.config.Database;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Operaciones de mantenimiento preventivo y correctivo de instalaciones del hotel. */
public final class MantenimientoDao {
    public record Activo(int id, String nombre, String categoria, String zona, String ubicacion) {
        @Override public String toString() { return nombre + " — " + ubicacion; }
    }
    public record Profesional(int id, String nombre, String especialidad, Integer usuarioId) {
        @Override public String toString() { return nombre + " — " + especialidad; }
    }
    public record CuentaPersonal(int id,String usuario,String rol) {
        @Override public String toString(){return usuario+" ("+rol+")";}
    }
    public record Medicion(LocalDate fecha,String parametro,BigDecimal valor,String unidad,String observacion,String usuario) {}
    public record Orden(int id, String activo, String categoriaActivo, String zona, String ubicacion,
                        String tipoTrabajo, String plan, String especialidad, String prioridad,
                        String riesgo, boolean critica, String responsable, LocalDate fechaProgramada,
                        LocalDate fechaSiguiente, String frecuencia, String estado, BigDecimal costoEstimado, BigDecimal costoReal,
                        LocalDateTime fechaInicio,LocalDateTime fechaCierre,String materiales,String trabajoRealizado,
                        String descripcion, String metodo) {}
    public record Seguimiento(LocalDate fecha, String usuario, String estado, String nota) {}

    private static final String ORDER_SELECT = "SELECT o.id_orden,a.nombre,a.categoria,a.zona,a.ubicacion,"
            + "o.tipo_trabajo,o.tipo_plan,o.especialidad,o.prioridad,o.nivel_riesgo,o.es_critica,"
            + "COALESCE(p.nombre_completo,'Sin asignar'),o.fecha_programada,o.fecha_siguiente,o.frecuencia,o.estado,o.costo_estimado,"
            + "o.costo_real,o.fecha_inicio,o.fecha_cierre,o.materiales,o.trabajo_realizado,o.descripcion,o.metodo_trabajo FROM mantenimiento_ordenes o "
            + "JOIN mantenimiento_activos a ON a.id_activo=o.id_activo "
            + "LEFT JOIN mantenimiento_personal p ON p.id_personal=o.id_responsable ";

    public List<Activo> activos() throws SQLException {
        String sql = "SELECT id_activo,nombre,categoria,zona,ubicacion FROM mantenimiento_activos WHERE activo=1 ORDER BY zona,ubicacion,nombre";
        try (Connection c=Database.getConnection(); Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)) {
            List<Activo> rows=new ArrayList<>();
            while(r.next()) rows.add(new Activo(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5)));
            return rows;
        }
    }

    public List<Profesional> profesionales(String especialidad) throws SQLException {
        String sql="SELECT id_personal,nombre_completo,especialidad,id_usuario FROM mantenimiento_personal WHERE activo=1 AND (?='' OR especialidad=?) ORDER BY nombre_completo";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            String value=clean(especialidad);
            s.setString(1,value);s.setString(2,value);
            try(ResultSet r=s.executeQuery()){
                List<Profesional> rows=new ArrayList<>();
                while(r.next()){int uid=r.getInt(4);rows.add(new Profesional(r.getInt(1),r.getString(2),r.getString(3),r.wasNull()?null:uid));}
                return rows;
            }
        }
    }

    public List<Orden> listarOrdenes(int usuarioId, boolean administrador, String filtro, String estado) throws SQLException {
        String sql=ORDER_SELECT+"WHERE (?=1 OR p.id_usuario=? OR o.id_usuario_registro=?) AND (?='' OR o.estado=?) "
                +"AND (?='' OR a.nombre LIKE ? OR a.ubicacion LIKE ? OR o.descripcion LIKE ? OR p.nombre_completo LIKE ?) "
                +"ORDER BY CASE o.prioridad WHEN 'CRITICA' THEN 1 WHEN 'ALTA' THEN 2 WHEN 'MEDIA' THEN 3 ELSE 4 END,"
                +"COALESCE(o.fecha_programada,DATE(o.fecha_registro)),o.id_orden DESC";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            String st=clean(estado),q=clean(filtro),like="%"+q+"%";
            s.setBoolean(1,administrador);s.setInt(2,usuarioId);s.setInt(3,usuarioId);s.setString(4,st);s.setString(5,st);
            s.setString(6,q);s.setString(7,like);s.setString(8,like);s.setString(9,like);s.setString(10,like);
            try(ResultSet r=s.executeQuery()){
                List<Orden> rows=new ArrayList<>();while(r.next())rows.add(mapOrden(r));return rows;
            }
        }
    }

    public List<CuentaPersonal> cuentasPersonalDisponibles() throws SQLException {
        String sql="SELECT u.id_usuario,u.nombre_usuario,r.nombre_rol FROM usuarios u JOIN roles r ON r.id_rol=u.id_rol "
                +"WHERE u.activo=1 AND UPPER(r.nombre_rol) IN ('MANTENIMIENTO','LIMPIEZA') "
                +"AND NOT EXISTS (SELECT 1 FROM mantenimiento_personal mp WHERE mp.id_usuario=u.id_usuario) ORDER BY u.nombre_usuario";
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){
            List<CuentaPersonal> rows=new ArrayList<>();while(r.next())rows.add(new CuentaPersonal(r.getInt(1),r.getString(2),r.getString(3)));return rows;
        }
    }

    public void guardarActivo(String nombre,String categoria,String zona,String ubicacion,String descripcion) throws SQLException {
        nombre=limited(required(nombre,"El nombre del activo es obligatorio."),120,"El nombre del activo no puede superar 120 caracteres.");
        ubicacion=limited(required(ubicacion,"La ubicación es obligatoria."),180,"La ubicación no puede superar 180 caracteres.");
        categoria=oneOf(categoria,"AREA","EQUIPO");zona=oneOf(zona,"INTERIOR","EXTERIOR");
        String sql="INSERT INTO mantenimiento_activos(nombre,categoria,zona,ubicacion,descripcion,activo) VALUES(?,?,?,?,?,1)";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setString(1,nombre);s.setString(2,categoria);s.setString(3,zona);s.setString(4,ubicacion);s.setString(5,blankNull(descripcion));s.executeUpdate();
        }
    }

    public void guardarProfesional(String nombre,String especialidad,String telefono,String correo,Integer usuarioId) throws SQLException {
        nombre=limited(required(nombre,"El nombre del profesional es obligatorio."),150,"El nombre del profesional no puede superar 150 caracteres.");
        especialidad=limited(required(especialidad,"La especialidad es obligatoria."),60,"La especialidad no puede superar 60 caracteres.");
        telefono=limited(clean(telefono),40,"El teléfono no puede superar 40 caracteres.");correo=limited(clean(correo),150,"El correo no puede superar 150 caracteres.");
        String sql="INSERT INTO mantenimiento_personal(nombre_completo,especialidad,telefono,correo,id_usuario,activo) VALUES(?,?,?,?,?,1)";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setString(1,nombre);s.setString(2,especialidad);s.setString(3,blankNull(telefono));s.setString(4,blankNull(correo));
            if(usuarioId==null)s.setNull(5,java.sql.Types.INTEGER);else s.setInt(5,usuarioId);
            s.executeUpdate();
        }
    }

    public int crearOrden(int activoId,String tipoTrabajo,String tipoPlan,String especialidad,String prioridad,
                          String riesgo,boolean critica,String descripcion,String metodo,LocalDate fechaProgramada,
                          String frecuencia,BigDecimal costoEstimado,Integer responsableId,int creadoPor) throws SQLException {
        if(activoId<=0||creadoPor<=0)throw new IllegalArgumentException("Selecciona un activo y un usuario válido.");
        tipoTrabajo=limited(required(tipoTrabajo,"El tipo de trabajo es obligatorio."),70,"El tipo de trabajo no puede superar 70 caracteres.");
        tipoPlan=oneOf(tipoPlan,"CORRECTIVO","PREVENTIVO");especialidad=limited(required(especialidad,"La especialidad es obligatoria."),60,"La especialidad no puede superar 60 caracteres.");
        prioridad=oneOf(prioridad,"BAJA","MEDIA","ALTA","CRITICA");riesgo=oneOf(riesgo,"BAJO","MEDIO","ALTO","CRITICO");
        descripcion=required(descripcion,"La descripción de la solicitud es obligatoria.");metodo=required(metodo,"El plan de trabajo es obligatorio.");
        frecuencia=oneOf(frecuencia,"NO_APLICA","DIARIA","SEMANAL","MENSUAL","TRIMESTRAL","SEMESTRAL","ANUAL");
        if(costoEstimado==null||costoEstimado.signum()<0||costoEstimado.scale()>2)throw new IllegalArgumentException("El costo estimado debe ser positivo o cero y tener hasta dos decimales.");
        if("PREVENTIVO".equals(tipoPlan)&&fechaProgramada==null)throw new IllegalArgumentException("El mantenimiento preventivo requiere una fecha programada.");
        if("PREVENTIVO".equals(tipoPlan)&&"NO_APLICA".equals(frecuencia))throw new IllegalArgumentException("Selecciona la frecuencia del mantenimiento preventivo.");
        if("CORRECTIVO".equals(tipoPlan)&&!"NO_APLICA".equals(frecuencia))throw new IllegalArgumentException("Una solicitud correctiva debe usar frecuencia NO_APLICA.");
        if(responsableId!=null)validarProfesional(responsableId,especialidad);
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("SELECT 1 FROM mantenimiento_activos WHERE id_activo=? AND activo=1")){
            s.setInt(1,activoId);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("El activo no existe o está inactivo.");}
        }
        String estado=responsableId!=null?"ASIGNADA":("PREVENTIVO".equals(tipoPlan)?"PROGRAMADA":"REPORTADA");
        String sql="INSERT INTO mantenimiento_ordenes(id_activo,tipo_trabajo,tipo_plan,especialidad,prioridad,nivel_riesgo,es_critica,descripcion,metodo_trabajo,fecha_programada,frecuencia,costo_estimado,id_responsable,estado,id_usuario_registro) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try(Connection c=Database.getConnection()){
            c.setAutoCommit(false);
            try(PreparedStatement s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
                s.setInt(1,activoId);s.setString(2,tipoTrabajo);s.setString(3,tipoPlan);s.setString(4,especialidad);s.setString(5,prioridad);s.setString(6,riesgo);s.setBoolean(7,critica);
                s.setString(8,descripcion);s.setString(9,metodo);if(fechaProgramada==null)s.setNull(10,java.sql.Types.DATE);else s.setDate(10,Date.valueOf(fechaProgramada));
                s.setString(11,frecuencia);s.setBigDecimal(12,costoEstimado);if(responsableId==null)s.setNull(13,java.sql.Types.INTEGER);else s.setInt(13,responsableId);
                s.setString(14,estado);s.setInt(15,creadoPor);s.executeUpdate();
                try(ResultSet keys=s.getGeneratedKeys()){
                    if(!keys.next())throw new SQLException("No se generó el ID de la orden de mantenimiento.");
                    int id=keys.getInt(1);registrarSeguimiento(c,id,creadoPor,estado,"Solicitud registrada.");c.commit();return id;
                }
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException sqlEx)throw sqlEx;if(ex instanceof RuntimeException runtime)throw runtime;throw new SQLException(ex);}
            finally{c.setAutoCommit(true);}
        }
    }

    public void asignar(int ordenId,int profesionalId,int usuarioId,boolean administrador) throws SQLException {
        if(ordenId<=0||profesionalId<=0)throw new IllegalArgumentException("Selecciona la orden y el profesional.");
        if(!administrador)throw new SecurityException("Solo administración puede asignar o reasignar especialistas.");
        try(Connection c=Database.getConnection()){
            c.setAutoCommit(false);
            try{
                String q="SELECT especialidad,estado FROM mantenimiento_ordenes WHERE id_orden=? FOR UPDATE";
                String especialidad,estado;
                try(PreparedStatement s=c.prepareStatement(q)){s.setInt(1,ordenId);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("No existe la solicitud.");especialidad=r.getString(1);estado=r.getString(2);}}
                if("CERRADA".equals(estado)||"CANCELADA".equals(estado))throw new IllegalArgumentException("No se puede asignar una solicitud cerrada o cancelada.");
                validarProfesional(c,profesionalId,especialidad);
                try(PreparedStatement s=c.prepareStatement("UPDATE mantenimiento_ordenes SET id_responsable=?,estado='ASIGNADA',fecha_actualizacion=NOW() WHERE id_orden=?")){s.setInt(1,profesionalId);s.setInt(2,ordenId);s.executeUpdate();}
                registrarSeguimiento(c,ordenId,usuarioId,"ASIGNADA","Responsable asignado: "+profesionalId);c.commit();
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}
        }
    }

    public void iniciar(int ordenId,int usuarioId,boolean administrador) throws SQLException {
        cambiarEstado(ordenId,usuarioId,administrador,"EN_PROCESO",null,null,null,null,"ASIGNADA","EN_ESPERA");
    }

    public void ponerEnEspera(int ordenId,int usuarioId,boolean administrador,String motivo) throws SQLException {
        cambiarEstado(ordenId,usuarioId,administrador,"EN_ESPERA",required(motivo,"Indica el motivo de la espera."),null,null,null,"EN_PROCESO");
    }

    public void cerrar(int ordenId,int usuarioId,boolean administrador,String trabajoRealizado,String materiales,BigDecimal costoReal) throws SQLException {
        trabajoRealizado=required(trabajoRealizado,"Describe el trabajo realizado.");
        if(costoReal==null||costoReal.signum()<0||costoReal.scale()>2)throw new IllegalArgumentException("El costo real debe ser positivo o cero y tener hasta dos decimales.");
        LocalDate next=calcularSiguienteFecha(ordenId);
        cambiarEstado(ordenId,usuarioId,administrador,"CERRADA",trabajoRealizado,blankNull(materiales),costoReal,next,"EN_PROCESO","EN_ESPERA");
    }

    public void cancelar(int ordenId,int usuarioId,boolean administrador,String motivo) throws SQLException {
        cambiarEstado(ordenId,usuarioId,administrador,"CANCELADA",required(motivo,"Indica el motivo de cancelación."),null,null,null,"REPORTADA","PROGRAMADA","ASIGNADA");
    }

    public void agregarSeguimiento(int ordenId,int usuarioId,boolean administrador,String nota) throws SQLException {
        nota=required(nota,"Escribe la nota de seguimiento.");
        try(Connection c=Database.getConnection()){
            c.setAutoCommit(false);
            try{String estado=estadoYAutorizar(c,ordenId,usuarioId,administrador);if("CERRADA".equals(estado)||"CANCELADA".equals(estado))throw new IllegalArgumentException("La solicitud ya está cerrada.");registrarSeguimiento(c,ordenId,usuarioId,estado,nota);c.commit();}
            catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}
        }
    }

    public List<Seguimiento> seguimiento(int ordenId,int usuarioId,boolean administrador) throws SQLException {
        String sql="SELECT s.fecha_registro,COALESCE(u.nombre_usuario,'Sistema'),s.estado,s.nota FROM mantenimiento_seguimiento s JOIN mantenimiento_ordenes o ON o.id_orden=s.id_orden LEFT JOIN mantenimiento_personal p ON p.id_personal=o.id_responsable LEFT JOIN usuarios u ON u.id_usuario=s.id_usuario WHERE s.id_orden=? AND (?=1 OR p.id_usuario=? OR o.id_usuario_registro=?) ORDER BY s.fecha_registro,s.id_seguimiento";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setInt(1,ordenId);s.setBoolean(2,administrador);s.setInt(3,usuarioId);s.setInt(4,usuarioId);
            try(ResultSet r=s.executeQuery()){List<Seguimiento> rows=new ArrayList<>();while(r.next())rows.add(new Seguimiento(r.getTimestamp(1).toLocalDateTime().toLocalDate(),r.getString(2),r.getString(3),r.getString(4)));return rows;}
        }
    }

    public void registrarMedicion(int ordenId,int usuarioId,boolean administrador,String parametro,BigDecimal valor,String unidad,String observacion) throws SQLException {
        parametro=limited(required(parametro,"Indica el parámetro medido."),70,"El parámetro no puede superar 70 caracteres.");
        unidad=limited(required(unidad,"Indica la unidad de medida."),30,"La unidad no puede superar 30 caracteres.");
        observacion=limited(clean(observacion),500,"La observación no puede superar 500 caracteres.");
        if(valor==null||valor.signum()<0||valor.scale()>4)throw new IllegalArgumentException("La medición debe ser un valor no negativo con hasta 4 decimales.");
        try(Connection c=Database.getConnection()){
            c.setAutoCommit(false);
            try{
                String state=estadoYAutorizar(c,ordenId,usuarioId,administrador);
                if("CERRADA".equals(state)||"CANCELADA".equals(state))throw new IllegalArgumentException("No se pueden agregar mediciones a una solicitud cerrada o cancelada.");
                String sql="INSERT INTO mantenimiento_mediciones(id_orden,id_usuario,parametro,valor,unidad,observacion) VALUES(?,?,?,?,?,?)";
                try(PreparedStatement s=c.prepareStatement(sql)){s.setInt(1,ordenId);s.setInt(2,usuarioId);s.setString(3,parametro);s.setBigDecimal(4,valor);s.setString(5,unidad);s.setString(6,blankNull(observacion));s.executeUpdate();}
                registrarSeguimiento(c,ordenId,usuarioId,"MEDICION","Medición registrada: "+parametro+" = "+valor+" "+unidad);c.commit();
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}
        }
    }

    public List<Medicion> mediciones(int ordenId,int usuarioId,boolean administrador) throws SQLException {
        String sql="SELECT m.fecha_registro,m.parametro,m.valor,m.unidad,m.observacion,u.nombre_usuario FROM mantenimiento_mediciones m JOIN mantenimiento_ordenes o ON o.id_orden=m.id_orden LEFT JOIN mantenimiento_personal p ON p.id_personal=o.id_responsable JOIN usuarios u ON u.id_usuario=m.id_usuario WHERE m.id_orden=? AND (?=1 OR p.id_usuario=? OR o.id_usuario_registro=?) ORDER BY m.fecha_registro";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setInt(1,ordenId);s.setBoolean(2,administrador);s.setInt(3,usuarioId);s.setInt(4,usuarioId);
            try(ResultSet r=s.executeQuery()){List<Medicion> rows=new ArrayList<>();while(r.next())rows.add(new Medicion(r.getTimestamp(1).toLocalDateTime().toLocalDate(),r.getString(2),r.getBigDecimal(3),r.getString(4),r.getString(5),r.getString(6)));return rows;}
        }
    }

    private void cambiarEstado(int ordenId,int usuarioId,boolean administrador,String nuevo,String nota,String materiales,
                               BigDecimal costo,LocalDate fecha,String... estadosPermitidos) throws SQLException {
        if(ordenId<=0)throw new IllegalArgumentException("Selecciona una solicitud.");
        try(Connection c=Database.getConnection()){
            c.setAutoCommit(false);
            try{
                String actual=estadoYAutorizar(c,ordenId,usuarioId,administrador);
                boolean permitido=false;for(String estado:estadosPermitidos)if(estado.equals(actual))permitido=true;
                if(!permitido)throw new IllegalArgumentException("No se permite pasar de "+actual+" a "+nuevo+".");
                if("EN_PROCESO".equals(nuevo)){
                    try(PreparedStatement s=c.prepareStatement("SELECT id_responsable FROM mantenimiento_ordenes WHERE id_orden=?")){s.setInt(1,ordenId);try(ResultSet r=s.executeQuery()){if(r.next()&&r.getObject(1)==null)throw new IllegalArgumentException("Asigna un profesional antes de iniciar el trabajo.");}}
                }
                String sql="UPDATE mantenimiento_ordenes SET estado=?,fecha_inicio=IF(?='EN_PROCESO',COALESCE(fecha_inicio,NOW()),fecha_inicio),fecha_cierre=IF(? IN ('CERRADA','CANCELADA'),NOW(),fecha_cierre),trabajo_realizado=COALESCE(?,trabajo_realizado),materiales=COALESCE(?,materiales),costo_real=COALESCE(?,costo_real),fecha_siguiente=IF(?='CERRADA',?,fecha_siguiente),fecha_actualizacion=NOW() WHERE id_orden=?";
                try(PreparedStatement s=c.prepareStatement(sql)){s.setString(1,nuevo);s.setString(2,nuevo);s.setString(3,nuevo);s.setString(4,nota);s.setString(5,materiales);if(costo==null)s.setNull(6,java.sql.Types.DECIMAL);else s.setBigDecimal(6,costo);s.setString(7,nuevo);if(fecha==null)s.setNull(8,java.sql.Types.DATE);else s.setDate(8,Date.valueOf(fecha));s.setInt(9,ordenId);s.executeUpdate();}
                registrarSeguimiento(c,ordenId,usuarioId,nuevo,nota==null?nuevo:nota);c.commit();
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}
        }
    }

    private String estadoYAutorizar(Connection c,int ordenId,int usuarioId,boolean administrador)throws SQLException {
        String sql="SELECT o.estado FROM mantenimiento_ordenes o LEFT JOIN mantenimiento_personal p ON p.id_personal=o.id_responsable WHERE o.id_orden=? AND (?=1 OR p.id_usuario=?) FOR UPDATE";
        try(PreparedStatement s=c.prepareStatement(sql)){s.setInt(1,ordenId);s.setBoolean(2,administrador);s.setInt(3,usuarioId);try(ResultSet r=s.executeQuery()){if(!r.next())throw new SecurityException("La orden no existe o no está asignada a tu cuenta.");return r.getString(1);}}
    }

    private void validarProfesional(int id,String especialidad)throws SQLException {try(Connection c=Database.getConnection()){validarProfesional(c,id,especialidad);}}
    private void validarProfesional(Connection c,int id,String especialidad)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT especialidad FROM mantenimiento_personal WHERE id_personal=? AND activo=1")){s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("El profesional no existe o está inactivo.");if(!r.getString(1).equalsIgnoreCase(especialidad))throw new IllegalArgumentException("La especialidad del responsable no corresponde a esta tarea.");}}
    }

    private LocalDate calcularSiguienteFecha(int ordenId)throws SQLException {
        String sql="SELECT tipo_plan,frecuencia FROM mantenimiento_ordenes WHERE id_orden=?";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setInt(1,ordenId);try(ResultSet r=s.executeQuery()){
                if(!r.next())throw new IllegalArgumentException("No existe la solicitud.");
                if(!"PREVENTIVO".equals(r.getString(1)))return null;
                return switch(r.getString(2)){case "DIARIA"->LocalDate.now().plusDays(1);case "SEMANAL"->LocalDate.now().plusWeeks(1);case "MENSUAL"->LocalDate.now().plusMonths(1);case "TRIMESTRAL"->LocalDate.now().plusMonths(3);case "SEMESTRAL"->LocalDate.now().plusMonths(6);case "ANUAL"->LocalDate.now().plusYears(1);default->null;};
            }
        }
    }

    private void registrarSeguimiento(Connection c,int ordenId,int usuarioId,String estado,String nota)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO mantenimiento_seguimiento(id_orden,id_usuario,estado,nota) VALUES(?,?,?,?)")){s.setInt(1,ordenId);s.setInt(2,usuarioId);s.setString(3,estado);s.setString(4,nota);s.executeUpdate();}
    }

    private Orden mapOrden(ResultSet r)throws SQLException {
        Date fecha=r.getDate(13),next=r.getDate(14);
        java.sql.Timestamp started=r.getTimestamp(19),closed=r.getTimestamp(20);
        return new Orden(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8),r.getString(9),r.getString(10),r.getBoolean(11),r.getString(12),fecha==null?null:fecha.toLocalDate(),next==null?null:next.toLocalDate(),r.getString(15),r.getString(16),r.getBigDecimal(17),r.getBigDecimal(18),started==null?null:started.toLocalDateTime(),closed==null?null:closed.toLocalDateTime(),r.getString(21),r.getString(22),r.getString(23),r.getString(24));
    }

    private static String required(String value,String message){String v=clean(value);if(v.isEmpty())throw new IllegalArgumentException(message);return v;}
    private static String limited(String value,int max,String message){if(value.length()>max)throw new IllegalArgumentException(message);return value;}
    private static String clean(String value){return value==null?"":value.trim();}
    private static String blankNull(String value){String v=clean(value);return v.isEmpty()?null:v;}
    private static String oneOf(String value,String... allowed){String v=required(value,"Selecciona un valor válido.");for(String option:allowed)if(option.equals(v))return v;throw new IllegalArgumentException("Valor no permitido: "+v);}
}
