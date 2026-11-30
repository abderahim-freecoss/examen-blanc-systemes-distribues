package ma.enset.order.queries;


import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderOutboxRepository extends JpaRepository<OrderOutbox, String> {
    List<OrderOutbox> findTop50BySentFalseOrderByOrderedAtAsc();
}
