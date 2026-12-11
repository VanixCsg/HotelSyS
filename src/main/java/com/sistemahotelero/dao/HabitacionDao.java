package com.sistemahotelero.dao;

import com.sistemahotelero.config.Database;
import com.sistemahotelero.model.Habitacion;
import java.sql.*;
import java.util.*;

public class HabitacionDao {
    public record Opcion(int id,String nombre){@Override public String toString(){return nombre;}}
    public List<Opcion> tipos()throws SQLException{return opciones("SELECT id_tipo_habitacion,nombre_tipo FROM tipos_habitacion ORDER BY nombre_tipo");}
    public List<Opcion> estados()throws SQLException{return opciones("SELECT id_estado_habitacion,nombre_estado FROM estados_habitacion ORDER BY id_estado_habitacion");}
    private List<Opcion> opciones(String sql)throws SQLException{try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){List<Opcion> out=new ArrayList<>();while(r.next())out.add(new Opcion(r.getInt(1),r.getString(2)));return out;}}
    public List<Habitacion> listar()throws SQLException{String sql="SELECT h.id_habitacion,h.numero_habitacion,h.id_tipo_habitacion,t.nombre_tipo,h.capacidad,h.precio_noche,h.id_estado_habitacion,e.nombre_estado,h.descripcion FROM habitaciones h JOIN tipos_habitacion t ON t.id_tipo_habitacion=h.id_tipo_habitacion JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion ORDER BY h.numero_habitacion";try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){List<Habitacion> out=new ArrayList<>();while(r.next())out.add(new Habitacion(r.getInt(1),r.getString(2),r.getInt(3),r.getString(4),r.getInt(5),r.getBigDecimal(6),r.getInt(7),r.getString(8),r.getString(9)));return out;}}
    public void guardar(Habitacion h)throws SQLException{boolean nuevo=h.id()==0;String sql=nuevo?"INSERT INTO habitaciones(numero_habitacion,id_tipo_habitacion,capacidad,precio_noche,id_estado_habitacion,descripcion) VALUES(?,?,?,?,?,?)":"UPDATE habitaciones SET numero_habitacion=?,id_tipo_habitacion=?,capacidad=?,precio_noche=?,id_estado_habitacion=?,descripcion=? WHERE id_habitacion=?";try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement(sql)){s.setString(1,h.numero());s.setInt(2,h.tipoId());s.setInt(3,h.capacidad());s.setBigDecimal(4,h.precio());s.setInt(5,h.estadoId());s.setString(6,h.descripcion());if(!nuevo)s.setInt(7,h.id());s.executeUpdate();}}
    public void eliminar(int id)throws SQLException{
        if(id<=0)throw new IllegalArgumentException("Selecciona una habitación válida.");
        try(Connection c=Database.getConnection()){
            c.setAutoCommit(false);
            try{
                String state=null;
                try(PreparedStatement s=c.prepareStatement("SELECT e.nombre_estado FROM habitaciones h JOIN estados_habitacion e ON e.id_estado_habitacion=h.id_estado_habitacion WHERE h.id_habitacion=? FOR UPDATE")){
                    s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(r.next())state=r.getString(1);}
                }
                if(state==null)throw new IllegalArgumentException("La habitación ya no existe.");
                if("Ocupada".equalsIgnoreCase(state)||"Reservada".equalsIgnoreCase(state))throw new IllegalArgumentException("No se puede eliminar una habitación ocupada o reservada.");
                try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM detalle_reserva WHERE id_habitacion=? LIMIT 1")){
                    s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(r.next())throw new IllegalArgumentException("La habitación tiene reservas asociadas y debe conservarse en el historial.");}
                }
                try(PreparedStatement s=c.prepareStatement("DELETE FROM habitaciones WHERE id_habitacion=?")){
                    s.setInt(1,id);if(s.executeUpdate()==0)throw new IllegalArgumentException("La habitación ya no existe.");
                }
                c.commit();
            }catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;if(ex instanceof RuntimeException runtime)throw runtime;throw new SQLException(ex);}
            finally{c.setAutoCommit(true);}
        }catch(SQLException ex){if(ex.getErrorCode()==1451)throw new IllegalArgumentException("Esta habitación está vinculada a otros registros y no se puede eliminar.");throw ex;}
    }
}
