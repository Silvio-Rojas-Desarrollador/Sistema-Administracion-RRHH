import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.util.Scanner;

public class CargarTabla {

    // URL de conexión relacional relativa a la raíz
    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";

    /**
     * Punto de entrada para ejecución en Modo Aislamiento (Laboratorio).
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'CargarTabla' en modo autónomo.");
        
        try (Connection conn = DriverManager.getConnection(URL)) {
             
            // Desactivamos el auto-commit para gobernar la frontera ACID de forma manual
            conn.setAutoCommit(false);
            
            try {
                // Instanciamos y ejecutamos el módulo
                new CargarTabla().ejecutar(conn);
                
                // Consolidación atómica
                conn.commit();
                System.out.println("[Aislamiento] Transacción autónoma confirmada y guardada.");
                
            } catch (SQLException e) {
                conn.rollback();
                System.err.println(ROJO + "[Aislamiento - Error] Transacción abortada. Se ejecutó rollback." + RESET);
                throw e;
            }
            
        } catch (SQLException e) {
            System.err.println(String.format("[Aislamiento - Error Crítico] %s", e.getMessage()));
        }
    }

    /**
     * Ejecuta el flujo de carga de datos.
     * Este método permite la integración con el orquestador Central.
     * @param conn Conexión activa provista por el llamador.
     * @throws SQLException Si ocurre un error en la base de datos o validación.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        
        System.out.println(CIAN + "\n--- Formulario de Ingreso de Trabajador ---" + RESET);
        
        String nombres = "";
        while (true) {
            System.out.print("Ingrese nombres (o 'S' para volver): ");
            nombres = sc.nextLine().trim();
            if (nombres.equalsIgnoreCase("S")) return false;
            if (!nombres.isEmpty()) break;
            System.out.println(ROJO + "[!] El nombre es obligatorio. Ingrese un nombre real o 'S' para salir." + RESET);
        }

        int edad = 0;
        while (true) {
            System.out.print("Ingrese edad (18-70): ");
            try {
                edad = Integer.parseInt(sc.nextLine().trim());
                if (edad >= 18 && edad <= 70) break;
                System.out.println(ROJO + "[!] Fuera de rango. La edad debe estar entre 18 y 70." + RESET);
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Error: Ingrese un número entero para la edad." + RESET);
            }
        }

        double salario = 0;
        while (true) {
            System.out.print("Ingrese salario: ");
            try {
                salario = Double.parseDouble(sc.nextLine().trim());
                if (salario >= 0) break;
                System.out.println(ROJO + "[!] El salario no puede ser negativo." + RESET);
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Error: Ingrese un monto numérico válido." + RESET);
            }
        }

        System.out.print("Ingrese profesión: ");
        String profesion = sc.nextLine().trim();
        if (profesion.isEmpty()) profesion = "Sin especificar";

        int antiguedad = 0;
        while (true) {
            System.out.print("Ingrese antigüedad (meses): ");
            try {
                antiguedad = Integer.parseInt(sc.nextLine().trim());
                if (antiguedad >= 0) break;
                System.out.println(ROJO + "[!] La antigüedad no puede ser negativa." + RESET);
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Error: Ingrese un número de meses válido." + RESET);
            }
        }

        int trabajadorId = insertarTrabajador(conn, nombres, edad, salario, profesion, antiguedad);
        
        if (trabajadorId != -1) {
            System.out.print(AMARILLO + "\nAhora prepara los documentos, presiona ENTER para seguir: " + RESET);
            sc.nextLine();
            // Inyección de dependencia: Llamamos al módulo de documentos pasando el ID recién creado
            new SubirDocumentos().ejecutarCargaDirecta(conn, trabajadorId, sc);
        }

        return true; // Permanece en el módulo para cargar otro trabajador
    }

    /**
     * Módulo Funcional Desacoplado: Inserta un registro en la base de datos.
     * Retorna el ID generado por la base de datos para vinculación de procesos.
     */
    public static int insertarTrabajador(Connection conn, String nombres, int edad, double salario, String profesion, int antiguedad) throws SQLException {
        // Sentencia SQL parametrizada para evitar inyecciones e indexar de forma eficiente
        String sql = "INSERT INTO trabajadores (nombres, edad, salario, profesion, antiguedad_meses) VALUES (?, ?, ?, ?, ?);";

        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // Inyección de dependencias tipadas
            pstmt.setString(1, nombres);
            pstmt.setInt(2, edad);
            pstmt.setDouble(3, salario);
            pstmt.setString(4, profesion);
            pstmt.setInt(5, antiguedad);
            
            // Ejecución de la mutación en disco
            pstmt.executeUpdate();
            
            // Recuperación del ID autogenerado (Patrón de diseño industrial)
            try (ResultSet rs = pstmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    System.out.println(VERDE + "[Módulo: CargarTabla] Registro insertado exitosamente con ID: " + id + RESET);
                    return id;
                }
            }
        }
        return -1;
    }
}