package com.sistemahotelero.dao;

import com.sistemahotelero.config.Database;
import com.sistemahotelero.model.Habitacion;
import org.mindrot.jbcrypt.BCrypt;
import com.sistemahotelero.service.PasswordPolicy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;

/** JDBC operations migrated from the ASP.NET DAL/BLL. The existing schema is used as-is. */
public class HotelOperationsDao {
    public record Opcion(int id, String nombre) { @Override public String toString() { return nombre; } }
    public record ReservaFila(int id, int clienteId, String cliente, LocalDate entrada, LocalDate salida,
                              int huespedes, BigDecimal descuento, BigDecimal subtotal, BigDecimal total,
                              String estado, String habitacion) {
        @Override public String toString(){return "#"+id+" · "+cliente+" · "+entrada+" → "+salida;}
    }
    public record RangoHuespedes(int minimo,int maximo) {}
    public record Consumo(int id, int reservaId, String servicio, int cantidad, BigDecimal precio,
                          BigDecimal subtotal, java.time.LocalDateTime fecha) {}
    public record ServicioFila(int id, String nombre, String descripcion, BigDecimal precio, boolean activo) {
        @Override public String toString(){return nombre+" · "+precio;}
    }
    public record Saldo(int reservaId, String cliente, BigDecimal total, BigDecimal pagado,
                        BigDecimal pendiente, String estado) {
        @Override public String toString(){return "#"+reservaId+" · "+cliente+" · saldo "+pendiente;}
    }
    public record CuentaBanco(int id,String banco,String tipo,String numero) {
        @Override public String toString(){return banco+" · "+tipo+" · "+numero;}
    }
    public record DetallePago(BigDecimal recibido,String numeroTarjeta,String titular,String vencimiento,
                              String autorizacion,CuentaBanco cuenta,String referencia) {}
    public record PagoFila(int id, int reservaId, String cliente, java.time.LocalDateTime fecha,
                           BigDecimal monto, String metodo) {}
    public record UsuarioFila(int id, String username, String nombre, String correo,
                              int rolId, String rol, boolean activo) {}
    public record Indicadores(int habitaciones, int disponibles, int reservadas, int ocupadas,
                              int mantenimiento, int reservas, BigDecimal ingresos,
                              BigDecimal hospedaje, BigDecimal servicios, BigDecimal ocupacion) {}
    public record EstimadoReserva(int noches, BigDecimal tarifaNoche, BigDecimal subtotal,
                                  BigDecimal impuesto, BigDecimal descuento, BigDecimal total) {}

    private static final String RESERVA_SELECT = "SELECT r.id_reserva,r.id_cliente,CONCAT(c.nombre,' ',c.apellido) cliente,"+
            "r.fecha_entrada,r.fecha_salida,r.cantidad_huespedes,r.descuento,r.subtotal,r.total total_guardado,COALESCE(v.total,0) total_vista,"+
            "COALESCE(dr_total.hospedaje,0) hospedaje_calculado,COALESCE(ds_total.consumos,0) consumos_calculados,er.nombre_estado,"+
            "IFNULL(habitaciones.lista,'—') habitaciones " +
            "FROM reservas r JOIN clientes c ON c.id_cliente=r.id_cliente JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva " +
            "LEFT JOIN (SELECT dr.id_reserva,GROUP_CONCAT(h.numero_habitacion ORDER BY h.numero_habitacion SEPARATOR ', ') lista FROM detalle_reserva dr JOIN habitaciones h ON h.id_habitacion=dr.id_habitacion GROUP BY dr.id_reserva) habitaciones ON habitaciones.id_reserva=r.id_reserva "+
            "LEFT JOIN vista_saldo_reservas v ON v.id_reserva=r.id_reserva "+
            "LEFT JOIN (SELECT id_reserva,SUM(subtotal_habitacion) hospedaje FROM detalle_reserva GROUP BY id_reserva) dr_total ON dr_total.id_reserva=r.id_reserva "+
            "LEFT JOIN (SELECT id_reserva,SUM(subtotal) consumos FROM detalle_servicios GROUP BY id_reserva) ds_total ON ds_total.id_reserva=r.id_reserva ";

    public static RangoHuespedes rangoHuespedes(Habitacion habitacion) {
        if(habitacion==null)return new RangoHuespedes(1,0);
        String tipo=habitacion.tipo()==null?"":habitacion.tipo().toLowerCase(java.util.Locale.ROOT);
        int minimo=1,maximo=Math.min(6,habitacion.capacidad());
        if(tipo.contains("sencilla")||tipo.contains("individual")||tipo.contains("simple"))maximo=Math.min(maximo,1);
        else if(tipo.contains("doble")||tipo.contains("suite"))maximo=Math.min(maximo,2);
        else if(tipo.contains("familiar"))minimo=4;
        return new RangoHuespedes(minimo,maximo);
    }

    public EstimadoReserva estimarReserva(LocalDate entrada,LocalDate salida,Habitacion habitacion,BigDecimal descuento) {
        if(habitacion==null)throw new IllegalArgumentException("Selecciona una habitación disponible para ver el estimado.");
        if(entrada==null||salida==null||!salida.isAfter(entrada))throw new IllegalArgumentException("La fecha de salida debe ser posterior a la fecha de entrada.");
        if(entrada.isBefore(LocalDate.now()))throw new IllegalArgumentException("La fecha de entrada no puede ser anterior a hoy.");
        if(descuento==null||descuento.signum()<0)throw new IllegalArgumentException("El descuento debe ser cero o un importe positivo.");
        if(descuento.scale()>2)throw new IllegalArgumentException("El descuento solo puede tener hasta dos decimales.");
        int noches=Math.toIntExact(salida.toEpochDay()-entrada.toEpochDay());
        BigDecimal subtotal=habitacion.precio().multiply(BigDecimal.valueOf(noches)).setScale(2,RoundingMode.HALF_UP);
        BigDecimal impuestoRate=parsePct(cargarReglas().getProperty("impuesto.itbms","7"),new BigDecimal("0.07"));
        BigDecimal estimado=subtotal.multiply(BigDecimal.ONE.add(impuestoRate)).setScale(2,RoundingMode.HALF_UP);
        if(descuento.compareTo(estimado)>0)throw new IllegalArgumentException("El descuento no puede superar el estimado de hospedaje (B/. "+estimado.toPlainString()+").");
        BigDecimal impuesto=estimado.subtract(subtotal).setScale(2,RoundingMode.HALF_UP);
        return new EstimadoReserva(noches,habitacion.precio(),subtotal,impuesto,descuento,
                estimado.subtract(descuento).setScale(2,RoundingMode.HALF_UP));
    }

    public List<ReservaFila> reservas() throws SQLException {
        try (Connection c=Database.getConnection(); Statement s=c.createStatement();
             ResultSet r=s.executeQuery(RESERVA_SELECT+"ORDER BY r.fecha_creacion DESC")) {
            List<ReservaFila> out=new ArrayList<>(); while(r.next()) out.add(mapReserva(r)); return out;
        }
    }

    public List<ReservaFila> reservasConEstado(String estado) throws SQLException {
        if("Pendiente|Confirmada".equals(estado))return reservasParaCheckIn();
        String sql=RESERVA_SELECT+"WHERE er.nombre_estado=? ORDER BY r.fecha_entrada";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)) {
            s.setString(1,estado);try(ResultSet r=s.executeQuery()){List<ReservaFila> out=new ArrayList<>();while(r.next())out.add(mapReserva(r));return out;}
        }
    }

    public List<ReservaFila> reservasParaCheckIn() throws SQLException {
        String sql=RESERVA_SELECT+"WHERE er.nombre_estado IN ('Pendiente','Confirmada') ORDER BY r.fecha_entrada";
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){
            List<ReservaFila> out=new ArrayList<>();while(r.next())out.add(mapReserva(r));return out;
        }
    }

    private ReservaFila mapReserva(ResultSet r)throws SQLException {
        BigDecimal savedTotal=r.getBigDecimal("total_guardado");
        BigDecimal viewTotal=r.getBigDecimal("total_vista");
        BigDecimal roomSubtotal=r.getBigDecimal("hospedaje_calculado");
        BigDecimal charges=r.getBigDecimal("consumos_calculados");
        BigDecimal discount=r.getBigDecimal("descuento");
        BigDecimal subtotal=r.getBigDecimal("subtotal");
        BigDecimal total;
        if(savedTotal==null||savedTotal.signum()==0){
            BigDecimal tax=parsePct(cargarReglas().getProperty("impuesto.itbms","7"),new BigDecimal("0.07"));
            BigDecimal lodging=roomSubtotal.multiply(BigDecimal.ONE.add(tax)).subtract(discount==null?BigDecimal.ZERO:discount);
            total=lodging.add(charges).max(BigDecimal.ZERO).setScale(2,RoundingMode.HALF_UP);
            if(subtotal==null||subtotal.signum()==0)subtotal=roomSubtotal;
        }else total=viewTotal==null||viewTotal.compareTo(savedTotal)<0?savedTotal:viewTotal;
        return new ReservaFila(r.getInt("id_reserva"),r.getInt("id_cliente"),r.getString("cliente"),
                r.getDate("fecha_entrada").toLocalDate(),r.getDate("fecha_salida").toLocalDate(),r.getInt("cantidad_huespedes"),
                discount,subtotal,total,r.getString("nombre_estado"),r.getString("habitaciones"));
    }

    public List<Habitacion> disponibilidadPorRango(LocalDate entrada, LocalDate salida) throws SQLException {
        if(entrada==null||salida==null||!salida.isAfter(entrada))throw new IllegalArgumentException("La fecha de salida debe ser posterior a la fecha de entrada.");
        if(entrada.isBefore(LocalDate.now()))throw new IllegalArgumentException("La fecha de entrada no puede ser anterior a hoy.");
        String sql="SELECT h.id_habitacion,h.numero_habitacion,h.id_tipo_habitacion,t.nombre_tipo,h.capacidad,h.precio_noche,"+
                "h.id_estado_habitacion,CASE "+
                "WHEN rr.id_habitacion IS NOT NULL AND rr.en_curso=1 THEN 'Ocupada' "+
                "WHEN rr.id_habitacion IS NOT NULL THEN 'Reservada' "+
                "WHEN e.nombre_estado IN ('Disponible','Reservada','Ocupada') THEN 'Disponible' "+
                "ELSE e.nombre_estado END AS estado_rango,h.descripcion "+
                "FROM habitaciones h JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion "+
                "JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion "+
                "LEFT JOIN (SELECT dr.id_habitacion,MAX(CASE WHEN er.nombre_estado='En curso' THEN 1 ELSE 0 END) AS en_curso "+
                "FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva "+
                "JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva "+
                "WHERE er.nombre_estado IN ('Pendiente','Confirmada','En curso') AND r.fecha_entrada < ? AND r.fecha_salida > ? "+
                "GROUP BY dr.id_habitacion) rr ON rr.id_habitacion=h.id_habitacion "+
                "ORDER BY h.numero_habitacion";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)) {
            s.setDate(1,Date.valueOf(salida));s.setDate(2,Date.valueOf(entrada));try(ResultSet r=s.executeQuery()){
                List<Habitacion> out=new ArrayList<>();while(r.next())out.add(new Habitacion(r.getInt(1),r.getString(2),r.getInt(3),r.getString(4),r.getInt(5),r.getBigDecimal(6),r.getInt(7),r.getString(8),r.getString(9)));return out;
            }
        }
    }

    public List<Habitacion> disponibles(LocalDate entrada, LocalDate salida) throws SQLException {
        if(entrada==null||salida==null||!salida.isAfter(entrada))throw new IllegalArgumentException("La fecha de salida debe ser posterior a la fecha de entrada.");
        if(entrada.isBefore(LocalDate.now()))throw new IllegalArgumentException("La fecha de entrada no puede ser anterior a hoy.");
        String sql="SELECT h.id_habitacion,h.numero_habitacion,h.id_tipo_habitacion,t.nombre_tipo,h.capacidad,h.precio_noche,"+
                "h.id_estado_habitacion,e.nombre_estado,h.descripcion FROM habitaciones h JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion "+
                "JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion WHERE e.nombre_estado IN ('Disponible','Reservada') "+
                "AND NOT EXISTS (SELECT 1 FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva "+
                "JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva WHERE dr.id_habitacion=h.id_habitacion "+
                "AND er.nombre_estado IN ('Pendiente','Confirmada','En curso') AND r.fecha_entrada < ? AND r.fecha_salida > ?) "+
                "ORDER BY h.numero_habitacion";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)) {
            s.setDate(1,Date.valueOf(salida));s.setDate(2,Date.valueOf(entrada));try(ResultSet r=s.executeQuery()){
                List<Habitacion> out=new ArrayList<>();while(r.next())out.add(new Habitacion(r.getInt(1),r.getString(2),r.getInt(3),r.getString(4),r.getInt(5),r.getBigDecimal(6),r.getInt(7),r.getString(8),r.getString(9)));return out;
            }
        }
    }

    public List<Habitacion> habitacionesDisponiblesParaHoy() throws SQLException { return disponibles(LocalDate.now(),LocalDate.now().plusDays(1)); }
    public int totalHabitacionesOperativas()throws SQLException {try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*) FROM habitaciones h JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion WHERE e.nombre_estado NOT IN ('En mantenimiento','Pendiente de limpieza')")){r.next();return r.getInt(1);}}
    public Map<LocalDate,Integer> ocupacionMensual(java.time.YearMonth month)throws SQLException {
        LocalDate first=month.atDay(1),last=month.atEndOfMonth();Map<LocalDate,Set<Integer>> days=new LinkedHashMap<>();for(LocalDate d=first;!d.isAfter(last);d=d.plusDays(1))days.put(d,new HashSet<>());
        String q="SELECT dr.id_habitacion,r.fecha_entrada,r.fecha_salida FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva JOIN estados_reserva e ON e.id_estado_reserva=r.id_estado_reserva WHERE e.nombre_estado IN ('Pendiente','Confirmada','En curso') AND r.fecha_entrada<=? AND r.fecha_salida>=?";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(q)){s.setDate(1,Date.valueOf(last));s.setDate(2,Date.valueOf(first));try(ResultSet r=s.executeQuery()){while(r.next()){int room=r.getInt(1);LocalDate entry=r.getDate(2).toLocalDate(),exit=r.getDate(3).toLocalDate();for(LocalDate d=first;!d.isAfter(last);d=d.plusDays(1))if(!d.isBefore(entry)&&d.isBefore(exit))days.get(d).add(room);}}}
        Map<LocalDate,Integer> result=new LinkedHashMap<>();days.forEach((d,rooms)->result.put(d,rooms.size()));return result;
    }

    public int crearReserva(int clienteId, LocalDate entrada, LocalDate salida, int huespedes,
                            BigDecimal descuento, String observaciones, int habitacionId, int usuarioId) throws SQLException {
        if(clienteId<=0||habitacionId<=0)throw new IllegalArgumentException("Selecciona un cliente y una habitación.");
        if(entrada==null||salida==null||!salida.isAfter(entrada))throw new IllegalArgumentException("La salida debe ser posterior a la entrada.");
        if(entrada.isBefore(LocalDate.now()))throw new IllegalArgumentException("La fecha de entrada no puede ser anterior a hoy.");
        if(descuento==null||descuento.signum()<0)throw new IllegalArgumentException("El descuento no puede ser negativo.");
        if(descuento.scale()>2)throw new IllegalArgumentException("El descuento solo acepta hasta 2 decimales.");
        if(observaciones!=null&&observaciones.codePointCount(0,observaciones.length())>500)throw new IllegalArgumentException("Las observaciones no pueden superar 500 caracteres.");
        Habitacion room=null; for(Habitacion h:disponibles(entrada,salida))if(h.id()==habitacionId){room=h;break;}
        if(room==null)throw new IllegalArgumentException("La habitación ya no está disponible para esas fechas.");
        try(Connection c=Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Serialize bookings for one guest so simultaneous requests cannot create overlapping stays.
                try(PreparedStatement lock=c.prepareStatement("SELECT id_cliente FROM clientes WHERE id_cliente=? AND activo=1 FOR UPDATE")){
                    lock.setInt(1,clienteId);try(ResultSet r=lock.executeQuery()){if(!r.next())throw new IllegalArgumentException("El cliente seleccionado está inactivo o ya no existe.");}
                }
                // Serialize reservations for one room and revalidate its state and dates while locked.
                Habitacion habitacionBloqueada;
                String roomSql="SELECT h.id_habitacion,h.numero_habitacion,h.id_tipo_habitacion,t.nombre_tipo,h.capacidad,h.precio_noche,"+
                        "h.id_estado_habitacion,e.nombre_estado,h.descripcion FROM habitaciones h "+
                        "JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion "+
                        "JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion "+
                        "WHERE h.id_habitacion=? FOR UPDATE";
                try(PreparedStatement lock=c.prepareStatement(roomSql)){
                    lock.setInt(1,habitacionId);
                    try(ResultSet r=lock.executeQuery()){
                        if(!r.next())throw new IllegalArgumentException("La habitación seleccionada ya no existe.");
                        habitacionBloqueada=new Habitacion(r.getInt(1),r.getString(2),r.getInt(3),r.getString(4),r.getInt(5),
                                r.getBigDecimal(6),r.getInt(7),r.getString(8),r.getString(9));
                    }
                }
                if(!"Disponible".equalsIgnoreCase(habitacionBloqueada.estado())&&
                        !"Reservada".equalsIgnoreCase(habitacionBloqueada.estado()))
                    throw new IllegalArgumentException("La habitación ya no está habilitada para reservar.");
                String roomOverlap="SELECT r.id_reserva FROM detalle_reserva dr "+
                        "JOIN reservas r ON r.id_reserva=dr.id_reserva "+
                        "JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva "+
                        "WHERE dr.id_habitacion=? AND er.nombre_estado IN ('Pendiente','Confirmada','En curso') "+
                        "AND r.fecha_entrada < ? AND r.fecha_salida > ? ORDER BY r.id_reserva LIMIT 1 FOR UPDATE";
                try(PreparedStatement check=c.prepareStatement(roomOverlap)){
                    check.setInt(1,habitacionId);check.setDate(2,Date.valueOf(salida));check.setDate(3,Date.valueOf(entrada));
                    try(ResultSet r=check.executeQuery()){
                        if(r.next())throw new IllegalArgumentException("La habitación ya fue reservada para esas fechas. Actualiza la disponibilidad e inténtalo de nuevo.");
                    }
                }
                RangoHuespedes rango=rangoHuespedes(habitacionBloqueada);
                if(rango.maximo()<rango.minimo())throw new IllegalArgumentException("La capacidad configurada para esta habitación no coincide con el mínimo del tipo de habitación.");
                if(huespedes<rango.minimo())throw new IllegalArgumentException("Este tipo de habitación requiere un mínimo de "+rango.minimo()+" huéspedes.");
                if(huespedes>rango.maximo())throw new IllegalArgumentException("La capacidad máxima de esta habitación es de "+rango.maximo()+" huéspedes. Reduce la cantidad para continuar.");
                EstimadoReserva estimado=estimarReserva(entrada,salida,habitacionBloqueada,descuento);
                int noches=estimado.noches();
                BigDecimal subtotalHabitacion=estimado.subtotal();
                BigDecimal totalReserva=estimado.total();
                String overlap="SELECT r.id_reserva FROM reservas r JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva "+
                        "WHERE r.id_cliente=? AND er.nombre_estado IN ('Pendiente','Confirmada','En curso') "+
                        "AND r.fecha_entrada < ? AND r.fecha_salida > ? ORDER BY r.id_reserva LIMIT 1";
                try(PreparedStatement check=c.prepareStatement(overlap)){
                    check.setInt(1,clienteId);check.setDate(2,Date.valueOf(salida));check.setDate(3,Date.valueOf(entrada));
                    try(ResultSet r=check.executeQuery()){if(r.next())throw new IllegalArgumentException("Este huésped ya tiene una reserva activa que se cruza con esas fechas (reserva #"+r.getInt(1)+"). No puede registrarse otra estadía superpuesta.");}
                }
                int id;
                String sql="INSERT INTO reservas(id_cliente,fecha_entrada,fecha_salida,cantidad_huespedes,descuento,subtotal,total,id_estado_reserva,observaciones,fecha_creacion,id_usuario_registro) "+
                        "VALUES(?,?,?,?,?,?,?,(SELECT id_estado_reserva FROM estados_reserva WHERE nombre_estado='Pendiente'),?,NOW(),?)";
                try(PreparedStatement s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
                    s.setInt(1,clienteId);s.setDate(2,Date.valueOf(entrada));s.setDate(3,Date.valueOf(salida));s.setInt(4,huespedes);s.setBigDecimal(5,descuento);
                    s.setBigDecimal(6,subtotalHabitacion);s.setBigDecimal(7,totalReserva);
                    if(observaciones==null||observaciones.isBlank())s.setNull(8,java.sql.Types.VARCHAR);else s.setString(8,observaciones.trim());s.setInt(9,usuarioId);s.executeUpdate();
                    try(ResultSet keys=s.getGeneratedKeys()){if(!keys.next())throw new SQLException("No se obtuvo el número de reserva.");id=keys.getInt(1);}
                }
                try(PreparedStatement s=c.prepareStatement("INSERT INTO detalle_reserva(id_reserva,id_habitacion,tarifa_noche,cantidad_noches,subtotal_habitacion) VALUES(?,?,?,?,?)")) {
                    s.setInt(1,id);s.setInt(2,habitacionId);s.setBigDecimal(3,habitacionBloqueada.precio());s.setInt(4,noches);s.setBigDecimal(5,subtotalHabitacion);s.executeUpdate();
                }
                try(PreparedStatement s=c.prepareStatement("UPDATE habitaciones SET id_estado_habitacion=(SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado='Reservada') WHERE id_habitacion=?")) {s.setInt(1,habitacionId);s.executeUpdate();}
                c.commit();return id;
            } catch(Exception ex) { c.rollback(); if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex); }
            finally {c.setAutoCommit(true);}
        }
    }

    public void confirmarReserva(int id) throws SQLException { actualizarEstadoReserva(id,"Pendiente","Confirmada",false); }
    public void cancelarReserva(int id) throws SQLException { actualizarEstadoReserva(id,"Pendiente|Confirmada","Cancelada",true); }
    private void actualizarEstadoReserva(int id,String estadoEsperado,String nuevo,boolean liberar) throws SQLException {
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{
            int roomId=0;String allowed=estadoEsperado==null?"":estadoEsperado.replace("|","','");
            String select="SELECT dr.id_habitacion FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva JOIN estados_reserva e ON e.id_estado_reserva=r.id_estado_reserva WHERE r.id_reserva=?"+(estadoEsperado==null?"":" AND e.nombre_estado IN ('"+allowed+"')")+" FOR UPDATE";
            try(PreparedStatement s=c.prepareStatement(select)){s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(r.next())roomId=r.getInt(1);}}
            if(roomId==0)throw new IllegalArgumentException("La reserva no existe o ya fue procesada.");
            String q="UPDATE reservas SET id_estado_reserva=(SELECT id_estado_reserva FROM estados_reserva WHERE nombre_estado=?) WHERE id_reserva=?";
            if(estadoEsperado!=null&&!estadoEsperado.contains("|"))q+=" AND id_estado_reserva=(SELECT id_estado_reserva FROM estados_reserva WHERE nombre_estado=?)";
            try(PreparedStatement s=c.prepareStatement(q)){s.setString(1,nuevo);s.setInt(2,id);if(estadoEsperado!=null&&!estadoEsperado.contains("|"))s.setString(3,estadoEsperado);if(s.executeUpdate()==0)throw new IllegalArgumentException("La reserva cambió de estado. Actualiza la lista.");}
            if(liberar){
                try(PreparedStatement s=c.prepareStatement("SELECT id_habitacion FROM habitaciones WHERE id_habitacion=? FOR UPDATE")){s.setInt(1,roomId);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("La habitación asociada ya no existe.");}}
                String sync="UPDATE habitaciones h SET id_estado_habitacion=CASE "+
                        "WHEN EXISTS(SELECT 1 FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva WHERE dr.id_habitacion=h.id_habitacion AND er.nombre_estado='En curso') THEN (SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado='Ocupada' LIMIT 1) "+
                        "WHEN EXISTS(SELECT 1 FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva WHERE dr.id_habitacion=h.id_habitacion AND er.nombre_estado IN ('Pendiente','Confirmada')) THEN (SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado='Reservada' LIMIT 1) "+
                        "WHEN h.id_estado_habitacion=(SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado='Reservada' LIMIT 1) THEN (SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado='Disponible' LIMIT 1) ELSE h.id_estado_habitacion END WHERE h.id_habitacion=?";
                try(PreparedStatement s=c.prepareStatement(sync)){s.setInt(1,roomId);s.executeUpdate();}
            }
            c.commit();
        }catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}finally{c.setAutoCommit(true);}}
    }

    public String realizarCheckIn(int id,int usuarioId) throws SQLException { return cambiarCheck(id,usuarioId,true); }
    public String realizarCheckOut(int id,int usuarioId) throws SQLException { return cambiarCheck(id,usuarioId,false); }
    private String cambiarCheck(int id,int usuarioId,boolean entrada) throws SQLException {
        String from=entrada?"('Pendiente','Confirmada')":"('En curso')",to=entrada?"En curso":"Finalizada";
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{
            int room;try(PreparedStatement s=c.prepareStatement("SELECT dr.id_habitacion FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva JOIN estados_reserva e ON e.id_estado_reserva=r.id_estado_reserva WHERE r.id_reserva=? AND e.nombre_estado IN "+from+" FOR UPDATE")){s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException(entrada?"La reserva ya fue procesada o no está pendiente de check-in.":"La reserva no tiene un check-in activo.");room=r.getInt(1);}}
            LocalDateTimeNow stamp=horarioReserva(c,id);String aviso;
            if(entrada){
                LocalDate hoy=LocalDate.now();
                if(hoy.isBefore(stamp.entrada().toLocalDate()))throw new IllegalArgumentException("No se puede registrar el Check-in antes de la fecha de llegada de la reserva.");
                if(!hoy.isBefore(stamp.salida().toLocalDate()))throw new IllegalArgumentException("La fecha de salida de esta reserva ya pasó; revisa o actualiza la reserva antes del Check-in.");
            }
            if(entrada){aviso=earlyCharge(c,id,stamp.entrada(),stamp.tarifa());}
            else {aviso=checkoutCharges(c,id,stamp.entrada(),stamp.salida(),stamp.checkin(),stamp.tarifa());}
            String timestamp=entrada?"fecha_hora_checkin":"fecha_hora_checkout",usercol=entrada?"id_usuario_checkin":"id_usuario_checkout";
            try(PreparedStatement s=c.prepareStatement("UPDATE reservas SET id_estado_reserva=(SELECT id_estado_reserva FROM estados_reserva WHERE nombre_estado=?), "+timestamp+"=NOW(), "+usercol+"=? WHERE id_reserva=?")){s.setString(1,to);s.setInt(2,usuarioId);s.setInt(3,id);s.executeUpdate();}
            int roomStateId=estadoHabitacionId(c,entrada?"Ocupada":"Pendiente de limpieza",!entrada);
            try(PreparedStatement s=c.prepareStatement("UPDATE habitaciones SET id_estado_habitacion=? WHERE id_habitacion=?")){s.setInt(1,roomStateId);s.setInt(2,room);if(s.executeUpdate()!=1)throw new IllegalStateException("No se pudo actualizar el estado de la habitación.");}
            c.commit();return aviso;
        }catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}finally{c.setAutoCommit(true);}}
    }

    private int estadoHabitacionId(Connection c,String nombre,boolean crearSiFalta)throws SQLException {
        try(PreparedStatement s=c.prepareStatement("SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado=? LIMIT 1")){
            s.setString(1,nombre);try(ResultSet r=s.executeQuery()){if(r.next())return r.getInt(1);}
        }
        if(!crearSiFalta)throw new SQLException("No está configurado el estado de habitación: "+nombre+".");
        try(PreparedStatement s=c.prepareStatement("INSERT INTO estados_habitacion(nombre_estado) VALUES(?)",Statement.RETURN_GENERATED_KEYS)){
            s.setString(1,nombre);s.executeUpdate();try(ResultSet r=s.getGeneratedKeys()){if(r.next())return r.getInt(1);}
        }catch(SQLException ex){
            if(ex.getErrorCode()!=1062)throw ex;
            try(PreparedStatement s=c.prepareStatement("SELECT id_estado_habitacion FROM estados_habitacion WHERE nombre_estado=? LIMIT 1")){
                s.setString(1,nombre);try(ResultSet r=s.executeQuery()){if(r.next())return r.getInt(1);}
            }
        }
        throw new SQLException("No se pudo crear el estado de habitación: "+nombre+".");
    }

    private record LocalDateTimeNow(java.time.LocalDateTime entrada,java.time.LocalDateTime salida,java.time.LocalDateTime checkin,BigDecimal tarifa){}
    private LocalDateTimeNow horarioReserva(Connection c,int id)throws SQLException {
        String q="SELECT r.fecha_entrada,r.fecha_salida,r.fecha_hora_checkin,dr.tarifa_noche FROM reservas r JOIN detalle_reserva dr ON dr.id_reserva=r.id_reserva WHERE r.id_reserva=? LIMIT 1 FOR UPDATE";
        try(PreparedStatement s=c.prepareStatement(q)){s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("La reserva no tiene habitación asociada.");java.sql.Timestamp in=r.getTimestamp(3);return new LocalDateTimeNow(r.getDate(1).toLocalDate().atStartOfDay(),r.getDate(2).toLocalDate().atStartOfDay(),in==null?null:in.toLocalDateTime(),r.getBigDecimal(4));}}
    }
    private static java.util.Properties cargarReglas() {
        java.util.Properties p = new java.util.Properties();
        java.io.File f = new java.io.File("reglas_hotel.properties");
        if (f.exists()) {
            try (java.io.FileInputStream fis = new java.io.FileInputStream(f)) { p.load(fis); } catch (Exception ignored) {}
        }
        return p;
    }

    private static java.time.LocalTime parseHora(String s, int defHour) {
        try { return java.time.LocalTime.parse(s.trim()); } catch (Exception e) { return java.time.LocalTime.of(defHour, 0); }
    }

    private static BigDecimal parsePct(String s, BigDecimal def) {
        try { return new BigDecimal(s.trim()).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP); } catch (Exception e) { return def; }
    }

    private String earlyCharge(Connection c,int id,java.time.LocalDateTime scheduled,BigDecimal rate)throws SQLException {
        var now=java.time.LocalDateTime.now();if(!now.toLocalDate().equals(scheduled.toLocalDate())||rate.signum()<=0)return "";
        var reglas = cargarReglas();
        var horaIn = parseHora(reglas.getProperty("checkin.hora", "15:00"), 15);
        var pct = parsePct(reglas.getProperty("recargo.checkin_anticipado", "25"), new BigDecimal("0.25"));
        long minutes=java.time.Duration.between(now,now.toLocalDate().atTime(horaIn)).toMinutes();if(minutes<=60)return minutes>0?"Entrada dentro del horario de cortesía; sin recargo.":"";
        BigDecimal amount=rate.multiply(minutes<=180?pct:BigDecimal.ONE).setScale(2,RoundingMode.HALF_UP);
        addAutomaticCharge(c,id,"Recargo early check-in",amount,"Cargo automático por entrada anticipada.");
        return "Se agregó un recargo de entrada anticipada de "+amount.toPlainString()+".";
    }
    private String checkoutCharges(Connection c,int id,java.time.LocalDateTime scheduledEntry,java.time.LocalDateTime scheduledExit,java.time.LocalDateTime checkin,BigDecimal rate)throws SQLException {
        if(rate.signum()<=0)return "";var now=java.time.LocalDateTime.now();StringBuilder note=new StringBuilder();
        var reglas = cargarReglas();
        var horaOut = parseHora(reglas.getProperty("checkout.hora", "12:00"), 12);
        var pctOut = parsePct(reglas.getProperty("recargo.checkout_tardio", "30"), new BigDecimal("0.30"));
        if(checkin!=null&&checkin.toLocalDate().equals(now.toLocalDate())){addAutomaticCharge(c,id,"Penalización salida mismo día",rate,"Cargo automático por salida el mismo día del check-in.");note.append("Se agregó cargo de salida el mismo día: ").append(rate.toPlainString()).append(". ");}
        long extraDays=java.time.temporal.ChronoUnit.DAYS.between(scheduledExit.toLocalDate(),now.toLocalDate());long delay=java.time.Duration.between(now.toLocalDate().atTime(horaOut),now).toMinutes();
        if(extraDays<0)return note.toString().trim();BigDecimal amount=rate.multiply(BigDecimal.valueOf(Math.max(0,extraDays)));
        if(extraDays==0){if(delay<=60)return note.toString().trim();amount=rate.multiply(delay<=180?pctOut:BigDecimal.ONE);}
        else if(delay>60)amount=amount.add(rate.multiply(delay<=180?pctOut:BigDecimal.ONE));
        amount=amount.setScale(2,RoundingMode.HALF_UP);
        if(amount.signum()>0){addAutomaticCharge(c,id,"Recargo late check-out",amount,"Cargo automático por salida tardía.");note.append("Se agregó recargo de salida tardía: ").append(amount.toPlainString()).append(".");}
        return note.toString().trim();
    }
    private void addAutomaticCharge(Connection c,int reserva,String name,BigDecimal amount,String description)throws SQLException {
        int serviceId=0;try(PreparedStatement s=c.prepareStatement("SELECT id_servicio FROM servicios WHERE nombre_servicio=? LIMIT 1")){s.setString(1,name);try(ResultSet r=s.executeQuery()){if(r.next())serviceId=r.getInt(1);}}
        if(serviceId==0)try(PreparedStatement s=c.prepareStatement("INSERT INTO servicios(nombre_servicio,descripcion,precio,activo) VALUES(?,?,1,1)",Statement.RETURN_GENERATED_KEYS)){s.setString(1,name);s.setString(2,description);s.executeUpdate();try(ResultSet r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("No se pudo crear el servicio de recargo.");serviceId=r.getInt(1);}}
        try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM detalle_servicios WHERE id_reserva=? AND id_servicio=? LIMIT 1")){s.setInt(1,reserva);s.setInt(2,serviceId);try(ResultSet r=s.executeQuery()){if(r.next())return;}}
        try(PreparedStatement s=c.prepareStatement("INSERT INTO detalle_servicios(id_reserva,id_servicio,cantidad,precio_unitario,subtotal,fecha_registro) VALUES(?,?,1,?,?,NOW())")){s.setInt(1,reserva);s.setInt(2,serviceId);s.setBigDecimal(3,amount);s.setBigDecimal(4,amount);s.executeUpdate();}
    }

    public List<ServicioFila> servicios(boolean soloActivos)throws SQLException {
        String sql="SELECT id_servicio,nombre_servicio,descripcion,precio,activo FROM servicios"+(soloActivos?" WHERE activo=1":"")+" ORDER BY nombre_servicio";
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){List<ServicioFila> out=new ArrayList<>();while(r.next())out.add(new ServicioFila(r.getInt(1),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getBoolean(5)));return out;}
    }
    public void guardarServicio(ServicioFila x)throws SQLException {
        if(x.nombre()==null||!x.nombre().trim().matches("[\\p{L} ]{2,80}"))throw new IllegalArgumentException("El nombre del servicio es obligatorio y solo acepta letras y espacios.");
        if(x.precio()==null||x.precio().signum()<=0||x.precio().compareTo(new BigDecimal("1000000"))>=0||x.precio().scale()>2)throw new IllegalArgumentException("El precio debe ser mayor a cero y tener hasta 2 decimales.");
        if(x.descripcion()!=null&&x.descripcion().length()>255)throw new IllegalArgumentException("La descripción no puede superar 255 caracteres.");
        String exists="SELECT COUNT(*) FROM servicios WHERE LOWER(nombre_servicio)=LOWER(?) AND id_servicio<>?";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(exists)){s.setString(1,x.nombre().trim());s.setInt(2,x.id());try(ResultSet r=s.executeQuery()){r.next();if(r.getInt(1)>0)throw new IllegalArgumentException("Ya existe un servicio con ese nombre.");}}
        String sql=x.id()==0?"INSERT INTO servicios(nombre_servicio,descripcion,precio,activo) VALUES(?,?,?,1)":"UPDATE servicios SET nombre_servicio=?,descripcion=?,precio=?,activo=? WHERE id_servicio=?";
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){s.setString(1,x.nombre().trim());if(x.descripcion()==null||x.descripcion().isBlank())s.setNull(2,java.sql.Types.VARCHAR);else s.setString(2,x.descripcion().trim());s.setBigDecimal(3,x.precio());if(x.id()!=0){s.setBoolean(4,x.activo());s.setInt(5,x.id());}s.executeUpdate();}
    }
    public void eliminarServicio(int id)throws SQLException {try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("DELETE FROM servicios WHERE id_servicio=?")){s.setInt(1,id);s.executeUpdate();}catch(SQLException ex){if(ex.getErrorCode()==1451)throw new IllegalArgumentException("Este servicio ya tiene consumos registrados y no se puede eliminar.");throw ex;}}
    public List<ReservaFila> reservasActivas()throws SQLException {String q=RESERVA_SELECT+"WHERE er.nombre_estado IN ('Pendiente','Confirmada','En curso') ORDER BY r.id_reserva DESC";try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(q)){List<ReservaFila> out=new ArrayList<>();while(r.next())out.add(mapReserva(r));return out;}}
    public List<ReservaFila> reservasAlojadas()throws SQLException {String q=RESERVA_SELECT+"WHERE er.nombre_estado='En curso' ORDER BY r.fecha_hora_checkin,r.id_reserva";try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(q)){List<ReservaFila> out=new ArrayList<>();while(r.next())out.add(mapReserva(r));return out;}}
    public List<Consumo> consumos(int reserva)throws SQLException {String q="SELECT ds.id_detalle_servicio,ds.id_reserva,s.nombre_servicio,ds.cantidad,ds.precio_unitario,ds.subtotal,ds.fecha_registro FROM detalle_servicios ds JOIN servicios s ON s.id_servicio=ds.id_servicio WHERE ds.id_reserva=? ORDER BY ds.fecha_registro DESC";try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(q)){s.setInt(1,reserva);try(ResultSet r=s.executeQuery()){List<Consumo> out=new ArrayList<>();while(r.next())out.add(new Consumo(r.getInt(1),r.getInt(2),r.getString(3),r.getInt(4),r.getBigDecimal(5),r.getBigDecimal(6),r.getTimestamp(7).toLocalDateTime()));return out;}}}
    public void agregarConsumo(int reserva,int servicio,int cantidad)throws SQLException {if(cantidad<1||cantidad>100)throw new IllegalArgumentException("La cantidad debe estar entre 1 y 100.");try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{try(PreparedStatement s=c.prepareStatement("SELECT r.id_reserva FROM reservas r JOIN estados_reserva e ON e.id_estado_reserva=r.id_estado_reserva WHERE r.id_reserva=? AND e.nombre_estado='En curso' FOR UPDATE")){s.setInt(1,reserva);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("Solo puedes agregar consumos a una estadía que ya tenga Check-in.");}}BigDecimal precio;try(PreparedStatement s=c.prepareStatement("SELECT precio FROM servicios WHERE id_servicio=? AND activo=1")){s.setInt(1,servicio);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("El servicio seleccionado ya no está activo.");precio=r.getBigDecimal(1);}}try(PreparedStatement s=c.prepareStatement("INSERT INTO detalle_servicios(id_reserva,id_servicio,cantidad,precio_unitario,subtotal,fecha_registro) VALUES(?,?,?,?,?,NOW())")){s.setInt(1,reserva);s.setInt(2,servicio);s.setInt(3,cantidad);s.setBigDecimal(4,precio);s.setBigDecimal(5,precio.multiply(BigDecimal.valueOf(cantidad)).setScale(2,RoundingMode.HALF_UP));s.executeUpdate();}c.commit();}catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}finally{c.setAutoCommit(true);}}}
    public void quitarConsumo(int id)throws SQLException {try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{String sql="DELETE ds FROM detalle_servicios ds JOIN reservas r ON r.id_reserva=ds.id_reserva JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva WHERE ds.id_detalle_servicio=? AND er.nombre_estado='En curso'";try(PreparedStatement s=c.prepareStatement(sql)){s.setInt(1,id);if(s.executeUpdate()!=1)throw new IllegalArgumentException("Solo se pueden quitar consumos de una estadía que siga en curso.");}c.commit();}catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}finally{c.setAutoCommit(true);}}}

    public List<Saldo> reservasConSaldo()throws SQLException {
        List<ReservaFila> reservas;
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(RESERVA_SELECT+"WHERE er.nombre_estado<>'Cancelada' ORDER BY r.id_reserva DESC")){
            reservas=new ArrayList<>();while(r.next())reservas.add(mapReserva(r));
        }
        Map<Integer,BigDecimal> pagosPorReserva=new LinkedHashMap<>();
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id_reserva,IFNULL(SUM(monto),0) pagado FROM pagos GROUP BY id_reserva")){
            while(r.next())pagosPorReserva.put(r.getInt(1),r.getBigDecimal(2));
        }
        List<Saldo> out=new ArrayList<>();
        for(ReservaFila reserva:reservas){
            BigDecimal pagado=pagosPorReserva.getOrDefault(reserva.id(),BigDecimal.ZERO);
            BigDecimal pendiente=reserva.total().subtract(pagado).max(BigDecimal.ZERO).setScale(2,RoundingMode.HALF_UP);
            if(pendiente.signum()>0)out.add(new Saldo(reserva.id(),reserva.cliente(),reserva.total(),pagado,pendiente,reserva.estado()));
        }
        return out;
    }
    public List<Opcion> metodosPago()throws SQLException {try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id_metodo_pago,nombre_metodo FROM metodos_pago ORDER BY nombre_metodo")){List<Opcion> out=new ArrayList<>();while(r.next())out.add(new Opcion(r.getInt(1),r.getString(2)));return out;}}
    public List<PagoFila> pagosRecientes()throws SQLException {String q="SELECT p.id_pago,p.id_reserva,CONCAT(c.nombre,' ',c.apellido) cliente,p.fecha_pago,p.monto,m.nombre_metodo FROM pagos p JOIN metodos_pago m ON m.id_metodo_pago=p.id_metodo_pago JOIN reservas r ON r.id_reserva=p.id_reserva JOIN clientes c ON c.id_cliente=r.id_cliente ORDER BY p.fecha_pago DESC";try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(q)){List<PagoFila> out=new ArrayList<>();while(r.next())out.add(new PagoFila(r.getInt(1),r.getInt(2),r.getString(3),r.getTimestamp(4).toLocalDateTime(),r.getBigDecimal(5),r.getString(6)));return out;}}
    public List<CuentaBanco> cuentasBanco()throws SQLException {try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id_cuenta,banco,tipo_cuenta,numero_cuenta FROM cuentas_banco WHERE activa=1 ORDER BY banco")){List<CuentaBanco> out=new ArrayList<>();while(r.next())out.add(new CuentaBanco(r.getInt(1),r.getString(2),r.getString(3),r.getString(4)));return out;}catch(SQLException ex){if(ex.getErrorCode()==1146)return List.of();throw ex;}}
    public BigDecimal registrarPago(int reserva,int metodo,int usuario,DetallePago detalle)throws SQLException {try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{
        try(PreparedStatement s=c.prepareStatement("SELECT id_reserva FROM reservas WHERE id_reserva=? FOR UPDATE")){s.setInt(1,reserva);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("No se encontró la reserva.");}}
        BigDecimal total;try(PreparedStatement s=c.prepareStatement(RESERVA_SELECT+"WHERE r.id_reserva=?")){s.setInt(1,reserva);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("No se encontró la cuenta de esta reserva.");total=mapReserva(r).total();}}
        BigDecimal pagado;try(PreparedStatement s=c.prepareStatement("SELECT IFNULL(SUM(monto),0) FROM pagos WHERE id_reserva=?")){s.setInt(1,reserva);try(ResultSet r=s.executeQuery()){r.next();pagado=r.getBigDecimal(1);}}
        BigDecimal saldo=total.subtract(pagado);if(saldo.signum()<=0)throw new IllegalArgumentException("La reserva ya no tiene saldo pendiente.");
        if(metodo<=0)throw new IllegalArgumentException("Selecciona un método de pago.");
        String methodName;try(PreparedStatement s=c.prepareStatement("SELECT nombre_metodo FROM metodos_pago WHERE id_metodo_pago=?")){s.setInt(1,metodo);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("El método de pago seleccionado no existe.");methodName=r.getString(1).trim().toLowerCase();}}
        BigDecimal recibido=detalle==null?null:detalle.recibido(),cambio=BigDecimal.ZERO;String last4=null,titular=null,vence=null,aut=null,banco=null,cuenta=null,referencia=null;
        if(methodName.equals("efectivo")){if(recibido==null||recibido.scale()>2||recibido.compareTo(new BigDecimal("1000000"))>=0||recibido.compareTo(saldo)<0)throw new IllegalArgumentException("El efectivo recibido debe cubrir el saldo y tener hasta 2 decimales.");cambio=recibido.subtract(saldo).setScale(2,RoundingMode.HALF_UP);}
        else if(methodName.startsWith("tarjeta")){String number=detalle==null?"":safe(detailNumber(detalle));titular=detalle==null?"":safe(detalle.titular());vence=detalle==null?"":safe(detalle.vencimiento());aut=detalle==null?"":safe(detalle.autorizacion());
            if(!number.matches("\\d{16}"))throw new IllegalArgumentException("El número de tarjeta debe tener 16 dígitos.");last4=number.substring(12);
            if(!passesLuhn(number))throw new IllegalArgumentException("El número de tarjeta no es válido.");
            if(!titular.matches("[\\p{L} .'-]{2,50}"))throw new IllegalArgumentException("El titular solo debe contener letras y espacios.");
            if(!vence.matches("(0[1-9]|1[0-2])/\\d{2}"))throw new IllegalArgumentException("El vencimiento debe tener formato MM/AA.");int month=Integer.parseInt(vence.substring(0,2)),year=2000+Integer.parseInt(vence.substring(3));LocalDate today=LocalDate.now();if(year<today.getYear()||(year==today.getYear()&&month<today.getMonthValue()))throw new IllegalArgumentException("La tarjeta está vencida.");
            if(!aut.matches("[A-Za-z0-9]{3,12}"))throw new IllegalArgumentException("El código de autorización debe tener entre 3 y 12 letras o números.");
        } else if(methodName.equals("transferencia")){if(detalle==null||detalle.cuenta()==null)throw new IllegalArgumentException("Selecciona la cuenta bancaria del hotel.");
            referencia=safe(detalle.referencia());if(!referencia.matches("[A-Za-z0-9-]{4,20}"))throw new IllegalArgumentException("La referencia debe tener entre 4 y 20 letras, números o guiones.");
            try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM pagos WHERE transferencia_referencia=? LIMIT 1")){s.setString(1,referencia);try(ResultSet r=s.executeQuery()){if(r.next())throw new IllegalArgumentException("Esta referencia de transferencia ya fue registrada.");}}
            banco=detalle.cuenta().banco();cuenta=detalle.cuenta().numero();}
        BigDecimal finalCambio=cambio,finalRecibido=recibido;String finalLast4=last4,finalTitular=titular,finalVence=vence,finalAut=aut,finalBanco=banco,finalCuenta=cuenta,finalRef=referencia;
        String full="INSERT INTO pagos(id_reserva,fecha_pago,monto,id_metodo_pago,id_usuario_registro,justificacion_excedente,monto_recibido,cambio,tarjeta_ultimos4,tarjeta_titular,tarjeta_vencimiento,tarjeta_autorizacion,transferencia_banco,transferencia_cuenta,transferencia_referencia) VALUES(?,NOW(),?,?,?,NULL,?,?,?,?,?,?,?,?,?)";
        try(PreparedStatement s=c.prepareStatement(full)){s.setInt(1,reserva);s.setBigDecimal(2,saldo);s.setInt(3,metodo);s.setInt(4,usuario);s.setBigDecimal(5,finalRecibido==null?BigDecimal.ZERO:finalRecibido);s.setBigDecimal(6,finalCambio);setNullString(s,7,finalLast4);setNullString(s,8,finalTitular);setNullString(s,9,finalVence);setNullString(s,10,finalAut);setNullString(s,11,finalBanco);setNullString(s,12,finalCuenta);setNullString(s,13,finalRef);s.executeUpdate();}
        catch(SQLException ex){if(ex.getErrorCode()!=1054)throw ex;try(PreparedStatement s=c.prepareStatement("INSERT INTO pagos(id_reserva,fecha_pago,monto,id_metodo_pago,id_usuario_registro,justificacion_excedente) VALUES(?,NOW(),?,?,?,NULL)")){s.setInt(1,reserva);s.setBigDecimal(2,saldo);s.setInt(3,metodo);s.setInt(4,usuario);s.executeUpdate();}}
        c.commit();return cambio;
    }catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException re)throw re;throw new SQLException(ex);}finally{c.setAutoCommit(true);}}}

    public List<Opcion> roles()throws SQLException {try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id_rol,nombre_rol FROM roles ORDER BY nombre_rol")){List<Opcion> out=new ArrayList<>();while(r.next())out.add(new Opcion(r.getInt(1),r.getString(2)));return out;}}
    public List<UsuarioFila> usuarios()throws SQLException {String q="SELECT u.id_usuario,u.nombre_usuario,CONCAT_WS(' ',u.primer_nombre,u.segundo_nombre,u.primer_apellido,u.segundo_apellido) nombre_completo,u.correo_electronico,u.id_rol,r.nombre_rol,u.activo FROM usuarios u JOIN roles r ON r.id_rol=u.id_rol ORDER BY u.primer_nombre";try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(q)){List<UsuarioFila> out=new ArrayList<>();while(r.next())out.add(new UsuarioFila(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getInt(5),r.getString(6),r.getBoolean(7)));return out;}}
    public void guardarUsuario(UsuarioFila u,char[] password)throws SQLException {
        if(u.username()==null||!u.username().matches("[A-Za-z0-9._-]{4,20}"))throw new IllegalArgumentException("El usuario debe tener 4 a 20 caracteres: letras, números, punto, guion o guion bajo.");
        if(u.nombre()==null||!u.nombre().trim().matches("[\\p{L} '\\-]{2,100}"))throw new IllegalArgumentException("Escribe un nombre completo válido.");
        if(u.correo()!=null&&!u.correo().isBlank()&&!u.correo().trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))throw new IllegalArgumentException("El correo no tiene un formato válido.");
        if(u.correo()!=null&&u.correo().length()>80)throw new IllegalArgumentException("El correo no puede superar 80 caracteres.");
        if(u.rolId()<=0)throw new IllegalArgumentException("Selecciona un rol.");
        if(u.id()==0){String problem=PasswordPolicy.problem(password);if(problem!=null)throw new IllegalArgumentException(problem);}
        if(u.id()!=0&&password!=null&&password.length>0){String problem=PasswordPolicy.problem(password);if(problem!=null)throw new IllegalArgumentException(problem);}
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("SELECT COUNT(*) FROM usuarios WHERE nombre_usuario=? AND id_usuario<>?")){s.setString(1,u.username().trim());s.setInt(2,u.id());try(ResultSet r=s.executeQuery()){r.next();if(r.getInt(1)>0)throw new IllegalArgumentException("Ya existe ese nombre de usuario.");}}
        String[] names=u.nombre().trim().split("\\s+",2);String first=names[0],last=names.length>1?names[1]:"";
        if(first.length()>50||last.length()>50)throw new IllegalArgumentException("Nombre y apellido deben tener hasta 50 caracteres cada uno.");
        if(u.id()==0){String q="INSERT INTO usuarios(nombre_usuario,contrasena_hash,primer_nombre,primer_apellido,correo_electronico,id_rol,activo) VALUES(?,?,?,?,?,?,1)";try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(q)){s.setString(1,u.username().trim());s.setString(2,BCrypt.hashpw(new String(password),BCrypt.gensalt(11)));s.setString(3,first);s.setString(4,last);if(u.correo()==null||u.correo().isBlank())s.setNull(5,java.sql.Types.VARCHAR);else s.setString(5,u.correo().trim());s.setInt(6,u.rolId());s.executeUpdate();}}
        else {String q="UPDATE usuarios SET primer_nombre=?,primer_apellido=?,correo_electronico=?,id_rol=?,activo=? WHERE id_usuario=?";try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(q)){s.setString(1,first);s.setString(2,last);if(u.correo()==null||u.correo().isBlank())s.setNull(3,java.sql.Types.VARCHAR);else s.setString(3,u.correo().trim());s.setInt(4,u.rolId());s.setBoolean(5,u.activo());s.setInt(6,u.id());s.executeUpdate();}if(password!=null&&password.length>0)try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("UPDATE usuarios SET contrasena_hash=? WHERE id_usuario=?")){s.setString(1,BCrypt.hashpw(new String(password),BCrypt.gensalt(11)));s.setInt(2,u.id());s.executeUpdate();}}
    }
    public void cambiarEstadoUsuario(int id,boolean activo)throws SQLException {try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("UPDATE usuarios SET activo=? WHERE id_usuario=?")){s.setBoolean(1,activo);s.setInt(2,id);if(s.executeUpdate()==0)throw new IllegalArgumentException("No se encontró el usuario.");}}
    private static String detailNumber(DetallePago d){return d.numeroTarjeta()==null?"":d.numeroTarjeta().replaceAll("\\D","");}
    private static boolean passesLuhn(String digits){int sum=0;boolean doubleDigit=false;for(int i=digits.length()-1;i>=0;i--){int n=digits.charAt(i)-'0';if(doubleDigit){n*=2;if(n>9)n-=9;}sum+=n;doubleDigit=!doubleDigit;}return sum%10==0;}
    private static String safe(String s){return s==null?"":s.trim();}
    private static void setNullString(PreparedStatement s,int index,String value)throws SQLException{if(value==null||value.isBlank())s.setNull(index,java.sql.Types.VARCHAR);else s.setString(index,value);}

    public Indicadores reporte(LocalDate desde,LocalDate hasta)throws SQLException {
        if(desde==null||hasta==null||hasta.isBefore(desde))throw new IllegalArgumentException("Revisa el rango de fechas.");
        int rooms=0,avail=0,reserved=0,occupied=0,maintenance=0;
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT nombre_estado,cantidad FROM vista_resumen_habitaciones")){while(r.next()){int n=r.getInt(2);rooms+=n;switch(r.getString(1)){case "Disponible"->avail=n;case "Reservada"->reserved=n;case "Ocupada"->occupied=n;case "En mantenimiento","Pendiente de limpieza"->maintenance+=n;}}}
        int count;try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("SELECT COUNT(*) FROM reservas WHERE fecha_entrada<=? AND fecha_salida>?")){s.setDate(1,Date.valueOf(hasta));s.setDate(2,Date.valueOf(desde));try(ResultSet r=s.executeQuery()){r.next();count=r.getInt(1);}}
        BigDecimal revenue,roomsBill,servicesBill;
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("SELECT IFNULL(SUM(monto),0) FROM pagos WHERE DATE(fecha_pago) BETWEEN ? AND ?")){s.setDate(1,Date.valueOf(desde));s.setDate(2,Date.valueOf(hasta));try(ResultSet r=s.executeQuery()){r.next();revenue=r.getBigDecimal(1);}}
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("SELECT IFNULL(SUM(dr.subtotal_habitacion),0) FROM detalle_reserva dr JOIN reservas r ON r.id_reserva=dr.id_reserva JOIN estados_reserva e ON e.id_estado_reserva=r.id_estado_reserva WHERE e.nombre_estado<>'Cancelada' AND DATE(COALESCE(r.fecha_hora_checkout,r.fecha_salida)) BETWEEN ? AND ?")){s.setDate(1,Date.valueOf(desde));s.setDate(2,Date.valueOf(hasta));try(ResultSet r=s.executeQuery()){r.next();roomsBill=r.getBigDecimal(1);}}
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("SELECT IFNULL(SUM(subtotal),0) FROM detalle_servicios WHERE DATE(fecha_registro) BETWEEN ? AND ?")){s.setDate(1,Date.valueOf(desde));s.setDate(2,Date.valueOf(hasta));try(ResultSet r=s.executeQuery()){r.next();servicesBill=r.getBigDecimal(1);}}
        long nights=0;
        LocalDate hastaExclusivo=hasta.plusDays(1);
        try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("SELECT IFNULL(SUM(DATEDIFF(LEAST(r.fecha_salida,?),GREATEST(r.fecha_entrada,?))),0) FROM reservas r JOIN estados_reserva e ON e.id_estado_reserva=r.id_estado_reserva JOIN detalle_reserva dr ON dr.id_reserva=r.id_reserva WHERE e.nombre_estado<>'Cancelada' AND r.fecha_entrada<? AND r.fecha_salida>?")){
            s.setDate(1,Date.valueOf(hastaExclusivo));s.setDate(2,Date.valueOf(desde));s.setDate(3,Date.valueOf(hastaExclusivo));s.setDate(4,Date.valueOf(desde));try(ResultSet r=s.executeQuery()){r.next();nights=r.getLong(1);}
        }
        long days=java.time.temporal.ChronoUnit.DAYS.between(desde,hasta)+1;BigDecimal occupancy=rooms==0||days<=0?BigDecimal.ZERO:BigDecimal.valueOf(nights).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf((long)rooms*days),1,RoundingMode.HALF_UP);
        return new Indicadores(rooms,avail,reserved,occupied,maintenance,count,revenue,roomsBill,servicesBill,occupancy);
    }
}
