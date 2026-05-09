package deviceservice.application.port;

import deviceservice.domain.model.Device;
import deviceservice.domain.model.DeviceType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceRepository {
    List<Device> findAll();
    Optional<Device> findById(UUID id);
    Optional<Device> updateState(UUID id, Device updated);
    List<DeviceType> findAllDeviceTypes();
}
