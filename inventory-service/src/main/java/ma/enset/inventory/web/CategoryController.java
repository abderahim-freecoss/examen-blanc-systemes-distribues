package ma.enset.inventory.web;

import ma.enset.inventory.common.CategoryMessages.*;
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
import ma.enset.inventory.queries.Category;

@RestController
@RequestMapping("/categories")
public class CategoryController {
    private final CommandGateway commands;
    private final QueryGateway queries;

    public CategoryController(CommandGateway commands, QueryGateway queries) {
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
    public CompletableFuture<List<Category>> list() {
        return queries.query(new ListAll(), ResponseTypes.multipleInstancesOf(Category.class));
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<Category>> find(@PathVariable String id) {
        return queries.query(new Find(id), ResponseTypes.optionalInstanceOf(Category.class))
                .thenApply(ResponseEntity::of);
    }
}
