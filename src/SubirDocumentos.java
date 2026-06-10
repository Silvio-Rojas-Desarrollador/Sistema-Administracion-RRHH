import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;
import javax.swing.JFileChooser;
import javax.swing.UIManager;

/**
 * Módulo de Gestión de Legajos Digitales (GUI/NIO).
 * Permite la carga de archivos físicos y su vinculación relacional con el trabajador.
 * Utiliza JFileChooser para una experiencia de usuario intuitiva.
 */
public class SubirDocumentos {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";

    /**
     * Orquesta el flujo de subida de documentos.
     * @param conn Conexión activa provista por el orquestador central.
     * @return true si desea subir otro archivo, false para salir.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        System.out.println(CIAN + "\n--- MÓDULO DE GESTIÓN DE LEGAJOS DIGITALES ---" + RESET);

        int trabajadorId = -1;
        while (trabajadorId == -1) {
            System.out.print("Ingrese ID del Trabajador para adjuntar documento (o 'S' para salir): ");
            String entrada = sc.nextLine().trim();
            if (entrada.equalsIgnoreCase("S")) return false;

            try {
                int idTemp = Integer.parseInt(entrada);
                if (verificarExistencia(conn, idTemp)) {
                    trabajadorId = idTemp;
                } else {
                    System.out.println(ROJO + "[!] El ID no existe o el trabajador no está activo." + RESET);
                }
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Ingrese un ID numérico válido." + RESET);
            }
        }

        // Selección de archivo mediante JFileChooser
        System.out.println(AMARILLO + "[SISTEMA] Abriendo selector de archivos... Por favor, seleccione el documento." + RESET);
        File archivoSeleccionado = seleccionarArchivo();

        if (archivoSeleccionado == null) {
            System.out.println(AMARILLO + "[!] No se seleccionó ningún archivo. Operación abortada." + RESET);
            return true;
        }

        System.out.print("Ingrese el tipo de documento (ej: FOTO, CONTRATO, DNI): ");
        String tipo = sc.nextLine().trim().toUpperCase();

        try {
            guardarArchivoYRegistrar(conn, trabajadorId, archivoSeleccionado, tipo);
            System.out.println(VERDE + "[ÉXITO] El documento ha sido guardado físicamente y registrado en la base de datos." + RESET);
        } catch (IOException e) {
            System.err.println(ROJO + "[ERROR CRÍTICO] Fallo en la persistencia física: " + e.getMessage() + RESET);
        }

        return true;
    }

    /**
     * Permite la vinculación automática de documentos desde otros módulos (ej. CargarTabla).
     * @param trabajadorId ID del trabajador ya validado previamente.
     */
    public void ejecutarCargaDirecta(Connection conn, int trabajadorId, Scanner sc) throws SQLException {
        System.out.println(AMARILLO + "[SISTEMA] Iniciando vinculación de documentos para el ID: " + trabajadorId + RESET);
        
        // Selección de archivo mediante JFileChooser
        System.out.println(CIAN + "Abriendo selector de archivos..." + RESET);
        File archivoSeleccionado = seleccionarArchivo();

        if (archivoSeleccionado == null) {
            System.out.println(AMARILLO + "[!] No se seleccionó ningún archivo. No se cargará documentación inicial." + RESET);
            return;
        }

        System.out.print("Ingrese el tipo de documento (ej: FOTO, CONTRATO, DNI): ");
        String tipo = sc.nextLine().trim().toUpperCase();

        try {
            guardarArchivoYRegistrar(conn, trabajadorId, archivoSeleccionado, tipo);
            System.out.println(VERDE + "[ÉXITO] El documento ha sido vinculado correctamente." + RESET);
        } catch (IOException e) {
            System.err.println(ROJO + "[ERROR CRÍTICO] Fallo en la persistencia física: " + e.getMessage() + RESET);
        }
    }

    private boolean verificarExistencia(Connection conn, int id) throws SQLException {
        String sql = "SELECT id FROM trabajadores WHERE id = ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private File seleccionarArchivo() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Seleccionar Archivo para el Legajo");
            int result = chooser.showOpenDialog(null);
            if (result == JFileChooser.APPROVE_OPTION) {
                return chooser.getSelectedFile();
            }
        } catch (Exception e) {
            System.err.println("[GUI Error] " + e.getMessage());
        }
        return null;
    }

    private void guardarArchivoYRegistrar(Connection conn, int trabajadorId, File origen, String tipo) throws IOException, SQLException {
        // Definir estructura: storage/documentos/ID/nombre_con_timestamp
        String nombreFinal = System.currentTimeMillis() + "_" + origen.getName();
        Path carpetaDestino = Paths.get("storage", "documentos", String.valueOf(trabajadorId));
        Path rutaDestino = carpetaDestino.resolve(nombreFinal);

        // Asegurar que la carpeta del ID exista (Automatización de infraestructura)
        if (!Files.exists(carpetaDestino)) {
            Files.createDirectories(carpetaDestino);
        }

        // Copia física del archivo (NIO)
        Files.copy(origen.toPath(), rutaDestino, StandardCopyOption.REPLACE_EXISTING);

        // Persistencia relacional de la ruta y metadatos
        String sql = "INSERT INTO documentos_legajo (trabajador_id, nombre_archivo, tipo_documento, ruta_archivo) VALUES (?, ?, ?, ?);";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, trabajadorId);
            pstmt.setString(2, origen.getName());
            pstmt.setString(3, tipo);
            pstmt.setString(4, rutaDestino.toString());
            pstmt.executeUpdate();
        }
    }

    public static void main(String[] args) {
        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            new SubirDocumentos().ejecutar(conn);
            conn.commit();
        } catch (Exception e) {
            System.err.println("[Error Laboratorio] " + e.getMessage());
        }
    }
}