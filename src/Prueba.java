import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Módulo de Pruebas de Carga (Stress Test).
 * Genera inserciones masivas de personal con datos aleatorios.
 * Utiliza JDBC Batch Processing para máxima eficiencia industrial.
 */
public class Prueba {

    private static final String URL = "jdbc:sqlite:datos.db";

    // Diccionarios para generación aleatoria
    private String[] nombresSeed = {"Juan", "Maria", "Pedro", "Ana", "Luis", "Elena", "Carlos", "Sofia", "Diego", "Lucia", "Roberto", "Carmen", "Fernando", "Isabel"};
    private String[] apellidosSeed = {"Gomez", "Rodriguez", "Perez", "Garcia", "Martinez", "Lopez", "Gonzalez", "Sanchez", "Ramirez", "Torres", "Vargas", "Castro"};
    private String[] profesionesSeed = {"Ingeniero", "Analista", "Operario", "Gerente", "Contador", "Abogado", "Vendedor", "Tecnico", "RR.HH", "Seguridad"};

    /**
     * Ejecuta la generación masiva de trabajadores.
     * @param conn Conexión provista por el orquestador o el main local.
     * @return true para permanecer en el flujo, false para salir.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        Random rand = new Random();

        System.out.println("\n--- MÓDULO DE PRUEBAS ---");
        System.out.println("1. Generar Datos Masivos");
        System.out.println("2. Borrar Toda la Base de Datos (Limpieza)");
        System.out.print("Seleccione una opción: ");
        String seleccion = sc.nextLine().trim();

        if (seleccion.equals("2")) {
            System.out.print("¿Está seguro de que desea BORRAR TODO el historial? (s/n): ");
            if (sc.nextLine().equalsIgnoreCase("s")) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate("DELETE FROM asistencias;");
                    stmt.executeUpdate("DELETE FROM nominas;");
                    stmt.executeUpdate("DELETE FROM vacaciones;");
                    stmt.executeUpdate("DELETE FROM auditoria_logs;");
                    stmt.executeUpdate("DELETE FROM trabajadores;");
                    stmt.executeUpdate("DELETE FROM sqlite_sequence;");
                    System.out.println("[!] Base de datos vaciada exitosamente.");
                }
            }
            return false;
        }

        System.out.println("\n--- GENERADOR MASIVO DE DATOS (MODO PRUEBA) ---");
        System.out.print("¿Cuántos registros desea generar? (Ej: 2000): ");
        
        int cantidad;
        try {
            cantidad = Integer.parseInt(sc.nextLine());
        } catch (NumberFormatException e) {
            System.err.println("[!] Error: Debe ingresar un número entero.");
            return false;
        }

        String sql = "INSERT INTO trabajadores (nombres, edad, salario, profesion, antiguedad_meses) VALUES (?, ?, ?, ?, ?);";
        long inicio = System.currentTimeMillis();

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (int i = 1; i <= cantidad; i++) {
                // Generar identidad aleatoria
                String nombreCompleto = nombresSeed[rand.nextInt(nombresSeed.length)] + " " + apellidosSeed[rand.nextInt(apellidosSeed.length)];
                int edad = ThreadLocalRandom.current().nextInt(18, 71);
                String profesion = profesionesSeed[rand.nextInt(profesionesSeed.length)];
                
                // Lógica de salario basada en profesión (simulación realista)
                double baseSalario = 3000000 + (rand.nextDouble() * 5000000);
                if (profesion.equals("Gerente")) baseSalario += 10000000;
                
                int antiguedad = rand.nextInt(240); // Hasta 20 años en meses

                // Cargar al Batch
                pstmt.setString(1, nombreCompleto);
                pstmt.setInt(2, edad);
                pstmt.setDouble(3, Math.round(baseSalario * 100.0) / 100.0);
                pstmt.setString(4, profesion);
                pstmt.setInt(5, antiguedad);
                pstmt.addBatch();

                // Ejecutar lotes cada 500 registros para optimizar memoria
                if (i % 500 == 0) {
                    pstmt.executeBatch();
                    System.out.println("[...] Procesados " + i + " registros...");
                }
            }

            // Ejecutar remanente
            pstmt.executeBatch();
            long fin = System.currentTimeMillis();
            
            System.out.println("\n[ÉXITO] Se han insertado " + cantidad + " registros aleatorios.");
            System.out.println("Tiempo transcurrido: " + (fin - inicio) + " ms.");
            System.out.println("Los datos están en la memoria transaccional. Se requiere COMMIT.");

        } catch (SQLException e) {
            System.err.println("[!] Fallo en la inserción masiva: " + e.getMessage());
            throw e;
        }

        return false; // Salir después de la generación
    }

    /**
     * MODO LABORATORIO: Permite ejecutar este módulo sin abrir Central.java
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando Generador Masivo...");
        
        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection conn = DriverManager.getConnection(URL)) {
                conn.setAutoCommit(false);
                
                // Asegurar que las tablas existan antes de la prueba
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("PRAGMA foreign_keys = ON;");
                }

                Prueba modulo = new Prueba();
                modulo.ejecutar(conn);

                System.out.print("\n¿Desea consolidar (COMMIT) estos datos en el archivo datos.db? (s/n): ");
                Scanner confirm = new Scanner(System.in);
                if (confirm.nextLine().equalsIgnoreCase("s")) {
                    conn.commit();
                    System.out.println("[Aislamiento] Datos guardados permanentemente.");
                } else {
                    conn.rollback();
                    System.out.println("[Aislamiento] Operación revertida. La DB sigue limpia.");
                }
            }
        } catch (Exception e) {
            System.err.println("[Error Crítico] " + e.getMessage());
        }
    }
}