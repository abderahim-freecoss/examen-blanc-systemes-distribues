package ma.enset.order.queries;

import ma.enset.order.common.PurchaseOrderMessages.*;
import java.util.List;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseOrderProjection {
    private final PurchaseOrderRepository repository;
    private final OrderOutboxRepository outbox;

    public PurchaseOrderProjection(PurchaseOrderRepository repository, OrderOutboxRepository outbox) {
        this.repository = repository;
        this.outbox = outbox;
    }

    @EventHandler
    @Transactional
    public void on(Created event) {
        PurchaseOrder order = repository.save(new PurchaseOrder(event));
        if (!outbox.existsById(event.id())) {
            outbox.save(new OrderOutbox(order));
        }
    }

    @EventHandler
    @Transactional
    public void on(StatusChanged event) {
        repository.findById(event.id()).orElseThrow().changeStatus(event.status());
    }

    @QueryHandler
    public Lookup on(Find query) {
        return new Lookup(repository.findById(query.id()).orElse(null));
    }

    @QueryHandler
    public Results on(ListAll query) {
        return new Results(repository.findAll());
    }

    public record Lookup(PurchaseOrder value) {}
    public record Results(List<PurchaseOrder> values) {}
}

