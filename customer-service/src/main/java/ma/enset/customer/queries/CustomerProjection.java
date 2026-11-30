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
    public java.util.Optional<Customer> on(Find query) {
        return repository.findById(query.id());
    }

    @QueryHandler
    public List<Customer> on(ListAll query) {
        return repository.findAll();
    }
}
