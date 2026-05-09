package deviceservice.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public class UpdateDeviceStateRequest {
    private final DeviceStatus status;
    private final String placement;
    private final String firmwareVersion;
    private final Instant lastSeenAt;

    public UpdateDeviceStateRequest(
            @JsonProperty("status") DeviceStatus status,
            @JsonProperty("placement") String placement,
            @JsonProperty("firmwareVersion") String firmwareVersion,
            @JsonProperty("lastSeenAt") Instant lastSeenAt) {
        this.status = status;
        this.placement = placement;
        this.firmwareVersion = firmwareVersion;
        this.lastSeenAt = lastSeenAt;
    }

    public DeviceStatus getStatus() { return status; }
    public String getPlacement() { return placement; }
    public String getFirmwareVersion() { return firmwareVersion; }
    public Instant getLastSeenAt() { return lastSeenAt; }

    public boolean hasChanges() {
        return status != null || placement != null || firmwareVersion != null || lastSeenAt != null;
    }
}
