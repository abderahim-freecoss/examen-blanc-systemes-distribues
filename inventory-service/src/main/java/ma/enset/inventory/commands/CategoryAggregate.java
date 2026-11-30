package ma.enset.inventory.commands;

import org.axonframework.modelling.command.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.spring.stereotype.Aggregate;
import ma.enset.inventory.common.CategoryMessages.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
@Aggregate
public class CategoryAggregate {
    @AggregateIdentifier
    private String id;

    protected CategoryAggregate() {}

    @CommandHandler
    public CategoryAggregate(Create command) {
        AggregateLifecycle.apply(new Created(command.id(), command.data()));
    }

    @EventSourcingHandler
    public void on(Created event) {
        id = event.id();
    }
}
