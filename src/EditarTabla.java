import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Submódulo de Actualización (Update) - Estándar MIT.
 * Implementa la modificación granular de registros existentes.
 */
public class EditarTabla {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final String BOLD = "\u001B[1;37m";


    /**
     * Orquesta la edición de un trabajador.
     * Primero imprime el estado actual para guiar al usuario y luego aplica los cambios.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        
        System.out.println(CIAN + "\n============ GESTIÓN DE EDICIÓN ============" + RESET);
        System.out.println("1. Mostrar lista completa de trabajadores");
        System.out.println("2. Salir al menú principal");
        System.out.print(CIAN + "Seleccione una opción (o ENTER para ir directo a buscar/editar): " + RESET);
        String menuOp = sc.nextLine().trim();

        if (menuOp.equals("2")) return false;

        if (!menuOp.equals("1") && !menuOp.isEmpty()) {
            System.out.println(ROJO + "[!] Opción inválida. Ingrese 1, 2 o presione ENTER." + RESET);
            return true;
        }

        if (menuOp.equals("1")) {
            // Visualización previa bajo demanda
            String sqlConsulta = "SELECT id, nombres, edad, salario, profesion, antiguedad_meses, estado FROM trabajadores;";
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sqlConsulta)) {

                System.out.println("\n[Módulo: EditarTabla] Vista previa de registros:");
                System.out.println("---------------------------------------------------------------------------------------------------");
                System.out.printf("%-3s | %-20s | %-4s | %-10s | %-20s | %-16s | %-8s%n", 
                                  "ID", "Nombres", "Edad", "Salario", "Profesión", "Antigüedad", "Estado");
                System.out.println("---------------------------------------------------------------------------------------------------");

                while (rs.next()) {
                    System.out.printf("%-3d | %-20s | %-4d | %-10.2f | %-20s | %-10d meses | %-8s%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getInt("edad"),
                            rs.getDouble("salario"), rs.getString("profesion"), rs.getInt("antiguedad_meses"), rs.getString("estado"));
                }
                System.out.println("---------------------------------------------------------------------------------------------------\n");
            }
        }

        int id = -1;
        try {
            System.out.println(CIAN + "--- Módulo de Edición de Registros ---" + RESET);

            while (id == -1) {
                System.out.println("\n1. Buscar por ID");
                System.out.println("2. Buscar por nombre");
                System.out.println("3. volver");
                System.out.print(CIAN + "Seleccione una opción: " + RESET);
                String subMenuOp = sc.nextLine().trim();

                if (subMenuOp.equals("1")) {
                    try {
                    System.out.println("=================================");
                    System.out.print("Ingrese EL id a modificar: ");
                        id = Integer.parseInt(sc.nextLine().trim());
                    } catch (NumberFormatException e) {
                        System.err.println(ROJO + "[!] Error: Ingrese un ID numérico válido." + RESET);
                    }
                } else if (subMenuOp.equals("2")) {
                    System.out.print("Ingrese el nombre o parte del nombre a buscar: ");
                    buscarTrabajadorPorNombre(conn, sc.nextLine().trim());
                } else if (subMenuOp.equals("3")) {
                    return true;
                } else {
                    System.out.println(ROJO + "[!] Opción inválida." + RESET);
                }
            }

            // Obtener valores actuales para edición selectiva
            String nombres = "";
            int edad = 0;
            double salario = 0.0;
            String profesion = "";
            int antiguedad = 0;

            String sqlBusqueda = "SELECT nombres, edad, salario, profesion, antiguedad_meses FROM trabajadores WHERE id = ?;";
            try (PreparedStatement pstmtSelect = conn.prepareStatement(sqlBusqueda)) {
                pstmtSelect.setInt(1, id);
                try (ResultSet rs = pstmtSelect.executeQuery()) {
                    if (rs.next()) {
                        nombres = rs.getString("nombres");
                        edad = rs.getInt("edad");
                        salario = rs.getDouble("salario");
                        profesion = rs.getString("profesion");
                        antiguedad = rs.getInt("antiguedad_meses");
                    } else {
                        System.err.println("[!] No se encontró ningún trabajador con el ID: " + id);
                        return true;
                    }
                }
            }

            System.out.println("===============================");
            System.out.println("¿Qué campo desea modificar?");
            System.out.println("===============================");
            System.out.println(" ");
            System.out.println("1. Nombre (" + nombres + ")");
            System.out.println("2. Edad (" + edad + ")");
            System.out.println("3. Salario (" + salario + ")");
            System.out.println("4. Profesión (" + profesion + ")");
            System.out.println("5. Antigüedad (" + antiguedad + " meses)");
            System.out.println("6. TODO (Cambiar todos los campos)");
            System.out.println("7. Cancelar");
            System.out.println("===============================");
            System.out.print("Seleccione una opción: ");
            String opcionEdicion = sc.nextLine();

            switch (opcionEdicion) {
                case "1": System.out.print("Nuevo Nombre: "); nombres = sc.nextLine(); break;
                case "2": System.out.print("Nueva Edad (18-70): "); edad = Integer.parseInt(sc.nextLine()); break;
                case "3": System.out.print("Nuevo Salario: "); salario = Double.parseDouble(sc.nextLine()); break;
                case "4": System.out.print("Nueva Profesión: "); profesion = sc.nextLine(); break;
                case "5": System.out.print("Nueva Antigüedad (meses): "); antiguedad = Integer.parseInt(sc.nextLine()); break;
                case "6":
                    System.out.print("Nuevo Nombre: "); nombres = sc.nextLine();
                    System.out.print("Nueva Edad (18-70): "); edad = Integer.parseInt(sc.nextLine());
                    System.out.print("Nuevo Salario: "); salario = Double.parseDouble(sc.nextLine());
                    System.out.print("Nueva Profesión: "); profesion = sc.nextLine();
                    System.out.print("Nueva Antigüedad (meses): "); antiguedad = Integer.parseInt(sc.nextLine());
                    break;
                case "7": return false;
                default: System.out.println(ROJO + "[!] Opción inválida." + RESET); return true;
            }

            String sql = "UPDATE trabajadores SET nombres = ?, edad = ?, salario = ?, profesion = ?, antiguedad_meses = ? WHERE id = ?;";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, nombres);
                pstmt.setInt(2, edad);
                pstmt.setDouble(3, salario);
                pstmt.setString(4, profesion);
                pstmt.setInt(5, antiguedad);
                pstmt.setInt(6, id);

                int filasAfectadas = pstmt.executeUpdate();

                if (filasAfectadas > 0) {
                    System.out.println("[Módulo: EditarTabla] Registro ID " + id + " actualizado con éxito.");
                } else {
                    System.err.println(ROJO + "[!] No se encontró ningún trabajador con el ID proporcionado." + RESET);
                }
            }
        } catch (NumberFormatException e) {
            System.err.println(ROJO + "[Error] Entrada numérica inválida. Operación abortada." + RESET);
        }
        return true;
    }

    /**
     * Realiza una búsqueda filtrada por nombres para facilitar la selección de ID.
     */
    private void buscarTrabajadorPorNombre(Connection conn, String filtro) throws SQLException {
        String sql = "SELECT id, nombres, edad, salario, profesion, antiguedad_meses FROM trabajadores WHERE nombres LIKE ?;";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + filtro + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n[Resultados de Búsqueda]");
                System.out.println("----------------------------------------------------------------------------------");
                System.out.printf("%-3s | %-20s | %-4s | %-10s | %-20s | %-10s%n", 
                                  "ID", "Nombres", "Edad", "Salario", "Profesión", "Antigüedad");
                System.out.println("----------------------------------------------------------------------------------");
                boolean hayResultados = false;
                while (rs.next()) {
                    hayResultados = true;
                    System.out.printf("%-3d | %-20s | %-4d | %-10.2f | %-20s | %-10d meses%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getInt("edad"),
                            rs.getDouble("salario"), rs.getString("profesion"), rs.getInt("antiguedad_meses"));
                }
                if (!hayResultados) System.out.println("No se encontraron coincidencias para: " + filtro);
                System.out.println("----------------------------------------------------------------------------------\n");
            }
        }
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio Aislado)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'EditarTabla' en modo autónomo.");

        try {
            Class.forName("org.sqlite.JDBC");

            try (Connection conn = DriverManager.getConnection(URL)) {
                conn.setAutoCommit(false); // Garantía ACID

                try {
                    EditarTabla modulo = new EditarTabla();
                    modulo.ejecutar(conn);
                    
                    System.out.print("¿Desea confirmar los cambios en disco? (s/n): ");
                    Scanner confirm = new Scanner(System.in);
                    if (confirm.nextLine().equalsIgnoreCase("s")) {
                        conn.commit();
                        System.out.println("[Aislamiento] Transacción consolidada.");
                    } else {
                        conn.rollback();
                        System.out.println("[Aislamiento] Rollback ejecutado por el usuario.");
                    }
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                }
            }
        } catch (ClassNotFoundException e) {
            System.err.println(ROJO + "[Error] Driver JDBC no detectado." + RESET);
        } catch (SQLException e) {
            System.err.println(String.format("[Aislamiento - Error Crítico] %s", e.getMessage()));
        }
    }
}