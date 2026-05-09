package deviceservice.domain.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class Device {
    private final UUID id;
    private final DeviceType type;
    private final UUID locationId;
    private final Integer legacySensorId;
    private final String serialNumber;
    private final String name;
    private final String placement;
    private final DeviceStatus status;
    private final String firmwareVersion;
    private final Instant lastSeenAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    public Device(UUID id, DeviceType type, UUID locationId,
                  Integer legacySensorId, String serialNumber,
                  String name, String placement, DeviceStatus status,
                  String firmwareVersion, Instant lastSeenAt,
                  Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id);
        this.type = Objects.requireNonNull(type);
        this.locationId = Objects.requireNonNull(locationId);
        this.legacySensorId = legacySensorId;
        this.serialNumber = serialNumber;
        this.name = Objects.requireNonNull(name);
        this.placement = Objects.requireNonNull(placement);
        this.status = Objects.requireNonNull(status);
        this.firmwareVersion = firmwareVersion;
        this.lastSeenAt = Objects.requireNonNull(lastSeenAt);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public UUID getId() { return id; }
    public DeviceType getType() { return type; }
    public UUID getLocationId() { return locationId; }
    public Integer getLegacySensorId() { return legacySensorId; }
    public String getSerialNumber() { return serialNumber; }
    public String getName() { return name; }
    public String getPlacement() { return placement; }
    public DeviceStatus getStatus() { return status; }
    public String getFirmwareVersion() { return firmwareVersion; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    /** Returns a new Device with updated state fields. */
    public Device withUpdatedState(DeviceStatus newStatus, String newPlacement,
                                   String newFirmware, Instant newLastSeen) {
        DeviceStatus s = newStatus != null ? newStatus : this.status;
        String p = newPlacement != null ? newPlacement : this.placement;
        String f = newFirmware != null ? newFirmware : this.firmwareVersion;
        Instant ls = newLastSeen != null ? newLastSeen : this.lastSeenAt;
        return new Device(id, type, locationId, legacySensorId, serialNumber,
                name, p, s, f, ls, createdAt, Instant.now());
    }
}
