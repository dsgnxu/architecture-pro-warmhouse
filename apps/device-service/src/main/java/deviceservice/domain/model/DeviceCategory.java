package deviceservice.domain.model;

public enum DeviceCategory {
    sensor,
    actuator,
    controller;

    public static DeviceCategory fromString(String s) {
        for (DeviceCategory dc : values()) {
            if (dc.name().equalsIgnoreCase(s)) return dc;
        }
        throw new IllegalArgumentException("Unknown DeviceCategory: " + s);
    }
}
