package ma.enset.order.queries;


import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "order_outbox")
public class OrderOutbox {
    @Id
    private String id;
    private Instant orderedAt;
    @Column(precision = 24, scale = 2)
    private BigDecimal total;
    private boolean sent;

    protected OrderOutbox() {}

    public OrderOutbox(PurchaseOrder order) {
        id = order.getId();
        orderedAt = order.getOrderedAt();
        total = order.getTotal();
    }

    public String id() { return id; }
    public Instant orderedAt() { return orderedAt; }
    public BigDecimal total() { return total; }
    public void markSent() { sent = true; }
}
