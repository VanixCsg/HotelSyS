package com.sistemahotelero.dao;

import com.sistemahotelero.config.Database;
import com.sistemahotelero.model.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClienteDao {
    private static final String COLUMNS = "id_cliente,nombre,apellido,documento_identidad,nacionalidad,telefono,correo_electronico,direccion";
    public List<Cliente> buscar(String termino) throws SQLException {
        return buscar(termino, true);
    }
    public List<Cliente> buscar(String termino, boolean activos) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM clientes WHERE activo=? AND (?='' OR nombre LIKE ? OR apellido LIKE ? OR documento_identidad LIKE ?) ORDER BY apellido,nombre";
        try (Connection c=Database.getConnection(); PreparedStatement s=c.prepareStatement(sql)) {
            String texto = termino == null ? "" : termino.trim();
            String q="%"+texto+"%"; s.setBoolean(1,activos); s.setString(2,texto); s.setString(3,q); s.setString(4,q); s.setString(5,q);
            try(ResultSet r=s.executeQuery()) { List<Cliente> out=new ArrayList<>(); while(r.next()) out.add(map(r)); return out; }
        }
    }
    public void guardar(Cliente c) throws SQLException {
        boolean nuevo=c.id()==0;
        String sql=nuevo?"INSERT INTO clientes(nombre,apellido,documento_identidad,nacionalidad,telefono,correo_electronico,direccion,fecha_registro,activo) VALUES(?,?,?,?,?,?,?,NOW(),1)"
                :"UPDATE clientes SET nombre=?,apellido=?,documento_identidad=?,nacionalidad=?,telefono=?,correo_electronico=?,direccion=? WHERE id_cliente=?";
        try(Connection con=Database.getConnection();PreparedStatement s=con.prepareStatement(sql)) {
            s.setString(1,c.nombre());s.setString(2,c.apellido());s.setString(3,c.documento());s.setString(4,blankNull(c.nacionalidad()));s.setString(5,blankNull(c.telefono()));s.setString(6,blankNull(c.correo()));s.setString(7,blankNull(c.direccion()));if(!nuevo)s.setInt(8,c.id());s.executeUpdate();
        }
    }
    public void desactivar(int id) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement lock = c.prepareStatement(
                        "SELECT id_cliente FROM clientes WHERE id_cliente=? FOR UPDATE")) {
                    lock.setInt(1, id);
                    try (ResultSet r = lock.executeQuery()) {
                        if (!r.next()) throw new IllegalArgumentException("No se encontró el cliente que se desea desactivar.");
                    }
                }
                String activeReservation = "SELECT 1 FROM reservas r " +
                        "JOIN estados_reserva er ON er.id_estado_reserva=r.id_estado_reserva " +
                        "WHERE r.id_cliente=? AND er.nombre_estado IN ('Pendiente','Confirmada','En curso') LIMIT 1";
                try (PreparedStatement check = c.prepareStatement(activeReservation)) {
                    check.setInt(1, id);
                    try (ResultSet r = check.executeQuery()) {
                        if (r.next()) {
                            throw new IllegalArgumentException("No se puede desactivar este cliente porque tiene una reserva pendiente, confirmada o en curso.");
                        }
                    }
                }
                try (PreparedStatement update = c.prepareStatement(
                        "UPDATE clientes SET activo=0 WHERE id_cliente=?")) {
                    update.setInt(1, id);
                    update.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                try { c.rollback(); } catch (SQLException rollbackError) { ex.addSuppressed(rollbackError); }
                throw ex;
            }
        }
    }
    public void reactivar(int id) throws SQLException { try(Connection c=Database.getConnection();PreparedStatement s=c.prepareStatement("UPDATE clientes SET activo=1 WHERE id_cliente=?")){s.setInt(1,id);s.executeUpdate();} }
    private String blankNull(String s){return s==null||s.isBlank()?null:s.trim();}
    private Cliente map(ResultSet r)throws SQLException{return new Cliente(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8));}
}
