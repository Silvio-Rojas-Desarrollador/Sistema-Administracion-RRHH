import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Módulo Profesional: Reporte de Entradas y Salidas.
 * Proporciona una vista detallada de los fichajes de asistencia cruzando datos con el personal.
 */
public class EntradaSalida {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";


    /**
     * Orquesta la visualización del reporte de asistencia.
     * @param conn Conexión activa provista por el orquestador central.
     * @throws SQLException Si falla la consulta a la base de datos.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        
        System.out.println(CIAN + "\n--- REPORTE DE ENTRADAS Y SALIDAS (ASISTENCIA) ---" + RESET);
        System.out.println("1. Ver Historial Completo");
        System.out.println("2. Filtrar por ID de Trabajador");
        System.out.println("3. Volver al Menú Principal");
        System.out.print(CIAN + "Seleccione una opción: " + RESET);
        
        String opcion = sc.nextLine().trim();
        
        if (opcion.equals("3")) {
            return false;
        } else if (opcion.equals("2")) {
            mostrarListaTrabajadores(conn);
            System.out.print("Ingrese el ID del Trabajador: ");
            try {
                int id = Integer.parseInt(sc.nextLine());
                mostrarReporte(conn, id);
            } catch (NumberFormatException e) {
                System.err.println("[!] Error: ID inválido.");
            }
        } else {
            mostrarReporte(conn, null);
        }
        return true;
    }

    /**
     * Muestra una lista de referencia de trabajadores para facilitar la selección de ID.
     * Mantiene el estándar de 25 caracteres para la columna de profesión.
     */
    private void mostrarListaTrabajadores(Connection conn) throws SQLException {
        String sql = "SELECT id, nombres, profesion FROM trabajadores;";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("\n[Referencia de Personal]");
            System.out.println("-------------------------------------------------------------------");
            System.out.printf("%-3s | %-25s | %-25s%n", "ID", "Nombres", "Profesión");
            System.out.println("-------------------------------------------------------------------");
            while (rs.next()) {
                System.out.printf("%-3d | %-25s | %-25s%n",
                        rs.getInt("id"), rs.getString("nombres"), rs.getString("profesion"));
            }
            System.out.println("-------------------------------------------------------------------\n");
        }
    }

    /**
     * Consulta y formatea el reporte utilizando un JOIN relacional.
     * Cruza la tabla 'asistencias' con 'trabajadores' para obtener nombres.
     */
    private void mostrarReporte(Connection conn, Integer trabajadorId) throws SQLException {
        String sql = "SELECT a.id, t.nombres, a.fecha, a.hora_entrada, a.hora_salida, a.estado " +
                     "FROM asistencias a " +
                     "INNER JOIN trabajadores t ON a.trabajador_id = t.id ";
        
        if (trabajadorId != null) {
            sql += "WHERE a.trabajador_id = ? ";
        }
        
        sql += "ORDER BY a.fecha DESC, a.hora_entrada DESC LIMIT 100;";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (trabajadorId != null) {
                pstmt.setInt(1, trabajadorId);
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n[Historial de Marcas]");
                System.out.println("--------------------------------------------------------------------------------------------------");
                System.out.printf("%-4s | %-25s | %-12s | %-10s | %-10s | %-10s%n", 
                                  "ID", "Nombre Trabajador", "Fecha", "Entrada", "Salida", "Estado");
                System.out.println("--------------------------------------------------------------------------------------------------");
                
                boolean hayDatos = false;
                while (rs.next()) {
                    hayDatos = true;
                    String entrada = rs.getString("hora_entrada") != null ? rs.getString("hora_entrada") : "--:--:--";
                    String salida = rs.getString("hora_salida") != null ? rs.getString("hora_salida") : "--:--:--";
                    
                    System.out.printf("%-4d | %-25s | %-12s | %-10s | %-10s | %-10s%n",
                            rs.getInt("id"),
                            rs.getString("nombres"),
                            rs.getString("fecha"),
                            entrada,
                            salida,
                            rs.getString("estado"));
                }
                
                if (!hayDatos) System.out.println(ROJO + "No se encontraron registros de asistencia." + RESET);
                System.out.println("--------------------------------------------------------------------------------------------------\n");
            }
        }
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'EntradaSalida' en modo autónomo.");
        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
            }
            try {
                new EntradaSalida().ejecutar(conn);
                conn.commit();
                System.out.println("[Aislamiento] Transacción confirmada.");
            } catch (Exception e) {
                conn.rollback();
                System.err.println("[Aislamiento] Fallo detectado: " + e.getMessage());
            }
        } catch (SQLException e) {
            System.err.println("[Error Crítico] " + e.getMessage());
        }
    }
}