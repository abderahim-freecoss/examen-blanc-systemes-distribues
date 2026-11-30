package ma.enset.order.web;

import ma.enset.order.common.PurchaseOrderMessages.*;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ma.enset.order.queries.PurchaseOrder;
import ma.enset.order.queries.PurchaseOrderProjection;

@RestController
@RequestMapping("/orders")
public class PurchaseOrderController {
    private final CommandGateway commands;
    private final QueryGateway queries;
    private final OrderReferences references;

    public PurchaseOrderController(CommandGateway commands, QueryGateway queries, OrderReferences references) {
        this.commands = commands;
        this.queries = queries;
        this.references = references;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompletableFuture<Map<String, String>> create(@Valid @RequestBody Data data) {
        data = references.price(data);
        String id = UUID.randomUUID().toString();
        return commands.send(new Create(id, data, java.time.Instant.now())).thenApply(result -> Map.of("id", id));
    }

    @GetMapping
    public CompletableFuture<List<PurchaseOrder>> list() {
        return queries.query(new ListAll(), ResponseTypes.instanceOf(PurchaseOrderProjection.Results.class))
                .thenApply(PurchaseOrderProjection.Results::values);
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<PurchaseOrder>> find(@PathVariable String id) {
        return queries.query(new Find(id), ResponseTypes.instanceOf(PurchaseOrderProjection.Lookup.class))
                .thenApply(result -> ResponseEntity.ofNullable(result.value()));
    }

    @PutMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public CompletableFuture<Void> status(@PathVariable String id, @Valid @RequestBody StatusRequest request) {
        return commands.send(new ChangeStatus(id, request.status()));
    }
}
