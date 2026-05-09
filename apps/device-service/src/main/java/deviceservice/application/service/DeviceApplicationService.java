package deviceservice.application.service;

import deviceservice.application.port.DeviceRepository;
import deviceservice.application.port.EventPublisher;
import deviceservice.domain.event.DomainEvent;
import deviceservice.domain.model.Device;
import deviceservice.domain.model.DeviceType;
import deviceservice.domain.model.UpdateDeviceStateRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class DeviceApplicationService {
    private final DeviceRepository repository;
    private final EventPublisher eventPublisher;

    public DeviceApplicationService(DeviceRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    public List<Device> listDevices() {
        return repository.findAll();
    }

    public Optional<Device> getDevice(UUID id) {
        return repository.findById(id);
    }

    public Optional<Device> updateDeviceState(UUID id, UpdateDeviceStateRequest request) {
        if (!request.hasChanges()) {
            return Optional.empty();
        }

        Optional<Device> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        Device current = existing.get();
        Device updated = current.withUpdatedState(
                request.getStatus(),
                request.getPlacement(),
                request.getFirmwareVersion(),
                request.getLastSeenAt()
        );

        Optional<Device> saved = repository.updateState(id, updated);
        saved.ifPresent(device ->
                eventPublisher.publish(new DomainEvent(
                        DomainEvent.Type.DeviceUpdated, device.getId(), request))
        );
        return saved;
    }

    public List<DeviceType> getDeviceTypes() {
        return repository.findAllDeviceTypes();
    }
}
