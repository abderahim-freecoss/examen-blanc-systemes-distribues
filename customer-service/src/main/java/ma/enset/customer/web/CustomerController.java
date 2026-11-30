package ma.enset.customer.web;

import ma.enset.customer.common.CustomerMessages.*;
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
import ma.enset.customer.queries.Customer;
import ma.enset.customer.queries.CustomerProjection;

@RestController
@RequestMapping("/customers")
public class CustomerController {
    private final CommandGateway commands;
    private final QueryGateway queries;

    public CustomerController(CommandGateway commands, QueryGateway queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompletableFuture<Map<String, String>> create(@Valid @RequestBody Data data) {
        String id = UUID.randomUUID().toString();
        return commands.send(new Create(id, data)).thenApply(result -> Map.of("id", id));
    }

    @GetMapping
    public CompletableFuture<List<Customer>> list() {
        return queries.query(new ListAll(), ResponseTypes.instanceOf(CustomerProjection.Results.class))
                .thenApply(CustomerProjection.Results::values);
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<Customer>> find(@PathVariable String id) {
        return queries.query(new Find(id), ResponseTypes.instanceOf(CustomerProjection.Lookup.class))
                .thenApply(result -> ResponseEntity.ofNullable(result.value()));
    }
}
