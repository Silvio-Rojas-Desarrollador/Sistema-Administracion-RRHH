import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Módulo Profesional: Auditoría y Legajos (Security & Compliance).
 * Proporciona trazabilidad total sobre las operaciones del sistema y el historial del personal.
 */
public class AuditoriaLegajos {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";

    /**
     * Orquesta el flujo de auditoría desde el CLI.
     * @param conn Conexión activa provista por el orquestador central.
     * @return true para permanecer en el menú de auditoría, false para salir.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        System.out.println(CIAN + "\n--- MÓDULO DE AUDITORÍA Y LEGAJOS ---" + RESET);
        System.out.println("1. Ver Historial Completo");
        System.out.println("2. Filtrar por Tabla (trabajadores/nominas/asistencias)");
        System.out.println("3. Registrar Nota Disciplinaria / Mérito");
        System.out.println("4. Documentos del Personal");
        System.out.println("5. Volver al Menú Principal");
        System.out.println(CIAN + "---------------------------------------" + RESET);
        System.out.print(CIAN + "Seleccione una acción: " + RESET);

        String seleccion = sc.nextLine().trim();

        try {
            switch (seleccion) {
                case "1":
                    mostrarLogs(conn, null);
                    break;
                case "2":
                    System.out.print("Ingrese nombre de la tabla para filtrar: ");
                    mostrarLogs(conn, sc.nextLine().trim().toLowerCase());
                    break;
                case "3":
                    registrarEventoManual(conn, sc);
                    break;
                case "4":
                    gestionarDocumentosPersonal(conn, sc);
                    break;
                case "5":
                    return false;
                default:
                    System.out.println(ROJO + "[!] Opción no reconocida." + RESET);
            }
        } catch (SQLException e) {
            System.err.println(ROJO + "[ERROR] Error en la consulta de auditoría: " + e.getMessage() + RESET);
            return false;
        }
        return true;
    }

    private void mostrarLogs(Connection conn, String tablaFiltro) throws SQLException {
        String sql = "SELECT id, operacion, tabla, referencia_id, fecha_hora, detalles FROM auditoria_logs";
        if (tablaFiltro != null && !tablaFiltro.isEmpty()) {
            sql += " WHERE tabla = ?";
        }
        sql += " ORDER BY fecha_hora DESC LIMIT 50;";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (tablaFiltro != null && !tablaFiltro.isEmpty()) {
                pstmt.setString(1, tablaFiltro);
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n[Logs de Auditoría]");
                System.out.println("----------------------------------------------------------------------------------------------------");
                System.out.printf("%-4s | %-12s | %-12s | %-4s | %-19s | %-25s%n", 
                                  "ID", "Operación", "Tabla", "Ref", "Fecha/Hora", "Detalles");
                System.out.println("----------------------------------------------------------------------------------------------------");
                
                boolean hayDatos = false;
                while (rs.next()) {
                    hayDatos = true;
                    System.out.printf("%-4d | %-12s | %-12s | %-4d | %-19s | %-25s%n",
                            rs.getInt("id"), rs.getString("operacion"), rs.getString("tabla"),
                            rs.getInt("referencia_id"), rs.getString("fecha_hora"), rs.getString("detalles"));
                }
                if (!hayDatos) System.out.println("No se encontraron registros de auditoría.");
                System.out.println("----------------------------------------------------------------------------------------------------\n");
            }
        }
    }

    private void gestionarDocumentosPersonal(Connection conn, Scanner sc) throws SQLException {
        System.out.println(AMARILLO + "\n--- CONSULTA DE LEGAJO DIGITAL ---" + RESET);
        mostrarVistaPreviaTrabajadores(conn);

        int trabajadorId = -1;
        while (trabajadorId == -1) {
            System.out.print("Ingrese ID del Trabajador para ver sus documentos (o 'B' buscar / 'S' salir): ");
            String entrada = sc.nextLine().trim();

            if (entrada.equalsIgnoreCase("S")) return;

            if (entrada.equalsIgnoreCase("B")) {
                System.out.print("Ingrese el nombre a buscar: ");
                buscarTrabajadorPorNombre(conn, sc.nextLine().trim());
                continue;
            }

            try {
                int idTemp = Integer.parseInt(entrada);
                if (verificarExistenciaTrabajador(conn, idTemp)) {
                    trabajadorId = idTemp;
                } else {
                    System.out.println(ROJO + "[!] El ID no existe o no está activo." + RESET);
                }
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Ingrese un ID numérico o 'B'." + RESET);
            }
        }

        mostrarDocumentosTrabajador(conn, trabajadorId);

        System.out.print("Ingrese ID del Documento para abrir el archivo (o 'S' para volver): ");
        String docEntrada = sc.nextLine().trim();
        if (!docEntrada.equalsIgnoreCase("S")) {
            try {
                int docId = Integer.parseInt(docEntrada);
                abrirDocumentoFisico(conn, docId);
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] ID de documento inválido." + RESET);
            }
        }
    }

    private void mostrarVistaPreviaTrabajadores(Connection conn) throws SQLException {
        String sql = "SELECT id, nombres, profesion FROM trabajadores WHERE estado = 'ACTIVO';";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("\n[Vista Previa: Personal Activo]");
            System.out.println("------------------------------------------------------------");
            System.out.printf("%-3s | %-25s | %-20s%n", "ID", "Nombres", "Profesión");
            System.out.println("------------------------------------------------------------");
            while (rs.next()) {
                System.out.printf("%-3d | %-25s | %-20s%n",
                        rs.getInt("id"), rs.getString("nombres"), rs.getString("profesion"));
            }
            System.out.println("------------------------------------------------------------");
        }
    }

    private void buscarTrabajadorPorNombre(Connection conn, String filtro) throws SQLException {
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

    private boolean verificarExistenciaTrabajador(Connection conn, int id) throws SQLException {
        String sql = "SELECT id FROM trabajadores WHERE id = ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void mostrarDocumentosTrabajador(Connection conn, int trabajadorId) throws SQLException {
        String sql = "SELECT id, nombre_archivo, tipo_documento, fecha_subida FROM documentos_legajo WHERE trabajador_id = ? ORDER BY fecha_subida DESC;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, trabajadorId);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println(AMARILLO + "\n[Documentos del Legajo - ID: " + trabajadorId + "]" + RESET);
                System.out.println(CIAN + "----------------------------------------------------------------------------------------------------" + RESET);
                System.out.printf("%-4s | %-25s | %-15s | %-19s%n", 
                                  "ID", "Nombre de Archivo", "Tipo", "Fecha de Carga");
                System.out.println(CIAN + "----------------------------------------------------------------------------------------------------" + RESET);
                
                boolean hayDatos = false;
                while (rs.next()) {
                    hayDatos = true;
                    System.out.printf("%-4d | %-25s | %-15s | %-19s%n",
                            rs.getInt("id"), rs.getString("nombre_archivo"), 
                            rs.getString("tipo_documento"), rs.getString("fecha_subida"));
                }
                if (!hayDatos) System.out.println(ROJO + "No se encontraron documentos registrados para este trabajador." + RESET);
                System.out.println(CIAN + "----------------------------------------------------------------------------------------------------\n" + RESET);
            }
        }
    }

    private void abrirDocumentoFisico(Connection conn, int docId) throws SQLException {
        String sql = "SELECT ruta_archivo FROM documentos_legajo WHERE id = ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, docId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String ruta = rs.getString("ruta_archivo");
                    File archivo = new File(ruta);
                    if (archivo.exists()) {
                        if (Desktop.isDesktopSupported()) {
                            try {
                                Desktop.getDesktop().open(archivo);
                                System.out.println(VERDE + "[OK] Abriendo visor externo para: " + archivo.getName() + RESET);
                            } catch (IOException e) {
                                System.out.println(ROJO + "[!] Error al invocar el visualizador: " + e.getMessage() + RESET);
                            }
                        } else {
                            System.out.println(AMARILLO + "[!] Apertura automática no soportada en este entorno gráfico." + RESET);
                        }
                    } else {
                        System.out.println(ROJO + "[!] El archivo físico no existe en la ruta registrada." + RESET);
                    }
                } else {
                    System.out.println(ROJO + "[!] No existe un documento con el ID: " + docId + RESET);
                }
            }
        }
    }

    private void registrarEventoManual(Connection conn, Scanner sc) throws SQLException {
        System.out.println("\n--- REGISTRO DE NOTA DISCIPLINARIA / MÉRITO ---");
        System.out.print("ID del Trabajador afectado: ");
        int id = Integer.parseInt(sc.nextLine());
        
        System.out.print("Tipo de evento (SANCION/PREMIO/MEMO): ");
        String tipo = sc.nextLine().toUpperCase();
        
        System.out.print("Detalles del evento: ");
        String detalles = sc.nextLine();

        String sql = "INSERT INTO auditoria_logs (operacion, tabla, referencia_id, detalles) VALUES (?, 'trabajadores', ?, ?);";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, tipo);
            pstmt.setInt(2, id);
            pstmt.setString(3, detalles);
            
            pstmt.executeUpdate();
            System.out.println("[Módulo: Auditoría] Evento registrado en el legajo del trabajador.");
        }
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'AuditoriaLegajos' en modo autónomo.");
        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
            }
            try {
                new AuditoriaLegajos().ejecutar(conn);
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