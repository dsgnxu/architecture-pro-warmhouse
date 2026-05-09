package deviceservice.adapter.out.event;

import deviceservice.application.port.EventPublisher;
import deviceservice.domain.event.DomainEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogEventPublisher implements EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(LogEventPublisher.class);
    private final ObjectMapper mapper;

    public LogEventPublisher() {
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    public void publish(DomainEvent event) {
        try {
            String json = mapper.writeValueAsString(event);
            log.info("[EVENT] {} | {}", event.getType(), json);
        } catch (Exception e) {
            log.error("Failed to serialize event {}: {}", event.getType(), e.getMessage());
        }
    }

    @Override
    public void close() {
        // no-op for log-based publisher
    }
}
