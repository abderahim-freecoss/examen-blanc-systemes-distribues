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

    public PurchaseOrderProjection(PurchaseOrderRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    @Transactional
    public void on(Created event) {
        repository.save(new PurchaseOrder(event));
    }

    @EventHandler
    @Transactional
    public void on(StatusChanged event) {
        repository.findById(event.id()).orElseThrow().changeStatus(event.status());
    }

    @QueryHandler
    public java.util.Optional<PurchaseOrder> on(Find query) {
        return repository.findById(query.id());
    }

    @QueryHandler
    public List<PurchaseOrder> on(ListAll query) {
        return repository.findAll();
    }
}
