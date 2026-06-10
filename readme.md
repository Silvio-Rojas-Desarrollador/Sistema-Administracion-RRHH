# Sistema de Gestión del Capital Humano y Persistencia Transaccional (Estándar Industrial MIT)

Este sistema consiste en una infraestructura de software avanzada para la gestión del capital humano (**HRMS**), diseñada bajo principios arquitectónicos de desacoplamiento absoluto, inyección de dependencias y control estricto de transacciones **ACID**. Utiliza **Java** nativo en conjunto con el motor relacional **SQLite** a través de JDBC, implementando una estrategia integral de **Lazy Loading** (carga perezosa) para optimizar el rendimiento microestructural y el uso de memoria en la terminal.

---

## 1. Arquitectura y Filosofía de Diseño

El sistema rechaza el acoplamiento rígido tradicional de los entornos corporativos masivos. En su lugar, aplica los siguientes axiomas de ingeniería de software:

* **Control Centralizado de Transacciones (ACID):** El módulo orquestador `Central.java` gobierna de forma exclusiva las fronteras transaccionales. Desactiva el `auto-commit` nativo de JDBC para asegurar la **Atomicidad** a lo largo de todos los módulos operacionales (nómina, asistencia, vacaciones). Si un submódulo funcional falla, `Central` intercepta la excepción, aborta la operación y ejecuta un `rollback()` inmediato, blindando la **Consistencia** del archivo físico de datos.
* **Carga Perezosa (Lazy Loading):** Los controladores de la base de datos, los descriptores de esquemas y las instancias de los submódulos de Recursos Humanos no residen en memoria en el arranque del sistema. Cada componente se inicializa, instancia y vincula a la conexión de forma local en el milisegundo exacto en que el operador solicita su ejecución.
* **Aislamiento Funcional (Modo Laboratorio):** Cada archivo dentro de `src/` posee su propio punto de entrada (`public static void main`). Esto permite que cualquier ingeniero de software o técnico pueda probar, depurar o ejecutar un módulo de forma 100% independiente desde la terminal, emulando la flexibilidad de scripts desacoplados sin perder la seguridad del tipado estricto.
* **Política de Fallo Inmediato (Fail-Fast):** Se prohíbe el uso de retornos booleanos ambiguos (`true`/`false`) para validar el éxito de las operaciones de negocio. El flujo se controla mediante la propagación explícita de excepciones (`SQLException`, `ArithmeticException`), obligando al sistema a detenerse ante el primer indicio de error y garantizando una trazabilidad absoluta en el bloque de captura de errores central.

---

## 2. Estructura de Directorios (Árbol Plano de Ingeniería)

El laboratorio utiliza una estructura plana dentro de la raíz de código fuente para maximizar la velocidad de compilación del compilador nativo de Java (`javac`) y simplificar radicalmente el mapa de dependencias del proyecto:

```text
[MiProyectoJava]                  ◄─── La terminal (PowerShell / CMD) se posiciona aquí
├── datos.sql                     # Script DDL con el esquema relacional unificado e índices B-Tree
├── datos.db                      # Almacenamiento físico de SQLite (Persistencia ACID)
│
├── bin/                          # RAÍZ DE BINARIOS (Bytecode generado por javac)
│   ├── Central.class             # Orquestador compilado
│   ├── CrearTabla.class          # Bytecode de inicialización de tablas
│   ├── CargarTabla.class          # Bytecode de inserción de personal
│   ├── LeerTabla.class           # Bytecode de lectura y reportes
│   ├── EditarTabla.class         # Bytecode de modificaciones contractuales
│   ├── BorrarTabla.class         # Bytecode de bajas de personal
│   ├── GestionAsistencia.class   # Bytecode de control de tiempos y fichajes
│   ├── LiquidacionNomina.class   # Bytecode de cálculo financiero de haberes
│   ├── ControlVacaciones.class   # Bytecode de asignación y saldos de licencias
│   ├── AuditoriaLegajos.class    # Bytecode de trazabilidad de seguridad y cumplimiento
│   └── SubirDocumentos.class     # Bytecode del gestor de legajos digitales
│
├── lib/                          # RAÍZ DE DEPENDENCIAS EXTERNAS
│   └── sqlite-jdbc.jar           # Conector JDBC real y pesado (~11-15 MB)
│
├── storage/                      # SISTEMA DE ALMACENAMIENTO FÍSICO (Legajos)
│   └── documentos/               # Repositorio central de documentos digitalizados
│       └── [ID_TRABAJADOR]/      # Organización jerárquica (Aislamiento por empleado)
│           ├── foto_perfil.jpg   # Imagen de identificación del trabajador
│           ├── contrato.pdf      # Copia digital del contrato legal firmado
│           └── otros_doc.png     # Títulos, certificaciones o documentos adicionales
│
└── src/                          # RAÍZ DE CÓDIGO FUENTE (Estructura Plana de Desarrollo)
    ├── Central.java              # El orquestador transaccional con interfaz ANSI a color
    │
    │   // --- BLOQUE NÚCLEO: GESTIÓN DE PERSONAL (CRUD) ---
    ├── CrearTabla.java           # Inicialización del esquema (Tablas, llaves foráneas y restricciones)
    ├── CargarTabla.java          # Alta de trabajadores (Fallo inmediato sin booleanos de control)
    ├── LeerTabla.java            # Consulta estructurada de fichas técnicas mediante ResultSet
    ├── EditarTabla.java          # Actualización de salarios, cargos y perfiles contractuales
    ├── BorrarTabla.java          # Eliminación o baja de registros bajo control transaccional
    │
    │   // --- BLOQUE PROFESIONAL: RECURSOS HUMANOS (HRMS) ---
    ├── GestionAsistencia.java    # Control de tiempos: Fichajes (Clock-In/Out), Horas Extras y Ausencias
    ├── LiquidacionNomina.java    # Procesamiento de Nómina: Deducciones legales (IPS), Bonos y Aguinaldos
    ├── ControlVacaciones.java    # Algoritmo de asignación de días libres basado en antigüedad acumulada
    ├── AuditoriaLegajos.java     # Seguridad y Compliance: Historial disciplinario y logs de mutación
    └── SubirDocumentos.java      # Gestión de Legajos Digitales: Carga y vinculación de archivos físicos


--- COMANDOS UTILIZADOS PARA LA COMPILACION DEL PROYECTO JAVA ---
bash autonomo
javac -d bin -cp "lib\sqlite-jdbc.jar;src" src\NombreModulo.java

bash global src/
javac -d bin -cp "lib\sqlite-jdbc.jar;src" src\*.java

comando de ejecucion
java -cp "bin;lib\sqlite-jdbc.jar" NombreModulo