import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Scanner;

/**
 * Módulo Profesional: Liquidación de Nómina (Payroll).
 * Procesa el cálculo de haberes, deducciones legales (IPS) y bonificaciones.
 */
public class LiquidacionNomina {

    private static final String URL = "jdbc:sqlite:datos.db";
    private static final String RESET = "\u001B[0m";
    private static final String CIAN = "\u001B[36m";
    private static final String AMARILLO = "\u001B[33m";
    private static final String VERDE = "\u001B[32m";
    private static final String ROJO = "\u001B[31m";
    private static final double TASA_IPS = 0.095; // 9.5% deducción de seguridad social
    private static final double TASA_AGUINALDO = 1.0 / 12.0;

    /**
     * Orquesta el flujo de liquidación desde el CLI.
     * @param conn Conexión activa provista por el orquestador central.
     * @return true si desea liquidar otro trabajador, false para volver.
     */
    public boolean ejecutar(Connection conn) throws SQLException {
        Scanner sc = new Scanner(System.in);
        
        System.out.println(CIAN + "\n========================================" + RESET);
        System.out.println(CIAN + "   --- GESTIÓN FINANCIERA DE NÓMINA ---" + RESET);
        System.out.println(CIAN + "========================================" + RESET);
        System.out.println("1. Pago de Salario Mensual");
        System.out.println("2. Liquidación de Vínculo (Baja)");
        System.out.println("3. Desvinculaciones del año en curso");
        System.out.println("4. Volver al Menú Principal");
        System.out.println(CIAN + "========================================" + RESET);
        System.out.print("Seleccione una opción: ");
        
        String menuOp = sc.nextLine().trim();
        if (menuOp.equals("4")) return false;

        if (menuOp.equals("3")) {
            mostrarDesvinculaciones(conn);
            return true;
        }

        if (!menuOp.equals("1") && !menuOp.equals("2")) {
            System.out.println(ROJO + "[!] Opción no válida." + RESET);
            return true;
        }

        mostrarVistaPrevia(conn);

        double salarioBase = 0;
        int antiguedadMeses = 0;
        String nombreSeleccionado = "";
        String profesion = "";
        int trabajadorId = -1;

        while (trabajadorId == -1) {
            System.out.print(CIAN + "Ingrese ID del Trabajador (o 'B' buscar / 'S' salir): " + RESET);
            String entrada = sc.nextLine().trim();

            if (entrada.equalsIgnoreCase("S")) return false;

            if (entrada.equalsIgnoreCase("B")) {
                System.out.print("Nombre a buscar: ");
                buscarTrabajadorPorNombre(conn, sc.nextLine().trim());
                continue;
            }

            try {
                trabajadorId = Integer.parseInt(entrada);
                String sql = "SELECT nombres, salario, profesion, antiguedad_meses FROM trabajadores WHERE id = ? AND estado = 'ACTIVO';";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, trabajadorId);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            nombreSeleccionado = rs.getString("nombres");
                            salarioBase = rs.getDouble("salario");
                            profesion = rs.getString("profesion");
                            antiguedadMeses = rs.getInt("antiguedad_meses");

                            System.out.println(AMARILLO + "\n[TRABAJADOR SELECCIONADO]" + RESET);
                            System.out.println("------------------------------------------------------------");
                            System.out.printf("%-3s | %-20s | %-12s | %-15s%n", "ID", "Nombres", "Salario Base", "Profesión");
                            System.out.println("------------------------------------------------------------");
                            System.out.printf("%-3d | %-20s | %-12.2f | %-15s%n", trabajadorId, nombreSeleccionado, salarioBase, profesion);
                            System.out.println("------------------------------------------------------------\n");
                        } else {
                            System.out.println(ROJO + "[!] El ID ingresado no existe." + RESET);
                            trabajadorId = -1;
                        }
                    }
                }
            } catch (NumberFormatException e) {
                System.out.println(ROJO + "[!] Error: Formato de ID inválido." + RESET);
            }
        }

        if (menuOp.equals("1")) {
            procesarPagoMensual(conn, sc, trabajadorId, salarioBase);
        } else {
            procesarLiquidacionBaja(conn, sc, trabajadorId, salarioBase, antiguedadMeses);
        }
        return true;
    }

    private void procesarPagoMensual(Connection conn, Scanner sc, int trabajadorId, double salarioBase) throws SQLException {
        try {
            int mes = 0;
            while (true) {
                System.out.print("Ingrese el Mes a liquidar (1-12): ");
                mes = Integer.parseInt(sc.nextLine().trim());
                if (mes >= 1 && mes <= 12) break;
                System.out.println(ROJO + "[!] Mes fuera de rango." + RESET);
            }

            System.out.print("Ingrese el Año a liquidar (YYYY): ");
            int anio = Integer.parseInt(sc.nextLine().trim());

            System.out.print("Bonificaciones adicionales: ");
            double bonos = Double.parseDouble(sc.nextLine().trim());

            double deduccionIps = salarioBase * TASA_IPS;
            double salarioNeto = (salarioBase - deduccionIps) + bonos;

            System.out.println(VERDE + "\n--- RESUMEN DE LIQUIDACIÓN MENSUAL ---" + RESET);
            System.out.printf("Salario Base:    %10.2f%n", salarioBase);
            System.out.printf("Deducción IPS:  -%10.2f%n", deduccionIps);
            System.out.printf("Bonificaciones: +%10.2f%n", bonos);
            System.out.println(CIAN + "-----------------------------" + RESET);
            System.out.printf("SALARIO NETO:    %10.2f%n", salarioNeto);

            System.out.print("\n¿Confirmar pago y registrar nómina? (s/n): ");
            if (sc.nextLine().equalsIgnoreCase("s")) {
                registrarNomina(conn, trabajadorId, mes, anio, salarioBase, deduccionIps, bonos, salarioNeto);
            }
        } catch (Exception e) {
            System.out.println(ROJO + "[!] Error en la entrada de datos." + RESET);
        }
    }

    private void procesarLiquidacionBaja(Connection conn, Scanner sc, int id, double salarioBase, int antiguedad) throws SQLException {
        double aguinaldoProp = (salarioBase * LocalDate.now().getMonthValue()) / 12.0;
        double indemnizacion = (antiguedad >= 12) ? salarioBase : (salarioBase / 2); 
        double total = salarioBase + aguinaldoProp + indemnizacion;

        System.out.println(VERDE + "\n--- LIQUIDACIÓN FINAL DE VÍNCULO ---" + RESET);
        System.out.printf("Salario del Mes:   %10.2f%n", salarioBase);
        System.out.printf("Aguinaldo Prop.:   %10.2f%n", aguinaldoProp);
        System.out.printf("Indemnización:     %10.2f%n", indemnizacion);
        System.out.println(CIAN + "------------------------------------" + RESET);
        System.out.printf("TOTAL A PERCIBIR:  %10.2f%n", total);

        System.out.print("\n¿Confirmar liquidación final? (s/n): ");
        if (sc.nextLine().equalsIgnoreCase("s")) {
            registrarNomina(conn, id, 99, LocalDate.now().getYear(), salarioBase, 0, (aguinaldoProp + indemnizacion), total);
            
            // Actualización: En lugar de borrar, marcamos como INACTIVO para auditoría
            String sqlUpdate = "UPDATE trabajadores SET estado = 'INACTIVO' WHERE id = ?;";
            try (PreparedStatement pstmt = conn.prepareStatement(sqlUpdate)) {
                pstmt.setInt(1, id);
                pstmt.executeUpdate();
            }
            System.out.println(AMARILLO + "[!] Registro guardado. El trabajador ha sido marcado como INACTIVO para auditoría." + RESET);
        }
    }

    /**
     * Reporte de Desvinculaciones (Bajas) del año actual.
     * Filtra los registros de nómina con el código de control 99.
     */
    private void mostrarDesvinculaciones(Connection conn) throws SQLException {
        int anioActual = LocalDate.now().getYear();
        String sql = "SELECT n.id, t.nombres, n.salario_neto, n.fecha_emision " +
                     "FROM nominas n " +
                     "JOIN trabajadores t ON n.trabajador_id = t.id " +
                     "WHERE n.mes = 99 AND n.anio = ? " +
                     "ORDER BY n.fecha_emision DESC;";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, anioActual);
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println(AMARILLO + "\n--- REPORTE DE DESVINCULACIONES " + anioActual + " ---" + RESET);
                System.out.println("------------------------------------------------------------");
                System.out.printf("%-5s | %-25s | %-12s | %-12s%n", "REF", "Nombres", "Liquidación", "Fecha Baja");
                System.out.println("------------------------------------------------------------");
                boolean hayDatos = false;
                while (rs.next()) {
                    hayDatos = true;
                    System.out.printf("%-5d | %-25s | %-12.2f | %-12s%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getDouble("salario_neto"), rs.getString("fecha_emision"));
                }
                if (!hayDatos) System.out.println("No se registran bajas en el año " + anioActual);
                System.out.println("------------------------------------------------------------\n");
            }
        }
    }

    /**
     * Realiza una búsqueda filtrada por nombres utilizando el índice B-Tree de la DB.
     */
    private void buscarTrabajadorPorNombre(Connection conn, String filtro) throws SQLException {
        String sql = "SELECT id, nombres, salario, profesion FROM trabajadores WHERE nombres LIKE ? AND estado = 'ACTIVO';";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + filtro + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                System.out.println("\n[Resultados de Búsqueda]");
                System.out.println("------------------------------------------------------------");
                System.out.printf("%-3s | %-20s | %-12s | %-15s%n", "ID", "Nombres", "Salario Base", "Profesión");
                System.out.println("------------------------------------------------------------");
                boolean hayResultados = false;
                while (rs.next()) {
                    hayResultados = true;
                    System.out.printf("%-3d | %-20s | %-12.2f | %-15s%n",
                            rs.getInt("id"), rs.getString("nombres"), rs.getDouble("salario"), rs.getString("profesion"));
                }
                if (!hayResultados) System.out.println("No se encontraron coincidencias para: " + filtro);
                System.out.println("------------------------------------------------------------\n");
            }
        }
    }

    /**
     * Capa Núcleo: Persistencia de la nómina en disco.
     * El UNIQUE(trabajador_id, mes, anio) en datos.sql evitará duplicados.
     */
    public void registrarNomina(Connection conn, int id, int mes, int anio, 
                                double base, double ips, double bonos, double neto) throws SQLException {
        
        String sql = "INSERT INTO nominas (trabajador_id, mes, anio, salario_base, deduccion_ips, bonificaciones, salario_neto) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?);";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setInt(2, mes);
            pstmt.setInt(3, anio);
            pstmt.setDouble(4, base);
            pstmt.setDouble(5, ips);
            pstmt.setDouble(6, bonos);
            pstmt.setDouble(7, neto);

            pstmt.executeUpdate();
            System.out.println("[Módulo: Nómina] Liquidación guardada exitosamente.");
        }
    }

    private void mostrarVistaPrevia(Connection conn) throws SQLException {
        String sql = "SELECT id, nombres, salario, profesion FROM trabajadores WHERE estado = 'ACTIVO';";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            System.out.println("------------------------------------------------------------");
            System.out.printf("%-3s | %-20s | %-12s | %-15s%n", "ID", "Nombres", "Salario Base", "Profesión");
            System.out.println("------------------------------------------------------------");
            while (rs.next()) {
                System.out.printf("%-3d | %-20s | %-12.2f | %-15s%n",
                        rs.getInt("id"), rs.getString("nombres"), rs.getDouble("salario"), rs.getString("profesion"));
            }
            System.out.println("------------------------------------------------------------");
        }
    }

    /**
     * PUNTO DE ENTRADA AUTÓNOMO (Modo Laboratorio)
     */
    public static void main(String[] args) {
        System.out.println("[Aislamiento] Arrancando 'LiquidacionNomina' en modo autónomo.");
        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
            }
            try {
                new LiquidacionNomina().ejecutar(conn);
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