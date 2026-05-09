package deviceservice.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class DeviceType {
    private final UUID id;
    private final String code;
    private final String name;
    private final DeviceCategory category;
    private final String defaultUnit;
    private final Instant createdAt;

    public DeviceType(UUID id, String code, String name, DeviceCategory category,
                      String defaultUnit, Instant createdAt) {
        this.id = Objects.requireNonNull(id);
        this.code = Objects.requireNonNull(code);
        this.name = Objects.requireNonNull(name);
        this.category = Objects.requireNonNull(category);
        this.defaultUnit = defaultUnit;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    @JsonProperty("id")
    public UUID getId() { return id; }

    @JsonProperty("code")
    public String getCode() { return code; }

    @JsonProperty("name")
    public String getName() { return name; }

    @JsonProperty("category")
    public DeviceCategory getCategory() { return category; }

    @JsonProperty("defaultUnit")
    public String getDefaultUnit() { return defaultUnit; }

    @JsonProperty("createdAt")
    public Instant getCreatedAt() { return createdAt; }

    @JsonIgnore
    public boolean isSensor() { return category == DeviceCategory.sensor; }

    @JsonIgnore
    public boolean isController() { return category == DeviceCategory.controller; }
}
