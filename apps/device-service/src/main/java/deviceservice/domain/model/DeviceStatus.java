package deviceservice.domain.model;

public enum DeviceStatus {
    online,
    offline,
    maintenance,
    removed;

    public static DeviceStatus fromString(String s) {
        for (DeviceStatus ds : values()) {
            if (ds.name().equalsIgnoreCase(s)) return ds;
        }
        throw new IllegalArgumentException("Unknown DeviceStatus: " + s);
    }
}
