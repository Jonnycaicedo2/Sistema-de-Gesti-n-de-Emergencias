package org.iudigital.emergencies.service.dispatchers;

import org.iudigital.emergencies.model.Emergency;
import org.iudigital.emergencies.model.Resource;
import org.iudigital.emergencies.model.enums.EmergencyStatus;
import org.iudigital.emergencies.model.enums.ResourceStatus;
import org.iudigital.emergencies.model.enums.ResourceType;
import org.iudigital.emergencies.service.EmergencyManagementSystem;

import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;

import static org.iudigital.emergencies.util.Constants.*;

public class EmergencyDispatcher implements Runnable {

    private final int dispatcherId;
    private final BlockingQueue<Emergency> prioritizedCalls;
    private final ConcurrentHashMap<Integer, Resource> resources;
    private final ConcurrentHashMap<Integer, Emergency> activeEmergencies;
    private final EmergencyManagementSystem system;

    public EmergencyDispatcher(int dispatcherId,
                               BlockingQueue<Emergency> prioritizedCalls,
                               ConcurrentHashMap<Integer, Resource> resources,
                               ConcurrentHashMap<Integer, Emergency> activeEmergencies,
                               EmergencyManagementSystem system) {
        this.dispatcherId = dispatcherId;
        this.prioritizedCalls = prioritizedCalls;
        this.resources = resources;
        this.activeEmergencies = activeEmergencies;
        this.system = system;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Emergency emergency = prioritizedCalls.take();
                dispatchResources(emergency);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void dispatchResources(Emergency emergency) throws InterruptedException {
        log("Despachador " + dispatcherId + " gestionando emergencia ID: " + emergency.getId());

        Resource ambulance = findAvailableResource(ResourceType.AMBULANCE);
        Resource medicalTeam = findAvailableResource(ResourceType.MEDICAL_TEAM);

        if (ambulance == null || medicalTeam == null) {
            handleInsufficientResources(emergency);
            return;
        }

        assignResourcesToEmergency(emergency, ambulance, medicalTeam);
        startEmergencyAttention(emergency, ambulance, medicalTeam);
    }

    private Resource findAvailableResource(ResourceType type) {
        for (Resource resource : resources.values()) {
            if (resource.getType() == type && resource.getStatus() == ResourceStatus.AVAILABLE) {
                if (resource.trySetStatus(ResourceStatus.AVAILABLE, ResourceStatus.RESERVED)) {
                    return resource;
                }
            }
        }
        return null;
    }

    private void handleInsufficientResources(Emergency emergency) throws InterruptedException {
        log("Recursos insuficientes. Poniendo emergencia ID: " + emergency.getId() + " de nuevo en cola");
        emergency.incrementWaitTime();
        prioritizedCalls.put(emergency);
        Thread.sleep(1000);
    }

    private void assignResourcesToEmergency(Emergency emergency, Resource ambulance, Resource medicalTeam) {
        synchronized (emergency) {
            ambulance.setStatus(ResourceStatus.EN_ROUTE);
            medicalTeam.setStatus(ResourceStatus.EN_ROUTE);
            emergency.setStatus(EmergencyStatus.RESOURCES_ASSIGNED);
            emergency.assignResources(ambulance.getId(), medicalTeam.getId());
            activeEmergencies.put(emergency.getId(), emergency);
        }

        log("Despachador " + dispatcherId + " asignó recursos a emergencia ID: " + emergency.getId() +
                " | Ambulancia: " + ambulance.getName() +
                " | Equipo Médico: " + medicalTeam.getName());
    }

    private void startEmergencyAttention(Emergency emergency, Resource ambulance, Resource medicalTeam) {
        Thread attentionThread = new Thread(() -> {
            try {
                simulateEmergencyResponse(emergency, ambulance, medicalTeam);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        attentionThread.setDaemon(true);
        attentionThread.start();
    }

    private void simulateEmergencyResponse(Emergency emergency, Resource ambulance, Resource medicalTeam) throws InterruptedException {
        // Simular tiempo de viaje
        int travelTime = TRAVEL_TIME_MIN + new Random().nextInt(TRAVEL_TIME_MAX - TRAVEL_TIME_MIN);
        Thread.sleep(travelTime);

        updateResourcesStatus(emergency, ambulance, medicalTeam, ResourceStatus.BUSY, EmergencyStatus.IN_PROGRESS);
        log("Recursos llegaron al lugar de emergencia ID: " + emergency.getId() + " | Ubicación: " + emergency.getLocation());

        // Simular tiempo de atención
        int attentionTime = calculateAttentionTime(emergency);
        Thread.sleep(attentionTime);

        // Simular transporte si es necesario
        if (emergency.getSeverity().getPriority() >= 75) { // CRITICAL o SERIOUS
            simulatePatientTransport(emergency);
        }

        completeEmergency(emergency, ambulance, medicalTeam);
    }

    private void updateResourcesStatus(Emergency emergency, Resource ambulance, Resource medicalTeam,
                                       ResourceStatus resourceStatus, EmergencyStatus emergencyStatus) {
        synchronized (emergency) {
            ambulance.setStatus(resourceStatus);
            medicalTeam.setStatus(resourceStatus);
            emergency.setStatus(emergencyStatus);
        }
    }

    private int calculateAttentionTime(Emergency emergency) {
        switch (emergency.getSeverity()) {
            case CRITICAL: return 4000 + new Random().nextInt(3000);
            case SERIOUS: return 3000 + new Random().nextInt(3000);
            case MODERATE: return 2000 + new Random().nextInt(3000);
            default: return 1000 + new Random().nextInt(2000);
        }
    }

    private void simulatePatientTransport(Emergency emergency) throws InterruptedException {
        emergency.setStatus(EmergencyStatus.TRANSPORTING);
        log("Trasladando paciente de emergencia ID: " + emergency.getId() + " al hospital");
        Thread.sleep(2000 + new Random().nextInt(3000));
    }

    private void completeEmergency(Emergency emergency, Resource ambulance, Resource medicalTeam) {
        synchronized (emergency) {
            emergency.setStatus(EmergencyStatus.COMPLETED);
            activeEmergencies.remove(emergency.getId());


            system.completarEmergencia(emergency);

            ambulance.setStatus(ResourceStatus.AVAILABLE);
            medicalTeam.setStatus(ResourceStatus.AVAILABLE);
        }
        log("Emergencia ID: " + emergency.getId() + " completada. Recursos liberados.");
    }

    private void log(String message) {
        System.out.println("[DESPACHADOR " + dispatcherId + "] " + message);
    }
}