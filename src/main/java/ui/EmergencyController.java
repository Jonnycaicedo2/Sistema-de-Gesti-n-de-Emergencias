package ui;

import org.iudigital.emergencies.service.EmergencyManagementSystem;
import org.iudigital.emergencies.model.Emergency;
import org.iudigital.emergencies.model.Resource;
import org.iudigital.emergencies.model.enums.EmergencyStatus;
import org.iudigital.emergencies.model.enums.ResourceStatus;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class EmergencyController {
    private EmergencyManagementSystem system;
    private SistemaEmergenciasUI ui;
    private Timer updateTimer;

    public EmergencyController(EmergencyManagementSystem system, SistemaEmergenciasUI ui) {
        this.system = system;
        this.ui = ui;
        setupUpdateTimer();
    }

    private void setupUpdateTimer() {
        // Actualizar la UI cada 2 segundos
        updateTimer = new Timer(2000, e -> {
            try {
                updateUI();
            } catch (Exception ex) {
                System.err.println("Error actualizando UI: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
        updateTimer.start();
    }

    public void updateUI() {
        updateEmergenciasEnProceso();
        updateAmbulancias();
        updateEmergenciasAtendidas();
    }

    private void updateEmergenciasEnProceso() {
        try {
            ConcurrentHashMap<Integer, Emergency> activeEmergencies = system.getActiveEmergencies();

            DefaultTableModel model = (DefaultTableModel) ui.getTablaEmergenciasProceso().getModel();
            model.setRowCount(0);

            for (Emergency emergency : activeEmergencies.values()) {
                if (emergency.getStatus() != EmergencyStatus.COMPLETED) {
                    Object[] row = {
                            "E-" + emergency.getId(),
                            traducirGravedad(emergency.getSeverity().toString()),
                            emergency.getLocation(),
                            formatTime(emergency.getCreatedAt()),
                            traducirEstado(emergency.getStatus().toString())
                    };
                    model.addRow(row);
                }
            }

        } catch (Exception e) {
            System.err.println("Error en updateEmergenciasEnProceso: " + e.getMessage());
        }
    }

    private void updateAmbulancias() {
        try {
            ConcurrentHashMap<Integer, Resource> resources = system.getResources();

            DefaultTableModel model = (DefaultTableModel) ui.getTablaAmbulancias().getModel();
            model.setRowCount(0);

            for (Resource resource : resources.values()) {
                if (resource.getType().toString().equals("AMBULANCE")) {
                    Object[] row = {
                            "AMB-" + String.format("%03d", resource.getId()),
                            getTipoAmbulancia(resource),
                            getEstadoEnEspanol(resource.getStatus())
                    };
                    model.addRow(row);
                }
            }

        } catch (Exception e) {
            System.err.println("Error en updateAmbulancias: " + e.getMessage());
        }
    }

    private void updateEmergenciasAtendidas() {
        try {
            List<Emergency> historialReal = system.getHistorialEmergencias();

            DefaultTableModel model = (DefaultTableModel) ui.getTablaEmergenciasAtendidas().getModel();
            model.setRowCount(0);

            // Mostrar las más recientes primero
            historialReal.sort((e1, e2) -> Integer.compare(e2.getId(), e1.getId()));

            for (Emergency emergency : historialReal) {
                Object[] row = {
                        "E-" + emergency.getId(),
                        traducirGravedad(emergency.getSeverity().toString()),
                        emergency.getLocation(),
                        formatTime(emergency.getCreatedAt()),
                        calcularTiempoAtencionReal(emergency),
                        "Resuelta"
                };
                model.addRow(row);
            }

            // Debug: mostrar en consola cuántas emergencias hay en historial
            if (!historialReal.isEmpty()) {
                System.out.println("Historial actualizado: " + historialReal.size() + " emergencias");
            }

        } catch (Exception e) {
            System.err.println("Error en updateEmergenciasAtendidas: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Métodos auxiliares
    private String traducirGravedad(String gravedad) {
        switch (gravedad.toUpperCase()) {
            case "CRITICAL": return "Crítica";
            case "SERIOUS": return "Grave";
            case "MODERATE": return "Moderada";
            case "MINOR": return "Leve";
            default: return gravedad;
        }
    }

    private String traducirEstado(String estado) {
        switch (estado.toUpperCase()) {
            case "RECEIVED": return "Recibida";
            case "TRIAGED": return "Clasificada";
            case "RESOURCES_ASSIGNED": return "Asignada";
            case "IN_PROGRESS": return "En proceso";
            case "TRANSPORTING": return "En transporte";
            case "COMPLETED": return "Completada";
            default: return estado;
        }
    }

    private String getTipoAmbulancia(Resource resource) {
        return resource.getId() % 2 == 0 ? "Avanzada" : "Básica";
    }

    private String getEstadoEnEspanol(ResourceStatus status) {
        switch (status) {
            case AVAILABLE: return "Disponible";
            case BUSY: return "En uso";
            case EN_ROUTE: return "En camino";
            case RESERVED: return "Reservada";
            default: return status.toString();
        }
    }

    private String formatTime(java.time.LocalDateTime dateTime) {
        return dateTime.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"));
    }

    private String calcularTiempoAtencionReal(Emergency emergency) {
        try {
            // Simular tiempo de atención basado en severidad
            long tiempoBase;
            switch (emergency.getSeverity()) {
                case CRITICAL: tiempoBase = 5000; break;
                case SERIOUS: tiempoBase = 7000; break;
                case MODERATE: tiempoBase = 4000; break;
                case MINOR: tiempoBase = 2000; break;
                default: tiempoBase = 3000;
            }

            long tiempoVariacion = (emergency.getId() % 3000);
            long tiempoTotal = tiempoBase + tiempoVariacion;

            return (tiempoTotal / 1000) + " seg";

        } catch (Exception e) {
            return "5 seg";
        }
    }

    public void stop() {
        if (updateTimer != null) {
            updateTimer.stop();
        }
    }
}