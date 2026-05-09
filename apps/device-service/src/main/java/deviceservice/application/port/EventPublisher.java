package deviceservice.application.port;

import deviceservice.domain.event.DomainEvent;

public interface EventPublisher {
    void publish(DomainEvent event);
    void close();
}
