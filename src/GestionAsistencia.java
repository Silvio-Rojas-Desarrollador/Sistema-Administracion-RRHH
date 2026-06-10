import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.List;

/**
 * Módulo Profesional: Gestión de Asistencia (HRMS).
 * Control de puntualidad, presentismo y marcas de tiempo inmutables.
 */
public class GestionAsistencia {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";

    /**
     * Orquesta el flujo de asistencia desde el CLI.
     * @param conn Conexión activa provista por el orquestador central.
     * @return true si desea permanecer en el módulo, false para volver al menú principal.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        System.out.println(CIAN + "==================================================" + RESET);
        System.out.println(CIAN + "    --- MÓDULO DE CONTROL DE ASISTENCIA ---" + RESET);
        System.out.println(CIAN + "==================================================" + RESET);
        System.out.println("1. Registrar Entrada (Clock-In)");
        System.out.println("2. Registrar Salida (Clock-Out)");
        System.out.println("3. Justificar Ausencia");
        System.out.println("4. Volver al Menú Principal");
        System.out.println(CIAN + "==================================================" + RESET);
        System.out.print("Seleccione una acción: ");

        String seleccion = sc.nextLine().trim();
        if (seleccion.equals("4")) return false;

        // Validación de flujo
        if (!seleccion.equals("1") && !seleccion.equals("2") && !seleccion.equals("3")) {
            System.out.println("[!] Opción inválida.");
            return true; 
        }

        if (seleccion.equals("1") || seleccion.equals("2") || seleccion.equals("3")) {
            List<String> cargos = new ArrayList<>();
            String sqlCargos = "SELECT DISTINCT profesion FROM trabajadores WHERE estado = 'ACTIVO' ORDER BY profesion ASC;";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sqlCargos)) {
                String modoDesc = seleccion.equals("1") ? "Entrada" : (seleccion.equals("2") ? "Salida" : "Ausencia");
                System.out.println(CIAN + "\n--- Selección de Cargo para " + modoDesc + " ---" + RESET);
                int i = 1;
                while (rs.next()) {
                    String p = rs.getString("profesion");
                    cargos.add(p);
                    System.out.println(i + ". " + p);
                    i++;
                }
                if (cargos.isEmpty()) {
                    System.out.println(ROJO + "[!] No hay trabajadores registrados." + RESET);
                    return true;
                }
                System.out.print("Seleccione una opción: ");
                int op = Integer.parseInt(sc.nextLine().trim());
                mostrarVistaPreviaFiltrada(conn, cargos.get(op - 1));
            } catch (Exception e) {
                System.out.println(ROJO + "[!] Selección de cargo inválida o error de datos." + RESET);
                return true;
            }
        }

        int trabajadorId = -1;
        while (trabajadorId == -1) {
            System.out.print("Ingrese ID del Trabajador (o 'B' para buscar por nombre / 'S' para volver): ");
            String entrada = sc.nextLine().trim();

            if (entrada.equalsIgnoreCase("S")) return true;

            if (entrada.equalsIgnoreCase("B")) {
                System.out.print("Ingrese el nombre o parte del nombre a buscar: ");
                buscarPorNombre(conn, sc.nextLine().trim());
                continue;
            }

            try {
                int idTemp = Integer.parseInt(entrada);
                String sql = "SELECT nombres, profesion FROM trabajadores WHERE id = ? AND estado = 'ACTIVO';";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, idTemp);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            trabajadorId = idTemp;
                            System.out.println(AMARILLO + "\n[TRABAJADOR SELECCIONADO]" + RESET);
                            System.out.println("------------------------------------------------------------");
                            System.out.printf("%-3s | %-25s | %-20s%n", "ID", "Nombres", "Profesión");
                            System.out.println("------------------------------------------------------------");
                            System.out.printf("%-3d | %-25s | %-20s%n",
                                    trabajadorId, rs.getString("nombres"), rs.getString("profesion"));
                            System.out.println("------------------------------------------------------------\n");
                        } else {
                            System.out.println(ROJO + "[!] El ID ingresado no existe o no está activo." + RESET);
                        }
                    }
                }
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Error: Ingrese un ID numérico o use 'B' para buscar." + RESET);
            }
        }

        try {
            switch (seleccion) {
                case "1":
                    registrarMarca(conn, trabajadorId, "PRESENTE", "ENTRADA");
                    break;
                case "2":
                    registrarMarca(conn, trabajadorId, "PRESENTE", "SALIDA");
                    break;
                case "3":
                    System.out.print("Motivo de ausencia (AUSENTE, TARDANZA, PERMISO): ");
                    String motivo = sc.nextLine().toUpperCase();
                    registrarMarca(conn, trabajadorId, motivo, "AUSENCIA");
                    break;
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] No se pudo registrar la marca.");
            throw e; 
        }
        return true; // Permanecer en el módulo para otra marca
    }

    /**
     * Muestra una lista simplificada de trabajadores para facilitar la selección de ID.
     */
    private void mostrarVistaPrevia(Connection conn) throws SQLException {
        String sql = "SELECT id, nombres, profesion FROM trabajadores WHERE estado = 'ACTIVO';";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("\n[Vista Previa] Personal Registrado:");
            System.out.println("------------------------------------------------------------");
            System.out.printf("%-3s | %-25s | %-20s%n", "ID", "Nombres", "Profesión");
            System.out.println("------------------------------------------------------------");

            while (rs.next()) {
                System.out.printf("%-3d | %-25s | %-20s%n",
                        rs.getInt("id"), rs.getString("nombres"), rs.getString("profesion"));
            }
            System.out.println("------------------------------------------------------------\n");
        }
    }

    /**
     * Muestra una lista de trabajadores filtrada por cargo.
     */
    private void mostrarVistaPreviaFiltrada(Connection conn, String profesion) throws SQLException {
        String sql = "SELECT id, nombres, profesion FROM trabajadores WHERE profesion = ? AND estado = 'ACTIVO';";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, profesion);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println(AMARILLO + "\n[Vista Previa] Personal: " + profesion + RESET);
                System.out.println("------------------------------------------------------------");
                System.out.printf("%-3s | %-25s | %-20s%n", "ID", "Nombres", "Profesión");
                System.out.println("------------------------------------------------------------");
                while (rs.next()) {
                    System.out.printf("%-3d | %-25s | %-20s%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getString("profesion"));
                }
                System.out.println("------------------------------------------------------------\n");
            }
        }
    }

    /**
     * Realiza una búsqueda de trabajadores por nombre para facilitar la identificación.
     */
    private void buscarPorNombre(Connection conn, String filtro) throws SQLException {
        String sql = "SELECT id, nombres, profesion FROM trabajadores WHERE nombres LIKE ? AND estado = 'ACTIVO';";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + filtro + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println(AMARILLO + "\n[Resultados de Búsqueda]" + RESET);
                System.out.println("------------------------------------------------------------");
                System.out.printf("%-3s | %-25s | %-20s%n", "ID", "Nombres", "Profesión");
                System.out.println("------------------------------------------------------------");
                boolean hayResultados = false;
                while (rs.next()) {
                    hayResultados = true;
                    System.out.printf("%-3d | %-25s | %-20s%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getString("profesion"));
                }
                if (!hayResultados) System.out.println("No se encontraron coincidencias para: " + filtro);
                System.out.println("------------------------------------------------------------\n");
            }
        }
    }

    /**
     * Verifica la existencia física del trabajador en la tabla maestra.
     */
    private boolean verificarExistenciaTrabajador(Connection conn, int id) throws SQLException {
        String sql = "SELECT id FROM trabajadores WHERE id = ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Capa Núcleo (Core Logic): Procesa la marca en la base de datos.
     * Diseñado para ser invocado tanto por CLI como por GUI.
     */
    public void registrarMarca(Connection conn, int trabajadorId, String estado, String tipo) throws SQLException {
        // 1. Validación de integridad proactiva (Capa de Resiliencia)
        if (!verificarExistenciaTrabajador(conn, trabajadorId)) {
            throw new SQLException("Operación abortada: El ID " + trabajadorId + " no existe en el sistema.");
        }

        String fechaActual = LocalDate.now().toString();
        String horaActual = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        
        String sql;
        if (tipo.equals("ENTRADA")) {
            sql = "INSERT INTO asistencias (trabajador_id, fecha, hora_entrada, estado) VALUES (?, ?, ?, ?);";
        } else if (tipo.equals("SALIDA")) {
            // Intentamos actualizar la salida del registro de hoy, o creamos uno nuevo si no existe entrada
            sql = "UPDATE asistencias SET hora_salida = ? WHERE trabajador_id = ? AND fecha = ?;";
        } else {
            sql = "INSERT INTO asistencias (trabajador_id, fecha, estado) VALUES (?, ?, ?);";
        }

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (tipo.equals("ENTRADA")) {
                pstmt.setInt(1, trabajadorId);
                pstmt.setString(2, fechaActual);
                pstmt.setString(3, horaActual);
                pstmt.setString(4, estado);
            } else if (tipo.equals("SALIDA")) {
                pstmt.setString(1, horaActual);
                pstmt.setInt(2, trabajadorId);
                pstmt.setString(3, fechaActual);
            } else {
                pstmt.setInt(1, trabajadorId);
                pstmt.setString(2, fechaActual);
                pstmt.setString(3, estado);
            }

            int filas = pstmt.executeUpdate();
            if (filas > 0) {
                System.out.println("[Módulo: Asistencia] Marca de " + tipo + " registrada con éxito para ID: " + trabajadorId);
            } else {
                throw new SQLException("No se encontró registro de entrada previo para hoy o ID inexistente.");
            }
        }
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'GestionAsistencia' en modo autónomo.");
        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            // Asegurar integridad en modo aislamiento
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
            }
            try {
                new GestionAsistencia().ejecutar(conn);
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