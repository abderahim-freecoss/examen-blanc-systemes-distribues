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
    public java.util.Optional<Category> on(Find query) {
        return repository.findById(query.id());
    }

    @QueryHandler
    public List<Category> on(ListAll query) {
        return repository.findAll();
    }
}
