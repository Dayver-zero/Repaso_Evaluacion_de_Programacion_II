import java.sql.*;
import java.time.LocalDate;


public class Conexion {

    private static final String URL = "jdbc:mysql://localhost:3306/gestion_de_biblioteca";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // MÉTODO PARA INSERTAR UN LIBRO
    public static boolean insertarLibro(String titulo, String autor, int anio, boolean disponible) {
        String sql = "INSERT INTO libros (titulo, autor, anio, disponible) VALUES (?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, titulo);
            ps.setString(2, autor);
            ps.setInt(3, anio);
            ps.setBoolean(4, disponible);

            int filas = ps.executeUpdate();
            return filas > 0;

        } catch (SQLException e) {
            System.out.println("Error al insertar libro: " + e.getMessage());
            return false;
        }
    }
    public static boolean insertarUsuario(String nombre, String correo, String telefono) {
    String sql = "INSERT INTO usuarios (nombre, correo, telefono) VALUES (?, ?, ?)";

    try (Connection conn = getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {

        ps.setString(1, nombre);
        ps.setString(2, correo);
        ps.setString(3, telefono);

        int filas = ps.executeUpdate();
        return filas > 0;

    } catch (SQLException e) {
        System.out.println("Error al insertar usuario: " + e.getMessage());
        return false;
    }
}

    //
    
    public static boolean modificarLibro(int id, String titulo, String autor, int anio, boolean disponible) {
    String sql = "UPDATE libros SET titulo = ?, autor = ?, anio = ?, disponible = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, titulo);
            ps.setString(2, autor);
            ps.setInt(3, anio);
            ps.setBoolean(4, disponible);
            ps.setInt(5, id); // WHERE id = ?

            int filas = ps.executeUpdate();
            return filas > 0;

        } catch (SQLException e) {
            System.out.println("Error al modificar libro: " + e.getMessage());
            return false;
        }
    }
    
    //Modificar usuarios
   public static boolean modificarUsuario(int id, String nombre, String correo, String telefono) {
    String sql = "UPDATE usuarios SET nombre = ?, correo = ?, telefono = ? WHERE id = ?";

    try (Connection conn = getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {

        
        ps.setString(1, nombre);
        ps.setString(2, correo);
        ps.setString(3, telefono);
        ps.setInt(4, id);
        

        int filas = ps.executeUpdate();
        return filas > 0; // true si actualizó alguna fila

    } catch (SQLException e) {
        System.out.println("Error al modificar usuario: " + e.getMessage());
        return false;
    }
}
    
    //
    
    public static boolean eliminarLibro(int id) {
        String sql = "DELETE FROM libros WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id); // WHERE id = ?

            int filas = ps.executeUpdate();
            return filas > 0;

        } catch (SQLException e) {
            System.out.println("Error al eliminar libro: " + e.getMessage());
            return false;
        }
    }
    
    //Eliminar usuario
    public static boolean eliminarUsuario(int id) {
    String sql = "DELETE FROM usuarios WHERE id = ?";

    try (Connection conn = getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {

        ps.setInt(1, id); // asignamos el ID al placeholder

        int filas = ps.executeUpdate();
        return filas > 0; // true si se eliminó alguna fila

    } catch (SQLException e) {
        System.out.println("Error al eliminar usuario: " + e.getMessage());
        return false;
    }
    }
    
    //Prestamo
public static boolean registrarPrestamo(int idUsuario, int idLibro) {
    String sqlCount = "SELECT COUNT(*) FROM prestamos WHERE id_usuario = ? AND fecha_devolucion IS NULL";
    String sqlInsert = "INSERT INTO prestamos (id_usuario, id_libro, fecha_prestamo) VALUES (?, ?, ?)";
    String sqlUpdateLibro = "UPDATE libros SET disponible = false WHERE id = ? AND disponible = true";

    try (Connection conn = getConnection()) {
        conn.setAutoCommit(false); // Iniciar una transacción

        // 1. Verificar la disponibilidad del libro
        try (PreparedStatement psUpdate = conn.prepareStatement(sqlUpdateLibro)) {
            psUpdate.setInt(1, idLibro);
            int filasActualizadas = psUpdate.executeUpdate();
            if (filasActualizadas == 0) {
                conn.rollback();
                System.out.println("El libro no está disponible.");
                return false;
            }
        }
        
        // 2. Contar cuántos préstamos activos tiene el usuario
        try (PreparedStatement psCount = conn.prepareStatement(sqlCount)) {
            psCount.setInt(1, idUsuario);
            ResultSet rs = psCount.executeQuery();
            if (rs.next()) {
                int prestamosActivos = rs.getInt(1);
                if (prestamosActivos >= 3) {
                    conn.rollback(); // Deshacer los cambios de la transacción
                    System.out.println("El usuario ya tiene 3 préstamos activos.");
                    return false;
                }
            }
        }

        // 3. Insertar el registro del préstamo
        try (PreparedStatement psInsert = conn.prepareStatement(sqlInsert)) {
            psInsert.setInt(1, idUsuario);
            psInsert.setInt(2, idLibro);
            psInsert.setDate(3, Date.valueOf(LocalDate.now()));
            psInsert.executeUpdate();
        }

        conn.commit(); // Confirmar la transacción
        return true;

    } catch (SQLException e) {
        System.out.println("Error al registrar préstamo: " + e.getMessage());
        try {
            if (getConnection() != null) {
                getConnection().rollback(); // Deshacer en caso de error
            }
        } catch (SQLException ex) {
            System.out.println("Error al hacer rollback: " + ex.getMessage());
        }
        return false;
    }
}


    // Registrar devolución
    public static boolean registrarDevolucion(int idLibro) {
        String sqlUpdateLibro = "UPDATE libros SET disponible = true WHERE id = ?";
        String sqlUpdatePrestamo = "UPDATE prestamos SET fecha_devolucion = ? WHERE id_libro = ? AND fecha_devolucion IS NULL";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            // 1. Actualizar libro a disponible
            try (PreparedStatement psLibro = conn.prepareStatement(sqlUpdateLibro)) {
                psLibro.setInt(1, idLibro);
                int filasLibro = psLibro.executeUpdate();
                if (filasLibro == 0) {
                    conn.rollback();
                    return false; // libro no encontrado o ya disponible
                }
            }

            // 2. Registrar fecha de devolución
            try (PreparedStatement psPrestamo = conn.prepareStatement(sqlUpdatePrestamo)) {
                psPrestamo.setDate(1, Date.valueOf(LocalDate.now()));
                psPrestamo.setInt(2, idLibro);
                psPrestamo.executeUpdate();
            }

            conn.commit();
            return true;

        } catch (SQLException e) {
            System.out.println("Error al registrar devolución: " + e.getMessage());
            return false;
        }
    }
    
    ///////
    
    
    
}






