package ma.enset.order.commands;

import org.axonframework.modelling.command.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.spring.stereotype.Aggregate;
import ma.enset.order.common.PurchaseOrderMessages.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
@Aggregate
public class PurchaseOrderAggregate {
    @AggregateIdentifier
    private String id;
    private OrderStatus status;

    protected PurchaseOrderAggregate() {}

    @CommandHandler
    public PurchaseOrderAggregate(Create command) {
        AggregateLifecycle.apply(new Created(command.id(), command.data(), command.orderedAt()));
    }

    @EventSourcingHandler
    public void on(Created event) {
        id = event.id();
        status = OrderStatus.CREEE;
    }

    @CommandHandler
    public void changeStatus(ChangeStatus command) {
        if (!status.allows(command.status())) {
            throw new IllegalArgumentException("Transition de statut non autorisée");
        }
        AggregateLifecycle.apply(new StatusChanged(command.id(), command.status()));
    }

    @EventSourcingHandler
    public void on(StatusChanged event) {
        status = event.status();
    }
}
