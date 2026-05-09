package deviceservice.adapter.in.web;

import deviceservice.application.service.DeviceApplicationService;
import deviceservice.domain.model.Device;
import deviceservice.domain.model.DeviceType;
import deviceservice.domain.model.UpdateDeviceStateRequest;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class DeviceController {
    private static final Logger log = LoggerFactory.getLogger(DeviceController.class);

    private final DeviceApplicationService service;

    public DeviceController(DeviceApplicationService service) {
        this.service = service;
    }

    public void health(Context ctx) {
        ctx.json(new HealthResponse("ok", "device-service"));
    }

    public void listDevices(Context ctx) {
        List<Device> devices = service.listDevices();
        ctx.json(devices);
    }

    public void getDevice(Context ctx) {
        UUID id = parseUuid(ctx, ctx.pathParam("deviceId"));
        if (id == null) return;

        Optional<Device> device = service.getDevice(id);
        if (device.isPresent()) {
            ctx.json(device.get());
        } else {
            ctx.status(HttpStatus.NOT_FOUND)
               .json(new ErrorResponse("DEVICE_NOT_FOUND", "Device was not found"));
        }
    }

    public void updateDeviceState(Context ctx) {
        UUID id = parseUuid(ctx, ctx.pathParam("deviceId"));
        if (id == null) return;

        UpdateDeviceStateRequest request = ctx.bodyAsClass(UpdateDeviceStateRequest.class);
        if (!request.hasChanges()) {
            ctx.status(HttpStatus.BAD_REQUEST)
               .json(new ErrorResponse("INVALID_REQUEST", "At least one field must be provided"));
            return;
        }

        try {
            Optional<Device> updated = service.updateDeviceState(id, request);
            if (updated.isPresent()) {
                ctx.json(updated.get());
            } else {
                ctx.status(HttpStatus.NOT_FOUND)
                   .json(new ErrorResponse("DEVICE_NOT_FOUND", "Device was not found"));
            }
        } catch (IllegalArgumentException e) {
            ctx.status(HttpStatus.BAD_REQUEST)
               .json(new ErrorResponse("INVALID_STATUS", e.getMessage()));
        }
    }

    public void listDeviceTypes(Context ctx) {
        List<DeviceType> types = service.getDeviceTypes();
        ctx.json(types);
    }

    // -- helpers --

    private UUID parseUuid(Context ctx, String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            ctx.status(HttpStatus.BAD_REQUEST)
               .json(new ErrorResponse("INVALID_UUID", "Invalid device ID format: " + raw));
            return null;
        }
    }

    private record HealthResponse(String status, String service) {}
}
