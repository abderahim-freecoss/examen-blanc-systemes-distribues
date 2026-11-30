package ma.enset.inventory.queries;

import ma.enset.inventory.common.CategoryMessages.*;
import java.util.List;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryProjection {
    private final CategoryRepository repository;

    public CategoryProjection(CategoryRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    @Transactional
    public void on(Created event) {
        repository.save(new Category(event));
    }

    @QueryHandler
    public Lookup on(Find query) {
        return new Lookup(repository.findById(query.id()).orElse(null));
    }

    @QueryHandler
    public Results on(ListAll query) {
        return new Results(repository.findAll());
    }

    public record Lookup(Category value) {}
    public record Results(List<Category> values) {}
}
