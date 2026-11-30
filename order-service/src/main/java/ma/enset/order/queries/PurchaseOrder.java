package ma.enset.order.queries;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ma.enset.order.common.PurchaseOrderMessages.*;
import jakarta.persistence.*;
@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {
    @Id
    private String id;
    private String customerId;
    private LocalDate deliveryDate;
    private String deliveryAddress;
    @Column(name = "order_lines")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    private List<OrderLine> lines;
    private Instant orderedAt;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    protected PurchaseOrder() {}

    public PurchaseOrder(Created event) {
        id = event.id();
        Data data = event.data();
        customerId = data.customerId();
        deliveryDate = data.deliveryDate();
        deliveryAddress = data.deliveryAddress();
        lines = data.lines();
        orderedAt = event.orderedAt();
        status = OrderStatus.CREEE;
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public LocalDate getDeliveryDate() { return deliveryDate; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public List<OrderLine> getLines() { return lines; }
    public Instant getOrderedAt() { return orderedAt; }
    public OrderStatus getStatus() { return status; }
    public void changeStatus(OrderStatus status) { this.status = status; }
    public BigDecimal getTotal() { return lines.stream().map(OrderLine::total).reduce(BigDecimal.ZERO, BigDecimal::add); }
}

