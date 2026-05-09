package deviceservice.adapter.out.persistence;

import deviceservice.application.port.DeviceRepository;
import deviceservice.domain.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.*;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

public class JdbcDeviceRepository implements DeviceRepository {
    private static final Logger log = LoggerFactory.getLogger(JdbcDeviceRepository.class);

    private static final String SELECT_DEVICE_COLS =
            "d.id, d.type_id, dt.code, dt.name, dt.category, dt.default_unit, dt.created_at AS type_created_at, " +
            "d.location_id, d.legacy_sensor_id, d.serial_number, " +
            "d.name, d.placement, d.status, d.firmware_version, " +
            "d.last_seen_at, d.created_at, d.updated_at";

    private static final String FROM_DEVICE_JOIN =
            "FROM devices d JOIN device_types dt ON dt.id = d.type_id";

    private final DataSource dataSource;

    public JdbcDeviceRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Device> findAll() {
        String sql = "SELECT " + SELECT_DEVICE_COLS + " " + FROM_DEVICE_JOIN + " ORDER BY d.created_at DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            List<Device> devices = new ArrayList<>();
            while (rs.next()) {
                devices.add(mapDevice(rs));
            }
            return devices;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch all devices", e);
        }
    }

    @Override
    public Optional<Device> findById(UUID id) {
        String sql = "SELECT " + SELECT_DEVICE_COLS + " " + FROM_DEVICE_JOIN + " WHERE d.id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapDevice(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch device by id: " + id, e);
        }
    }

    @Override
    public Optional<Device> updateState(UUID id, Device updated) {
        String sql = "UPDATE devices SET status = ?, placement = ?, firmware_version = ?, " +
                     "last_seen_at = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, updated.getStatus().name());
            stmt.setString(2, updated.getPlacement());
            stmt.setString(3, updated.getFirmwareVersion());
            stmt.setObject(4, updated.getLastSeenAt().atOffset(ZoneOffset.UTC));
            stmt.setObject(5, updated.getUpdatedAt().atOffset(ZoneOffset.UTC));
            stmt.setObject(6, id);

            int rows = stmt.executeUpdate();
            if (rows == 0) return Optional.empty();

            return findById(id);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update device state: " + id, e);
        }
    }

    @Override
    public List<DeviceType> findAllDeviceTypes() {
        String sql = "SELECT id, code, name, category, default_unit, created_at FROM device_types ORDER BY name";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            List<DeviceType> types = new ArrayList<>();
            while (rs.next()) {
                types.add(mapDeviceType(rs));
            }
            return types;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch device types", e);
        }
    }

    // -- mapping --

    private Device mapDevice(ResultSet rs) throws SQLException {
        DeviceType type = mapDeviceTypeFromDeviceRs(rs);
        return new Device(
                rs.getObject("id", UUID.class),
                type,
                rs.getObject("location_id", UUID.class),
                (Integer) rs.getObject("legacy_sensor_id"),
                rs.getString("serial_number"),
                rs.getString("name"),
                rs.getString("placement"),
                DeviceStatus.fromString(rs.getString("status")),
                rs.getString("firmware_version"),
                toInstant(rs, "last_seen_at"),
                toInstant(rs, "created_at"),
                toInstant(rs, "updated_at")
        );
    }

    private DeviceType mapDeviceType(ResultSet rs) throws SQLException {
        return new DeviceType(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getString("name"),
                DeviceCategory.fromString(rs.getString("category")),
                rs.getString("default_unit"),
                toInstant(rs, "created_at")
        );
    }

    private DeviceType mapDeviceTypeFromDeviceRs(ResultSet rs) throws SQLException {
        return new DeviceType(
                rs.getObject("type_id", UUID.class),
                rs.getString("code"),
                rs.getString("name"),
                DeviceCategory.fromString(rs.getString("category")),
                rs.getString("default_unit"),
                toInstant(rs, "type_created_at")
        );
    }

    private static Instant toInstant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime odt = rs.getObject(column, OffsetDateTime.class);
        return odt != null ? odt.toInstant() : null;
    }
}
