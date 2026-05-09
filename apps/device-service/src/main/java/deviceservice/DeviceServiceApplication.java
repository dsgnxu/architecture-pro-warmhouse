package deviceservice;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import deviceservice.adapter.in.web.DeviceController;
import deviceservice.adapter.in.web.ErrorHandler;
import deviceservice.adapter.out.event.LogEventPublisher;
import deviceservice.adapter.out.persistence.JdbcDeviceRepository;
import deviceservice.application.port.DeviceRepository;
import deviceservice.application.port.EventPublisher;
import deviceservice.application.service.DeviceApplicationService;
import deviceservice.config.DatabaseConfig;
import io.javalin.Javalin;
import io.javalin.http.HttpStatus;
import io.javalin.json.JavalinJackson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DeviceServiceApplication {
    private static final Logger log = LoggerFactory.getLogger(DeviceServiceApplication.class);

    public static void main(String[] args) {
        // --- config ---
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8083"));
        String dbUrl = System.getenv().getOrDefault("DATABASE_URL",
                "jdbc:postgresql://localhost:5432/device_db");
        String dbUser = System.getenv().getOrDefault("DATABASE_USER", "postgres");
        String dbPass = System.getenv().getOrDefault("DATABASE_PASSWORD", "");

        // --- infrastructure ---
        DatabaseConfig dbConfig = new DatabaseConfig(dbUrl, dbUser, dbPass);
        DeviceRepository repository = new JdbcDeviceRepository(dbConfig.getDataSource());
        EventPublisher eventPublisher = new LogEventPublisher();

        // --- application ---
        DeviceApplicationService service = new DeviceApplicationService(repository, eventPublisher);

        // --- web adapter ---
        DeviceController controller = new DeviceController(service);

        // Configure Jackson: ISO-8601 strings for Instant, ignore unknown props
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        Javalin app = Javalin.create(config -> {
            config.showJavalinBanner = false;
            config.jsonMapper(new JavalinJackson(mapper, false));
        });

        ErrorHandler.register(app);

        // health
        app.get("/health", controller::health);

        // device routes (matching To-Be OpenAPI spec)
        app.get("/devices", controller::listDevices);
        app.get("/devices/{deviceId}", controller::getDevice);
        app.patch("/devices/{deviceId}/state", controller::updateDeviceState);
        app.get("/device-types", controller::listDeviceTypes);

        // catch-all for unknown routes
        app.options("/*", ctx -> ctx.status(HttpStatus.OK));
        app.error(HttpStatus.NOT_FOUND, ctx ->
                ctx.json(new deviceservice.adapter.in.web.ErrorResponse("NOT_FOUND", "Route not found")));

        // --- startup ---
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down device-service...");
            app.stop();
            eventPublisher.close();
            dbConfig.close();
            log.info("Device-service shut down complete");
        }));

        app.start(port);
        log.info("Device Management Service started on :{}", port);
    }
}
