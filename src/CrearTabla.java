import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Submódulo independiente para la inicialización del esquema de la base de datos.
 * Diseñado bajo estándares MIT de alta cohesión y desacoplamiento estructural.
 * Carga de forma perezosa (Lazy Loading) el script DDL en el instante de ejecución.
 */
public class CrearTabla {

    /**
     * Ejecuta la creación del esquema relacional utilizando una conexión provista.
     * Se apega a la política "Fail-Fast" propagando los errores hacia el orquestador.
     * * @param conexion Conexión activa a la base de datos, gobernada por el módulo central.
     * @throws IOException Si ocurre un error al intentar leer el archivo datos.sql.
     * @throws SQLException Si el motor de SQLite detecta un error de sintaxis o restricción.
     */
    public boolean ejecutar(Connection conexion) throws IOException, SQLException {
        String rutaSql = "datos.sql";
        
        // Lazy Loading: El archivo descriptor de la estructura se lee del disco 
        // únicamente cuando este método es llamado de forma activa.
        String scriptSql = new String(Files.readAllBytes(Paths.get(rutaSql)));

        // Uso de try-with-resources local para asegurar la liberación del Statement
        // sin alterar el ciclo de vida de la conexión compartida.
        try (Statement stmt = conexion.createStatement()) {
            // Ejecuta el lote de sentencias DDL (tablas e índices) inyectadas desde datos.sql
            stmt.executeUpdate(scriptSql);
            System.out.println("[Módulo: CrearTabla] Estructura de tablas e índices aplicados con éxito.");
        }
        return false; // Regresa al menú principal tras inicializar
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio Aislado)
     * Permite probar, depurar o ejecutar este módulo de manera 100% independiente.
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'CrearTabla' en modo autónomo.");
        String urlTest = "jdbc:sqlite:datos.db";
        
        // Control de infraestructura local exclusivo para la prueba aislada
        try {
            // Carga dinámica del driver de SQLite por reflexión
            Class.forName("org.sqlite.JDBC");
            
            try (Connection conexionLocal = DriverManager.getConnection(urlTest)) {
                // Desactivamos el auto-commit para emular el control transaccional ACID
                conexionLocal.setAutoCommit(false);
                
                // Instanciación local bajo demanda
                CrearTabla modulo = new CrearTabla();
                modulo.ejecutar(conexionLocal);
                
                // Si la lógica no arrojó excepciones, consolidamos los cambios en el disco
                conexionLocal.commit();
                System.out.println("[Aislamiento] Transacción autónoma confirmada y guardada.");
            }
        } catch (ClassNotFoundException e) {
            System.err.println(String.format("[Aislamiento - Error] Driver JDBC no encontrado en el classpath: %s", e.getMessage()));
        } catch (IOException e) {
            System.err.println(String.format("[Aislamiento - Error] No se pudo leer el archivo 'datos.sql' en la raíz: %s", e.getMessage()));
        } catch (SQLException e) {
            System.err.println(String.format("[Aislamiento - Error] Fallo crítico de persistencia en SQLite: %s", e.getMessage()));
        }
    }
}