package deviceservice.domain.event;

import java.time.Instant;
import java.util.UUID;

public class DomainEvent {
    public enum Type {
        DeviceRegistered,
        DeviceUpdated,
        DeviceRemoved
    }

    private final UUID id;
    private final Type type;
    private final UUID deviceId;
    private final Instant timestamp;
    private final Object data;

    public DomainEvent(Type type, UUID deviceId, Object data) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.deviceId = deviceId;
        this.timestamp = Instant.now();
        this.data = data;
    }

    public UUID getId() { return id; }
    public Type getType() { return type; }
    public UUID getDeviceId() { return deviceId; }
    public Instant getTimestamp() { return timestamp; }
    public Object getData() { return data; }
}
