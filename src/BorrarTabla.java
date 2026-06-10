import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Submódulo de Eliminación (Delete) - Estándar MIT.
 * Implementa la remoción atómica de registros con validación previa.
 */
public class BorrarTabla {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";

    /**
     * Orquesta la eliminación de un trabajador.
     * Imprime el estado actual de la tabla y solicita el ID para ejecutar el DELETE.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        // 1. Visualización previa interna (Independencia total de otros módulos)
        String sqlConsulta = "SELECT id, nombres, edad, salario, profesion, antiguedad_meses, estado FROM trabajadores;";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sqlConsulta)) {

            System.out.println("\n[Módulo: BorrarTabla] Estado actual de la base de datos:");
            System.out.println("---------------------------------------------------------------------------------------------------");
            System.out.printf("%-3s | %-20s | %-4s | %-10s | %-20s | %-16s | %-8s%n", 
                              "ID", "Nombres", "Edad", "Salario", "Profesión", "Antigüedad", "Estado");
            System.out.println("---------------------------------------------------------------------------------------------------");

            while (rs.next()) {
                System.out.printf("%-3d | %-20s | %-4d | %-10.2f | %-20s | %-10d meses | %-8s%n",
                        rs.getInt("id"), rs.getString("nombres"), rs.getInt("edad"),
                        rs.getDouble("salario"), rs.getString("profesion"), rs.getInt("antiguedad_meses"), rs.getString("estado"));
            }
            System.out.println("---------------------------------------------------------------------------------------------------\n");
        }

        Scanner sc = new Scanner(System.in);
        int id = -1;
        while (id == -1) {
            System.out.println(CIAN + "--- Módulo de Eliminación de Registros ---" + RESET);
            System.out.println("1. Buscar trabajador por ID");
            System.out.println("2. Buscar por nombre");
            System.out.println("3. Salir");
            System.out.print("Seleccione una opción: ");
            String subMenuOp = sc.nextLine().trim();

            if (subMenuOp.equals("1")) {
                System.out.print("Ingrese el ID del trabajador que desea ELIMINAR: ");
                try {
                    id = Integer.parseInt(sc.nextLine().trim());
                } catch (NumberFormatException e) {
                    System.err.println(ROJO + "[!] Error: Ingrese un ID numérico válido." + RESET);
                }
            } else if (subMenuOp.equals("2")) {
                System.out.print("Ingrese el nombre o parte del nombre a buscar: ");
                buscarTrabajadorPorNombre(conn, sc.nextLine().trim());
            } else if (subMenuOp.equals("3")) {
                return false;
            } else {
                System.out.println(ROJO + "[!] Opción inválida." + RESET);
            }
        }

        String sqlDelete = "DELETE FROM trabajadores WHERE id = ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlDelete)) {
            pstmt.setInt(1, id);
            int filasAfectadas = pstmt.executeUpdate();
            if (filasAfectadas > 0) {
                System.out.println(VERDE + "[Módulo: BorrarTabla] Registro ID " + id + " eliminado con éxito." + RESET);
            } else {
                System.err.println(ROJO + "[!] No se encontró ningún registro con el ID: " + id + RESET);
            }
        }
        return true;
    }

    private void buscarTrabajadorPorNombre(Connection conn, String filtro) throws SQLException {
        String sql = "SELECT id, nombres, edad, salario, profesion, antiguedad_meses FROM trabajadores WHERE nombres LIKE ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + filtro + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n[Resultados de Búsqueda]");
                System.out.println("----------------------------------------------------------------------------------");
                System.out.printf("%-3s | %-20s | %-4s | %-10s | %-20s | %-10s%n", 
                                  "ID", "Nombres", "Edad", "Salario", "Profesión", "Antigüedad");
                System.out.println("----------------------------------------------------------------------------------");
                boolean hayResultados = false;
                while (rs.next()) {
                    hayResultados = true;
                    System.out.printf("%-3d | %-20s | %-4d | %-10.2f | %-20s | %-10d meses%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getInt("edad"),
                            rs.getDouble("salario"), rs.getString("profesion"), rs.getInt("antiguedad_meses"));
                }
                if (!hayResultados) System.out.println("No se encontraron coincidencias para: " + filtro);
                System.out.println("----------------------------------------------------------------------------------\n");
            }
        }
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio Aislado)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'BorrarTabla' en modo autónomo.");

        try {
            Class.forName("org.sqlite.JDBC");

            try (Connection conn = DriverManager.getConnection(URL)) {
                conn.setAutoCommit(false); // Gobernanza ACID

                try {
                    BorrarTabla modulo = new BorrarTabla();
                    modulo.ejecutar(conn);
                    
                    System.out.print("¿Desea confirmar la eliminación definitiva en disco? (s/n): ");
                    Scanner confirm = new Scanner(System.in);
                    if (confirm.nextLine().equalsIgnoreCase("s")) {
                        conn.commit();
                        System.out.println("[Aislamiento] Transacción confirmada. Datos borrados.");
                    } else {
                        conn.rollback();
                        System.out.println("[Aislamiento] Rollback ejecutado. Los datos permanecen intactos.");
                    }
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                }
            }
        } catch (ClassNotFoundException e) {
            System.err.println("[Error] Driver JDBC no detectado.");
        } catch (SQLException e) {
            System.err.println(String.format("[Aislamiento - Error Crítico] %s", e.getMessage()));
        }
    }
}