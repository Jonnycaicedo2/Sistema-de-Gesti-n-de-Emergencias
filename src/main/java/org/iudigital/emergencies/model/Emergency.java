package org.iudigital.emergencies.model;

import org.iudigital.emergencies.model.enums.EmergencySeverity;
import org.iudigital.emergencies.model.enums.EmergencyStatus;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Emergency implements Comparable<Emergency> {

    private final int id;
    private final EmergencySeverity severity;
    private final String location;
    private final String description;
    private final LocalDateTime createdAt;
    private volatile EmergencyStatus status;
    private volatile int assignedAmbulance = -1;
    private volatile int assignedMedicalTeam = -1;
    private final AtomicInteger waitTimeBonus = new AtomicInteger(0);

    public Emergency(int id, EmergencySeverity severity, String location, String description) {
        this.id = id;
        this.severity = severity;
        this.location = location;
        this.description = description;
        this.createdAt = LocalDateTime.now();
        this.status = EmergencyStatus.RECEIVED;
    }

    public int getId() {
        return id;
    }

    public String getLocation() {
        return location;
    }

    public EmergencySeverity getSeverity() {
        return severity;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public EmergencyStatus getStatus() {
        return status;
    }

    public int getAssignedAmbulance() {
        return assignedAmbulance;
    }

    public int getAssignedMedicalTeam() {
        return assignedMedicalTeam;
    }

    public void setStatus(EmergencyStatus status) {
        this.status = status;
    }

    public void assignResources(int ambulanceId, int medicalTeamId) {
        this.assignedAmbulance = ambulanceId;
        this.assignedMedicalTeam = medicalTeamId;
    }

    public void incrementWaitTime() {
        waitTimeBonus.addAndGet(10);
    }

    public int getWaitTimeBonus() {
        return waitTimeBonus.get();
    }

    public long getElapsedTimeInMinutes() {
        return ChronoUnit.MINUTES.between(createdAt, LocalDateTime.now());
    }

    public int getTotalPriority() {
        return severity.getPriority() + waitTimeBonus.get();
    }

    @Override
    public int compareTo(Emergency other) {
        int priorityComparison = Integer.compare(other.getTotalPriority(), this.getTotalPriority());
        if (priorityComparison != 0) {
            return priorityComparison;
        }
        return this.createdAt.compareTo(other.createdAt);
    }

    @Override
    public String toString() {
        return "Emergency{" +
                "id=" + id +
                ", severity=" + severity +
                ", location='" + location + '\'' +
                ", description='" + description + '\'' +
                ", createdAt=" + createdAt +
                ", status=" + status +
                ", priority=" + getTotalPriority() +
                ", elapsedTime=" + getElapsedTimeInMinutes() + "min" +
                '}';
    }
}