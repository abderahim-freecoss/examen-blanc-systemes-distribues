package ma.enset.customer.queries;

import ma.enset.customer.common.CustomerMessages.*;
import java.util.List;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerProjection {
    private final CustomerRepository repository;

    public CustomerProjection(CustomerRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    @Transactional
    public void on(Created event) {
        repository.save(new Customer(event));
    }

    @QueryHandler
    public Lookup on(Find query) {
        return new Lookup(repository.findById(query.id()).orElse(null));
    }

    @QueryHandler
    public Results on(ListAll query) {
        return new Results(repository.findAll());
    }

    public record Lookup(Customer value) {}
    public record Results(List<Customer> values) {}
}
