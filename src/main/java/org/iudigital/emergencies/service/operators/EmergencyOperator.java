package org.iudigital.emergencies.service.operators;

import org.iudigital.emergencies.model.Emergency;
import org.iudigital.emergencies.model.enums.EmergencyStatus;

import java.util.Random;
import java.util.concurrent.BlockingQueue;

import static org.iudigital.emergencies.util.Constants.*;

public class EmergencyOperator implements Runnable {

    private final int operatorId;
    private final BlockingQueue<Emergency> incomingCalls;
    private final BlockingQueue<Emergency> prioritizedCalls;

    public EmergencyOperator(int operatorId, BlockingQueue<Emergency> incomingCalls, BlockingQueue<Emergency> prioritizedCalls) {
        this.operatorId = operatorId;
        this.incomingCalls = incomingCalls;
        this.prioritizedCalls = prioritizedCalls;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Emergency emergency = incomingCalls.take();

                processEmergency(emergency);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void processEmergency(Emergency emergency) throws InterruptedException {
        log("Operador " + operatorId + " procesando emergencia ID: " + emergency.getId());

        // Simular tiempo para recopilar información
        int processingTime = OPERATOR_PROCESSING_MIN + new Random().nextInt(OPERATOR_PROCESSING_MAX - OPERATOR_PROCESSING_MIN);
        Thread.sleep(processingTime);

        // Actualizar estado y enviar a la cola de priorización
        emergency.setStatus(EmergencyStatus.TRIAGED);
        prioritizedCalls.put(emergency);

        log("Operador " + operatorId + " completó el triage de emergencia ID: " + emergency.getId() +
                " | Severidad: " + emergency.getSeverity());
    }

    private void log(String message) {
        System.out.println("[OPERADOR " + operatorId + "] " + message);
    }
}