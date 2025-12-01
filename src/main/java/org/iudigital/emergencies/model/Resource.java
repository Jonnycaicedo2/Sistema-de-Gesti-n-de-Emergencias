package org.iudigital.emergencies.model;

import org.iudigital.emergencies.model.enums.ResourceType;
import org.iudigital.emergencies.model.enums.ResourceStatus;

import java.util.concurrent.atomic.AtomicReference;

public class Resource {

    private final int id;
    private final ResourceType type;
    private final String name;
    private final AtomicReference<ResourceStatus> status = new AtomicReference<>(ResourceStatus.AVAILABLE);

    public Resource(int id, ResourceType type, String name) {
        this.id = id;
        this.type = type;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public ResourceType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public ResourceStatus getStatus() {
        return status.get();
    }

    public void setStatus(ResourceStatus newStatus) {
        status.set(newStatus);
    }

    public boolean trySetStatus(ResourceStatus expectedStatus, ResourceStatus newStatus) {
        return status.compareAndSet(expectedStatus, newStatus);
    }

    @Override
    public String toString() {
        return "Resource{" +
                "id=" + id +
                ", type=" + type +
                ", name='" + name + '\'' +
                ", status=" + status +
                '}';
    }
}