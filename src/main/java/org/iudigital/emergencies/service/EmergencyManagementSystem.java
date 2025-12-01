package org.iudigital.emergencies.service;

import org.iudigital.emergencies.model.Emergency;
import org.iudigital.emergencies.model.Resource;
import org.iudigital.emergencies.model.enums.EmergencySeverity;
import org.iudigital.emergencies.model.enums.ResourceType;
import org.iudigital.emergencies.model.enums.ResourceStatus;
import org.iudigital.emergencies.service.operators.EmergencyOperator;
import org.iudigital.emergencies.service.dispatchers.EmergencyDispatcher;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.iudigital.emergencies.util.Constants.*;

public class EmergencyManagementSystem {

    private final AtomicInteger emergencyIdCounter = new AtomicInteger(1);
    private final AtomicInteger totalEmergencies = new AtomicInteger(0);
    private final AtomicInteger completedEmergencies = new AtomicInteger(0);

    private final BlockingQueue<Emergency> incomingCalls = new LinkedBlockingQueue<>();
    private final PriorityBlockingQueue<Emergency> prioritizedCalls = new PriorityBlockingQueue<>();
    private final ConcurrentHashMap<Integer, Resource> resources = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Emergency> activeEmergencies = new ConcurrentHashMap<>();

    private final ExecutorService operatorPool;
    private final ExecutorService dispatcherPool;
    private final ScheduledExecutorService monitoringService;

    private volatile boolean autoSimulationEnabled = true;
    private Thread simulatorThread;
    private final ConcurrentLinkedQueue<Emergency> historialEmergencias = new ConcurrentLinkedQueue<>();
    private final int MAX_HISTORIAL = 50;

    public EmergencyManagementSystem() {
        this.operatorPool = Executors.newFixedThreadPool(NUM_OPERATORS);
        this.dispatcherPool = Executors.newFixedThreadPool(NUM_DISPATCHERS);
        this.monitoringService = Executors.newScheduledThreadPool(1);
        initializeResources();
    }

    private void guardarEnHistorial(Emergency emergency) {
        historialEmergencias.offer(emergency);

        // Mantener solo las últimas MAX_HISTORIAL emergencias
        while (historialEmergencias.size() > MAX_HISTORIAL) {
            historialEmergencias.poll(); // Remover la más antigua
        }
    }

    private void initializeResources() {
        // Inicializar ambulancias
        for (int i = 1; i <= NUM_AMBULANCES; i++) {
            resources.put(i, new Resource(i, ResourceType.AMBULANCE, "Ambulancia-" + i));
        }

        // Inicializar equipos médicos
        for (int i = NUM_AMBULANCES + 1; i <= NUM_AMBULANCES + NUM_MEDICAL_TEAMS; i++) {
            resources.put(i, new Resource(i, ResourceType.MEDICAL_TEAM, "Equipo-Médico-" + (i - NUM_AMBULANCES)));
        }
    }

    public void start() {
        startOperators();
        startDispatchers();
        startMonitoring();

        // INICIAR SIMULACION AUTOMATICA INMEDIATAMENTE
        startEmergencySimulator();

        startUserInterface();
    }

    private void startOperators() {
        for (int i = 0; i < NUM_OPERATORS; i++) {
            operatorPool.submit(new EmergencyOperator(i + 1, incomingCalls, prioritizedCalls));
        }
    }

    private void startDispatchers() {
        for (int i = 0; i < NUM_DISPATCHERS; i++) {
            dispatcherPool.submit(new EmergencyDispatcher(i + 1, prioritizedCalls, resources, activeEmergencies, this));
        }
    }

    private void startMonitoring() {
        monitoringService.scheduleAtFixedRate(this::displaySystemStatus, 0, MONITORING_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void startUserInterface() {
        Thread uiThread = new Thread(() -> {
            Scanner scanner = new Scanner(System.in);

            System.out.println("\n=== SISTEMA DE GESTION DE EMERGENCIAS ===");
            System.out.println("Comandos disponibles:");
            System.out.println("1 - Reportar nueva emergencia manualmente");
            System.out.println("2 - Activar/Desactivar simulacion automatica");
            System.out.println("3 - Ver estado del sistema");
            System.out.println("exit - Salir del sistema");
            System.out.println("========================================\n");

            while (!Thread.currentThread().isInterrupted()) {
                try {
                    System.out.print("Ingrese comando: ");
                    String input = scanner.nextLine().trim();

                    switch (input) {
                        case "1":
                            reportManualEmergency(scanner);
                            break;
                        case "2":
                            toggleAutoSimulation();
                            break;
                        case "3":
                            displaySystemStatus();
                            break;
                        case "exit":
                            shutdown();
                            return;
                        default:
                            System.out.println("Comando no reconocido. Use 1, 2, 3 o 'exit'");
                    }
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        });

        uiThread.setDaemon(false);
        uiThread.start();
    }

    private void reportManualEmergency(Scanner scanner) {
        try {
            System.out.println("\n=== REPORTAR NUEVA EMERGENCIA ===");

            System.out.print("Ubicacion: ");
            String location = scanner.nextLine().trim();

            System.out.print("Descripcion del incidente: ");
            String description = scanner.nextLine().trim();

            System.out.println("Severidad:");
            System.out.println("1 - CRITICA (riesgo inmediato de vida)");
            System.out.println("2 - GRAVE (potencialmente mortal)");
            System.out.println("3 - MODERADA (requiere atencion medica)");
            System.out.println("4 - MENOR (no urgente)");
            System.out.print("Seleccione severidad (1-4): ");

            int severityChoice = Integer.parseInt(scanner.nextLine().trim());
            EmergencySeverity severity = getSeverityFromChoice(severityChoice);

            Emergency emergency = new Emergency(
                    emergencyIdCounter.getAndIncrement(),
                    severity,
                    location,
                    description
            );

            incomingCalls.put(emergency);
            totalEmergencies.incrementAndGet();

            System.out.println("Emergencia reportada exitosamente:");
            System.out.println("  ID: " + emergency.getId());
            System.out.println("  Severidad: " + emergency.getSeverity());
            System.out.println("  Ubicacion: " + emergency.getLocation());
            System.out.println("  Descripcion: " + emergency.getDescription());
            System.out.println("================================\n");

            log("Nueva emergencia MANUAL recibida: " + emergency);

        } catch (NumberFormatException e) {
            System.out.println("Error: Debe ingresar un numero valido para la severidad.");
        } catch (Exception e) {
            System.out.println("Error al reportar emergencia: " + e.getMessage());
        }
    }

    private EmergencySeverity getSeverityFromChoice(int choice) {
        switch (choice) {
            case 1: return EmergencySeverity.CRITICAL;
            case 2: return EmergencySeverity.SERIOUS;
            case 3: return EmergencySeverity.MODERATE;
            case 4: return EmergencySeverity.MINOR;
            default:
                System.out.println("Opcion invalida. Asignando severidad MODERADA por defecto.");
                return EmergencySeverity.MODERATE;
        }
    }

    private void toggleAutoSimulation() {
        if (autoSimulationEnabled) {
            stopEmergencySimulator();
            System.out.println("Simulacion automatica DESACTIVADA");
        } else {
            startEmergencySimulator();
            System.out.println("Simulacion automatica ACTIVADA");
        }
    }

    private void displaySystemStatus() {
        System.out.println("\n=================== ESTADO DEL SISTEMA DE EMERGENCIAS ===================");
        System.out.println("Hora actual: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        System.out.println("Simulacion automatica: " + (autoSimulationEnabled ? "ACTIVADA" : "DESACTIVADA"));
        System.out.println("Total emergencias recibidas: " + totalEmergencies.get());
        System.out.println("Emergencias completadas: " + completedEmergencies.get());
        System.out.println("Emergencias en cola de priorizacion: " + prioritizedCalls.size());
        System.out.println("Emergencias activas: " + activeEmergencies.size());
        System.out.println("Emergencias en historial: " + historialEmergencias.size());

        displayResourceStatus();
        displayActiveEmergencies();
        System.out.println("=====================================================================\n");
    }

    private void displayResourceStatus() {
        Map<ResourceStatus, Integer> ambulanceStatusCount = new HashMap<>();
        Map<ResourceStatus, Integer> teamStatusCount = new HashMap<>();

        for (Resource resource : resources.values()) {
            if (resource.getType() == ResourceType.AMBULANCE) {
                ambulanceStatusCount.merge(resource.getStatus(), 1, Integer::sum);
            } else {
                teamStatusCount.merge(resource.getStatus(), 1, Integer::sum);
            }
        }

        System.out.println("\n ESTADO DE RECURSOS:");
        System.out.println("Ambulancias - Disponibles: " +
                ambulanceStatusCount.getOrDefault(ResourceStatus.AVAILABLE, 0) +
                ", En camino: " +
                ambulanceStatusCount.getOrDefault(ResourceStatus.EN_ROUTE, 0) +
                ", Ocupadas: " +
                ambulanceStatusCount.getOrDefault(ResourceStatus.BUSY, 0));

        System.out.println("Equipos Medicos - Disponibles: " +
                teamStatusCount.getOrDefault(ResourceStatus.AVAILABLE, 0) +
                ", En camino: " +
                teamStatusCount.getOrDefault(ResourceStatus.EN_ROUTE, 0) +
                ", Ocupados: " +
                teamStatusCount.getOrDefault(ResourceStatus.BUSY, 0));
    }

    private void displayActiveEmergencies() {
        if (!activeEmergencies.isEmpty()) {
            System.out.println("\n EMERGENCIAS ACTIVAS:");
            activeEmergencies.forEach((id, emergency) -> {
                System.out.println("ID: " + id +
                        " | Gravedad: " + emergency.getSeverity() +
                        " | Estado: " + emergency.getStatus() +
                        " | Ubicacion: " + emergency.getLocation() +
                        " | Tiempo: " + emergency.getElapsedTimeInMinutes() + " min");
            });
        }
    }

    private void startEmergencySimulator() {

        if (simulatorThread != null && simulatorThread.isAlive()) {
            System.out.println("Simulador ya esta en ejecucion");
            return;
        }

        autoSimulationEnabled = true;
        simulatorThread = new Thread(() -> {
            Random random = new Random();
            String[] locations = {"Centro", "Norte", "Sur", "Este", "Oeste", "Noreste", "Sureste", "Noroeste", "Suroeste"};
            String[] descriptions = {
                    "Accidente de trafico", "Infarto", "Caida", "Incendio", "Parto prematuro",
                    "Intoxicacion", "Herida por arma blanca", "Crisis respiratoria", "Desmayo", "Quemadura"
            };

            log("SIMULADOR: Iniciando generacion automatica de emergencias...");
            log("SIMULADOR: Intervalo entre emergencias: " + (SIMULATION_MIN_INTERVAL_MS/1000) + "-" + (SIMULATION_MAX_INTERVAL_MS/1000) + " segundos");

            try {
                int emergencyCount = 0;
                while (autoSimulationEnabled && !Thread.currentThread().isInterrupted()) {
                    // Crear emergencia
                    EmergencySeverity severity = EmergencySeverity.values()[random.nextInt(EmergencySeverity.values().length)];
                    String location = locations[random.nextInt(locations.length)];
                    String description = descriptions[random.nextInt(descriptions.length)];

                    Emergency emergency = new Emergency(
                            emergencyIdCounter.getAndIncrement(),
                            severity,
                            location,
                            description
                    );

                    // Agregar a la cola
                    incomingCalls.put(emergency);
                    totalEmergencies.incrementAndGet();
                    emergencyCount++;

                    log("SIMULADOR: Emergencia #" + emergencyCount + " - " + emergency.getSeverity() +
                            " en " + emergency.getLocation() + " - " + emergency.getDescription());

                    // Esperar antes de la proxima emergencia
                    int waitTime = SIMULATION_MIN_INTERVAL_MS + random.nextInt(SIMULATION_MAX_INTERVAL_MS - SIMULATION_MIN_INTERVAL_MS);
                    Thread.sleep(waitTime);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log("SIMULADOR: Detenido");
            }
        });

        simulatorThread.setDaemon(true);
        simulatorThread.start();
    }

    private void stopEmergencySimulator() {
        autoSimulationEnabled = false;
        if (simulatorThread != null) {
            simulatorThread.interrupt();
        }
    }

    private void log(String message) {
        System.out.println("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "] " + message);
    }

    private void shutdown() {
        System.out.println("Cerrando sistema de emergencias...");
        autoSimulationEnabled = false;

        operatorPool.shutdown();
        dispatcherPool.shutdown();
        monitoringService.shutdown();

        if (simulatorThread != null) {
            simulatorThread.interrupt();
        }

        try {
            if (!operatorPool.awaitTermination(5, TimeUnit.SECONDS)) {
                operatorPool.shutdownNow();
            }
            if (!dispatcherPool.awaitTermination(5, TimeUnit.SECONDS)) {
                dispatcherPool.shutdownNow();
            }
            if (!monitoringService.awaitTermination(5, TimeUnit.SECONDS)) {
                monitoringService.shutdownNow();
            }
        } catch (InterruptedException e) {
            operatorPool.shutdownNow();
            dispatcherPool.shutdownNow();
            monitoringService.shutdownNow();
            Thread.currentThread().interrupt();
        }

        System.out.println("Sistema cerrado exitosamente.");
        System.exit(0);
    }

    // Métodos públicos para la interfaz gráfica
    public ConcurrentHashMap<Integer, Emergency> getActiveEmergencies() {
        return this.activeEmergencies;
    }

    public ConcurrentHashMap<Integer, Resource> getResources() {
        return this.resources;
    }

    public AtomicInteger getCompletedEmergenciesCount() {
        return this.completedEmergencies;
    }

    public AtomicInteger getTotalEmergenciesCount() {
        return this.totalEmergencies;
    }

    public List<Emergency> getHistorialEmergencias() {
        return new ArrayList<>(historialEmergencias);
    }

    public boolean isAutoSimulationEnabled() {
        return this.autoSimulationEnabled;
    }


    public void completarEmergencia(Emergency emergency) {
        guardarEnHistorial(emergency);
    }
}