import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

/**
 * Orquestador Central de Resiliencia Industrial.
 * Implementa bucles de control y gestión de excepciones para evitar el cierre prematuro del sistema.
 */
public class Central {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";

    public static void main(String[] args) {
        System.out.println("=== SISTEMA DE GESTIÓN TRANSACCIONAL (MODO RESILIENTE) ===");
        
        try {
            // Registro dinámico del driver JDBC
            Class.forName("org.sqlite.JDBC");

            try (Connection conn = DriverManager.getConnection(URL);
                 Scanner sc = new Scanner(System.in)) {
                
                // Desactivamos auto-commit para control ACID estricto
                conn.setAutoCommit(false);

                // Activar integridad referencial (Foreign Keys) en la sesión actual
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("PRAGMA foreign_keys = ON;");
                }

                boolean sistemaActivo = true;

                while (sistemaActivo) {
                    limpiarConsola();
                    mostrarMenu();
                    String opcion = sc.nextLine().trim();

                    if (opcion.equals("11")) {
                        sistemaActivo = false;
                        limpiarConsola();
                        System.out.println(ROJO + "[INFO] Cerrando conexión y saliendo del sistema..." + RESET);
                        continue;
                    }

                    try {
                        boolean enModulo = true;
                        while (enModulo) {
                            limpiarConsola();
                            // Despacho de módulos: cada uno retorna false para salir al menú principal
                            switch (opcion) {
                                case "1": enModulo = new CrearTabla().ejecutar(conn); break;
                                case "2": enModulo = new CargarTabla().ejecutar(conn); break;
                                case "3": enModulo = new LeerTabla().ejecutar(conn); break;
                                case "4": enModulo = new EditarTabla().ejecutar(conn); break;
                                case "5": enModulo = new BorrarTabla().ejecutar(conn); break;
                                case "6": enModulo = new GestionAsistencia().ejecutar(conn); break;
                                case "7": enModulo = new LiquidacionNomina().ejecutar(conn); break;
                                case "8": enModulo = new ControlVacaciones().ejecutar(conn); break;
                                case "9": enModulo = new AuditoriaLegajos().ejecutar(conn); break;
                                case "10": enModulo = new EntradaSalida().ejecutar(conn); break;
                                default:
                                    System.out.println("[!] Opción no reconocida.");
                                    enModulo = false;
                                    break;
                            }
                            
                            if (enModulo) {
                                conn.commit();
                                System.out.println("\n[ACID] Operación parcial consolidada. Presione ENTER para continuar en el módulo...");
                                sc.nextLine();
                            }
                        }
                        
                        conn.commit(); // Consolidación final al salir del módulo

                    } catch (Exception e) {
                        // Captura cualquier error (SQL, Formato, IO) para evitar el cierre
                        conn.rollback();
                        System.err.println("\n[ERROR CRÍTICO EVITADO]");
                        System.err.println("Causa: " + e.getMessage());
                        System.err.println("La transacción ha sido revertida. El sistema permanece estable.\n");
                    }

                    System.out.println("\nPresione ENTER para continuar...");
                    sc.nextLine();
                }
            }
        } catch (ClassNotFoundException e) {
            System.err.println("[FATAL] El driver JDBC no se encuentra en el Classpath.");
        } catch (SQLException e) {
            System.err.println("[FATAL] Error de acceso a datos: " + e.getMessage());
        }
    }

    private static void mostrarMenu() {
        System.out.println(CIAN + "\n=========================================================" + RESET);
        System.out.println("                 PANEL DE CONTROL CRUD                   ");
        System.out.println(CIAN + "=========================================================" + RESET);
        System.out.println("1. Inicializar Esquema (Crear Tabla)");
        System.out.println("2. Registrar Trabajador");
        System.out.println("3. Reporte General (Leer)");
        System.out.println("4. Modificar Registro (Editar)");
        System.out.println("5. Eliminar Registro (Borrar)");
        System.out.println(AMARILLO + "6. Control de Asistencia (HRMS)" + RESET);
        System.out.println(AMARILLO + "7. Liquidación de Nómina (Payroll)" + RESET);
        System.out.println(AMARILLO + "8. Control de Vacaciones (Time-Off)" + RESET);
        System.out.println(AMARILLO + "9. Auditoría y Legajos (Compliance)" + RESET);
        System.out.println(AMARILLO + "10. Reporte de Asistencia (Logs)" + RESET);
        System.out.println(CIAN + "=========================================================" + RESET);
        System.out.println(ROJO + "11. Salir" + RESET);
        System.out.println(CIAN + "=========================================================" + RESET);
        System.out.print("Seleccione una opción: ");
    }

    /**
     * Ejecuta la limpieza de la terminal según el sistema operativo.
     */
    public static void limpiarConsola() {
        try {
            if (System.getProperty("os.name").contains("Windows")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        } catch (Exception e) {
            // Error silencioso para no interrumpir la ejecución industrial
        }
    }
}