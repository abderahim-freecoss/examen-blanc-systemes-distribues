package ma.enset.inventory.web;

import ma.enset.inventory.common.ProductMessages.*;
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
import ma.enset.inventory.queries.Product;
import ma.enset.inventory.queries.ProductProjection;
import ma.enset.inventory.queries.CategoryProjection;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/products")
public class ProductController {
    private final CommandGateway commands;
    private final QueryGateway queries;

    public ProductController(CommandGateway commands, QueryGateway queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompletableFuture<Map<String, String>> create(@Valid @RequestBody Data data) {
        if (queries.query(new ma.enset.inventory.common.CategoryMessages.Find(data.categoryId()),
                ResponseTypes.instanceOf(CategoryProjection.Lookup.class)).join().value() == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Catégorie inconnue");
        }
        String id = UUID.randomUUID().toString();
        return commands.send(new Create(id, data)).thenApply(result -> Map.of("id", id));
    }

    @GetMapping
    public CompletableFuture<List<Product>> list() {
        return queries.query(new ListAll(), ResponseTypes.instanceOf(ProductProjection.Results.class))
                .thenApply(ProductProjection.Results::values);
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<Product>> find(@PathVariable String id) {
        return queries.query(new Find(id), ResponseTypes.instanceOf(ProductProjection.Lookup.class))
                .thenApply(result -> ResponseEntity.ofNullable(result.value()));
    }
}
