package ma.enset.inventory.queries;

import ma.enset.inventory.common.ProductMessages.*;
import java.util.List;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductProjection {
    private final ProductRepository repository;

    public ProductProjection(ProductRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    @Transactional
    public void on(Created event) {
        repository.save(new Product(event));
    }

    @QueryHandler
    public java.util.Optional<Product> on(Find query) {
        return repository.findById(query.id());
    }

    @QueryHandler
    public List<Product> on(ListAll query) {
        return repository.findAll();
    }
}
