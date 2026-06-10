import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Scanner;

/**
 * Módulo Profesional: Control de Vacaciones.
 * Gestiona el derecho, uso y estados de las licencias anuales por antigüedad.
 */
public class ControlVacaciones {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";

    /**
     * Orquesta el flujo de gestión de vacaciones desde el CLI.
     * @param conn Conexión activa provista por el orquestador central.
     * @throws SQLException Si hay errores de integridad o acceso.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        boolean enModulo = true;

        while (enModulo) {
            Central.limpiarConsola();
            System.out.println(CIAN + "\n--- GESTIÓN DE VACACIONES (TIME-OFF) ---" + RESET);
            System.out.println("1. Otorgar vacación");
            System.out.println("2. Reporte de vacaciones por trabajador");
            System.out.println("3. Reporte global de vacaciones");
            System.out.println("4. Registrar inicio de goce");
            System.out.println("5. Volver al Menú Principal");
            System.out.print(CIAN + "Seleccione una opción: " + RESET);

            String opcion = sc.nextLine().trim();

            switch (opcion) {
                case "1":
                    flujoOtorgarVacacion(conn, sc);
                    break;
                case "2":
                    mostrarReportePorTrabajador(conn, sc);
                    break;
                case "3":
                    mostrarReporteGlobal(conn, sc);
                    break;
                case "4":
                    registrarInicioGoce(conn, sc);
                    break;
                case "5":
                    enModulo = false;
                    break;
                default:
                    System.out.println(ROJO + "[!] Opción no reconocida." + RESET);
                    System.out.println("Presione ENTER para continuar...");
                    sc.nextLine();
            }
        }
        return false;
    }

    private void flujoOtorgarVacacion(Connection conn, Scanner sc) throws SQLException {
        System.out.println(AMARILLO + "\n--- ASIGNACIÓN DE DERECHO A VACACIONES ---" + RESET);
        mostrarVistaPrevia(conn);

        int trabajadorId = -1;
        int antiguedadMeses = 0;

        // Bucle de selección con soporte para búsqueda (UX Mejorada)
        while (trabajadorId == -1) {
            System.out.print(CIAN + "Ingrese ID del Trabajador (o 'B' buscar / 'S' salir): " + RESET);
            String entrada = sc.nextLine().trim();

            if (entrada.equalsIgnoreCase("S")) return;

            if (entrada.equalsIgnoreCase("B")) {
                System.out.print("Ingrese el nombre a buscar: ");
                buscarTrabajadorPorNombre(conn, sc.nextLine().trim());
                continue;
            }

            try {
                trabajadorId = Integer.parseInt(entrada);
                String sql = "SELECT nombres, profesion, antiguedad_meses FROM trabajadores WHERE id = ? AND estado = 'ACTIVO';";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, trabajadorId);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            antiguedadMeses = rs.getInt("antiguedad_meses");
                            System.out.println(AMARILLO + "\n[TRABAJADOR SELECCIONADO]" + RESET);
                            System.out.println(CIAN + "------------------------------------------------------------" + RESET);
                            System.out.printf("%-3s | %-20s | %-25s | %-10s%n", "ID", "Nombres", "Profesión", "Antigüedad");
                            System.out.println(CIAN + "------------------------------------------------------------" + RESET);
                            System.out.printf("%-3d | %-20s | %-25s | %-10d m%n", trabajadorId, rs.getString("nombres"), rs.getString("profesion"), antiguedadMeses);
                            System.out.println(CIAN + "------------------------------------------------------------\n" + RESET);
                        } else {
                            System.out.println(ROJO + "[!] El ID no existe o el trabajador está INACTIVO." + RESET);
                            trabajadorId = -1;
                        }
                    }
                }
            } catch (NumberFormatException e) {
                System.err.println("[!] Error: Ingrese un ID numérico o 'B'.");
            }
        }

        try {
            int anioActual = LocalDate.now().getYear();
            System.out.print("Año devengado [" + anioActual + "]: ");
            String anioStr = sc.nextLine().trim();
            int anio = anioStr.isEmpty() ? anioActual : Integer.parseInt(anioStr);

            // Cálculo automático de días según antigüedad (Lógica Industrial)
            int diasDerecho = calcularDiasVacaciones(antiguedadMeses);
            
            System.out.println("\n[INFO] Antigüedad detectada: " + antiguedadMeses + " meses.");
            System.out.println("[INFO] Días de derecho calculados: " + diasDerecho);
            
            System.out.print("¿Confirmar asignación de vacaciones? (s/n): ");
            if (sc.nextLine().equalsIgnoreCase("s")) {
                registrarVacaciones(conn, trabajadorId, anio, diasDerecho);
            } else {
                System.out.println(ROJO + "[!] Operación cancelada." + RESET);
            }
        } catch (NumberFormatException e) {
            System.err.println(ROJO + "[Error] Formato de año inválido." + RESET);
            System.out.println(ROJO + "[Error] Formato de año inválido." + RESET);
            System.out.println("Presione ENTER para continuar...");
            sc.nextLine();
        }
    }

    private int obtenerAntiguedad(Connection conn, int id) throws SQLException {
        String sql = "SELECT antiguedad_meses FROM trabajadores WHERE id = ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt("antiguedad_meses");
                else throw new SQLException("ID de trabajador inexistente.");
            }
        }
    }

    private int calcularDiasVacaciones(int meses) {
        int anios = meses / 12;
        if (anios < 1) return 0;
        if (anios < 5) return 12;
        if (anios < 10) return 15;
        if (anios < 20) return 20;
        return 30;
    }

    private void buscarTrabajadorPorNombre(Connection conn, String filtro) throws SQLException {
        String sql = "SELECT id, nombres, profesion, antiguedad_meses FROM trabajadores WHERE nombres LIKE ? AND estado = 'ACTIVO';";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + filtro + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println(AMARILLO + "\n[Resultados de Búsqueda]" + RESET);
                System.out.println(CIAN + "-------------------------------------------------------------------" + RESET);
                System.out.printf("%-3s | %-20s | %-25s | %-10s%n", "ID", "Nombre", "Profesión", "Antigüedad");
                System.out.println(CIAN + "-------------------------------------------------------------------" + RESET);
                while (rs.next()) {
                    System.out.printf("%-3d | %-20s | %-25s | %-10d m%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getString("profesion"), rs.getInt("antiguedad_meses"));
                }
                System.out.println(CIAN + "-------------------------------------------------------------------\n" + RESET);
            }
        }
    }

    public void registrarVacaciones(Connection conn, int id, int anio, int dias) throws SQLException {
        String sql = "INSERT INTO vacaciones (trabajador_id, anio_devengado, dias_derecho, estado) VALUES (?, ?, ?, 'PENDIENTE');";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setInt(2, anio);
            pstmt.setInt(3, dias);
            pstmt.executeUpdate();
            System.out.println("[Módulo: Vacaciones] Registro de derecho anual creado exitosamente.");
        }
    }

    private void mostrarVistaPrevia(Connection conn) throws SQLException {
        String sql = "SELECT id, nombres, profesion, antiguedad_meses FROM trabajadores WHERE estado = 'ACTIVO';";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println(CIAN + "-------------------------------------------------------------------" + RESET);
            System.out.printf("%-3s | %-20s | %-25s | %-10s%n", "ID", "Nombre", "Profesión", "Antigüedad");
            System.out.println(CIAN + "-------------------------------------------------------------------" + RESET);
            while (rs.next()) {
                System.out.printf("%-3d | %-20s | %-25s | %-10d m%n",
                        rs.getInt("id"), rs.getString("nombres"), rs.getString("profesion"), rs.getInt("antiguedad_meses"));
            }
            System.out.println(CIAN + "-------------------------------------------------------------------" + RESET);
        }
    }

    private void mostrarReportePorTrabajador(Connection conn, Scanner sc) throws SQLException {
        System.out.println(AMARILLO + "\n--- CONSULTA DE HISTORIAL POR TRABAJADOR ---" + RESET);
        mostrarVistaPrevia(conn);

        int trabajadorId = -1;
        while (trabajadorId == -1) {
            System.out.print(CIAN + "Ingrese ID del Trabajador (o 'B' buscar / 'S' salir): " + RESET);
            String entrada = sc.nextLine().trim();

            if (entrada.equalsIgnoreCase("S")) return;

            if (entrada.equalsIgnoreCase("B")) {
                System.out.print("Ingrese el nombre a buscar: ");
                buscarTrabajadorPorNombre(conn, sc.nextLine().trim());
                continue;
            }

            try {
                trabajadorId = Integer.parseInt(entrada);
                String sqlCheck = "SELECT nombres FROM trabajadores WHERE id = ?;";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlCheck)) {
                    pstmt.setInt(1, trabajadorId);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (!rs.next()) {
                            System.out.println(ROJO + "[!] El ID ingresado no existe." + RESET);
                            trabajadorId = -1;
                        } else {
                            System.out.println(VERDE + "[OK] Historial de: " + rs.getString("nombres") + RESET);
                        }
                    }
                }
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Error: Formato de ID inválido." + RESET);
            }
        }

        String sql = "SELECT anio_devengado, dias_derecho, dias_usados, estado FROM vacaciones WHERE trabajador_id = ? ORDER BY anio_devengado DESC;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, trabajadorId);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println(AMARILLO + "\n[ESTADO DE VACACIONES ACUMULADAS]" + RESET);
                System.out.println(CIAN + "----------------------------------------------------------------------------" + RESET);
                System.out.printf("%-10s | %-12s | %-10s | %-12s | %-12s%n", "Año", "Días Ley", "Usados", "Restantes", "Estado");
                System.out.println(CIAN + "----------------------------------------------------------------------------" + RESET);
                
                boolean hayDatos = false;
                while (rs.next()) {
                    hayDatos = true;
                    int derecho = rs.getInt("dias_derecho");
                    int usados = rs.getInt("dias_usados");
                    int restantes = derecho - usados;
                    System.out.printf("%-10d | %-12d | %-10d | %-12d | %-12s%n",
                            rs.getInt("anio_devengado"), derecho, usados, restantes, rs.getString("estado"));
                }
                
                if (!hayDatos) System.out.println(ROJO + "No se registran asignaciones para este trabajador." + RESET);
                System.out.println(CIAN + "----------------------------------------------------------------------------\n" + RESET);
            }
        }
        System.out.println("Presione ENTER para continuar...");
        sc.nextLine();
    }

    private void mostrarReporteGlobal(Connection conn, Scanner sc) throws SQLException {
        String sql = "SELECT t.nombres, v.anio_devengado, v.dias_derecho, v.dias_usados, v.estado " +
                     "FROM vacaciones v " +
                     "JOIN trabajadores t ON v.trabajador_id = t.id " +
                     "ORDER BY v.estado DESC, v.anio_devengado DESC;";

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println(AMARILLO + "\n--- REPORTE GLOBAL DE ESTADO DE VACACIONES ---" + RESET);
            System.out.println(CIAN + "--------------------------------------------------------------------------------------------" + RESET);
            System.out.printf("%-20s | %-6s | %-10s | %-8s | %-10s | %-12s%n", 
                              "Trabajador", "Año", "Derecho", "Usados", "Restantes", "Estado");
            System.out.println(CIAN + "--------------------------------------------------------------------------------------------" + RESET);

            boolean hayDatos = false;
            while (rs.next()) {
                hayDatos = true;
                int derecho = rs.getInt("dias_derecho");
                int usados = rs.getInt("dias_usados");
                int restantes = derecho - usados;
                
                System.out.printf("%-20s | %-6d | %-10d | %-8d | %-10d | %-12s%n",
                        rs.getString("nombres"), 
                        rs.getInt("anio_devengado"), 
                        derecho, usados, restantes, 
                        rs.getString("estado"));
            }

            if (!hayDatos) System.out.println(ROJO + "No existen registros de vacaciones cargados en el sistema." + RESET);
            System.out.println(CIAN + "--------------------------------------------------------------------------------------------\n" + RESET);
        }
        System.out.println("Presione ENTER para continuar...");
        sc.nextLine();
    }

    private void registrarInicioGoce(Connection conn, Scanner sc) throws SQLException {
        System.out.println(AMARILLO + "\n--- REGISTRO DE INICIO DE GOCE DE VACACIONES ---" + RESET);
        mostrarVistaPrevia(conn);

        int trabajadorId = -1;
        while (trabajadorId == -1) {
            System.out.print(CIAN + "Ingrese ID del Trabajador (o 'B' buscar / 'S' salir): " + RESET);
            String entrada = sc.nextLine().trim();
            if (entrada.equalsIgnoreCase("S")) return;
            if (entrada.equalsIgnoreCase("B")) {
                System.out.print("Ingrese el nombre a buscar: ");
                buscarTrabajadorPorNombre(conn, sc.nextLine().trim());
                continue;
            }
            try {
                trabajadorId = Integer.parseInt(entrada);
                if (!verificarExistenciaTrabajador(conn, trabajadorId)) {
                    System.out.println(ROJO + "[!] El ID no existe." + RESET);
                    trabajadorId = -1;
                }
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] ID inválido." + RESET);
            }
        }

        // Listar registros disponibles (Pendientes o en curso)
        String sqlList = "SELECT id, anio_devengado, dias_derecho, dias_usados, estado FROM vacaciones " +
                         "WHERE trabajador_id = ? AND estado IN ('PENDIENTE', 'DISFRUTANDO') ORDER BY anio_devengado ASC;";
        
        int regId = -1;
        int saldoDisponible = 0;

        try (PreparedStatement pstmt = conn.prepareStatement(sqlList)) {
            pstmt.setInt(1, trabajadorId);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println(AMARILLO + "\n[PERIODOS DISPONIBLES]" + RESET);
                System.out.println("------------------------------------------------------------------");
                System.out.printf("%-5s | %-10s | %-12s | %-10s | %-12s%n", "ID_REG", "Año", "Derecho", "Usados", "Estado");
                System.out.println("------------------------------------------------------------------");
                boolean hayDatos = false;
                while (rs.next()) {
                    hayDatos = true;
                    System.out.printf("%-5d | %-10d | %-12d | %-10d | %-12s%n",
                            rs.getInt("id"), rs.getInt("anio_devengado"), 
                            rs.getInt("dias_derecho"), rs.getInt("dias_usados"), rs.getString("estado"));
                }
                if (!hayDatos) {
                    System.out.println(ROJO + "No hay vacaciones pendientes para este trabajador." + RESET);
                    System.out.println("Presione ENTER para volver...");
                    sc.nextLine();
                    return;
                }
                System.out.println("------------------------------------------------------------------");
            }
        }

        System.out.print("Ingrese ID_REG del periodo a utilizar: ");
        regId = Integer.parseInt(sc.nextLine().trim());

        // Obtener saldo del registro seleccionado
        String sqlSaldo = "SELECT dias_derecho, dias_usados FROM vacaciones WHERE id = ? AND trabajador_id = ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sqlSaldo)) {
            pstmt.setInt(1, regId);
            pstmt.setInt(2, trabajadorId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    saldoDisponible = rs.getInt("dias_derecho") - rs.getInt("dias_usados");
                } else {
                    System.out.println(ROJO + "[!] Registro no encontrado." + RESET);
                    System.out.println("Presione ENTER para volver...");
                    sc.nextLine();
                    return;
                }
            }
        }

        System.out.print("Cantidad de días a disfrutar (Saldo: " + saldoDisponible + "): ");
        int diasTomar = Integer.parseInt(sc.nextLine().trim());

        if (diasTomar <= 0 || diasTomar > saldoDisponible) {
            System.out.println(ROJO + "[!] Cantidad de días inválida o superior al saldo." + RESET);
            System.out.println("Presione ENTER para volver...");
            sc.nextLine();
            return;
        }

        // Actualización transaccional del estado
        String sqlUpdate = "UPDATE vacaciones SET dias_usados = dias_usados + ?, " +
                           "estado = CASE WHEN (dias_usados + ?) >= dias_derecho THEN 'COMPLETADO' ELSE 'DISFRUTANDO' END " +
                           "WHERE id = ?;";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sqlUpdate)) {
            pstmt.setInt(1, diasTomar);
            pstmt.setInt(2, diasTomar);
            pstmt.setInt(3, regId);
            pstmt.executeUpdate();
            System.out.println(VERDE + "[ÉXITO] Goce de vacaciones registrado correctamente." + RESET);
            System.out.println("Presione ENTER para continuar...");
            sc.nextLine();
        }
    }

    private boolean verificarExistenciaTrabajador(Connection conn, int id) throws SQLException {
        String sql = "SELECT id FROM trabajadores WHERE id = ? AND estado = 'ACTIVO';";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) { return rs.next(); }
        }
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'ControlVacaciones' en modo autónomo.");
        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
            }
            try {
                new ControlVacaciones().ejecutar(conn);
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