import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Submódulo de Lectura (Read) - Estándar MIT.
 * Implementa la recuperación de registros optimizada mediante el uso de índices.
 */
public class LeerTabla {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";

    /**
     * Ejecuta la consulta de todos los trabajadores.
     * @param conn Conexión activa provista por el orquestador central.
     * @throws SQLException Si ocurre un error en la capa de acceso a datos.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        String sql = "SELECT id, nombres, edad, salario, profesion, antiguedad_meses, estado FROM trabajadores;";

        // Uso de Statement para consultas estáticas sin parámetros
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println(AMARILLO + "\n[Módulo: LeerTabla] Reporte de Personal:" + RESET);
            System.out.println(CIAN + "-------------------------------------------------------------------------------------------------------" + RESET);
            System.out.printf("%-3s | %-20s | %-4s | %-15s | %-20s | %-16s | %-8s%n", 
                              "ID", "Nombres", "Edad", "Salario", "Profesión", "Antigüedad", "Estado");
            System.out.println(CIAN + "-------------------------------------------------------------------------------------------------------" + RESET);

            boolean hayRegistros = false;
            while (rs.next()) {
                hayRegistros = true;
                String estado = rs.getString("estado");
                // Aplicar resaltado: Rojo para INACTIVO y Verde para ACTIVO
                String estadoColorido = (estado != null && estado.equalsIgnoreCase("INACTIVO")) 
                                        ? ROJO + estado + RESET : VERDE + (estado != null ? estado : "ACTIVO") + RESET;

                System.out.printf("%-3d | %-20s | %-4d | %-15.2f | %-20s | %-10d meses | %-17s%n",
                        rs.getInt("id"),
                        rs.getString("nombres"),
                        rs.getInt("edad"),
                        rs.getDouble("salario"),
                        rs.getString("profesion"),
                        rs.getInt("antiguedad_meses"),
                        estadoColorido);
            }

            if (!hayRegistros) {
                System.out.println("[!] La tabla se encuentra vacía.");
            }
            System.out.println(CIAN + "-------------------------------------------------------------------------------------------------------\n" + RESET);
        }
        return false; // Vuelve al menú tras mostrar el reporte
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio Aislado)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'LeerTabla' en modo autónomo.");

        try {
            // Carga por reflexión para asegurar compatibilidad con entornos legacy
            Class.forName("org.sqlite.JDBC");

            try (Connection conn = DriverManager.getConnection(URL)) {
                // Mantenemos la política de control transaccional manual
                conn.setAutoCommit(false);

                try {
                    LeerTabla modulo = new LeerTabla();
                    modulo.ejecutar(conn);

                    // En lecturas, commit asegura la liberación de locks de lectura si el nivel de aislamiento lo requiere
                    conn.commit();
                    System.out.println("[Aislamiento] Consulta finalizada y locks liberados.");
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