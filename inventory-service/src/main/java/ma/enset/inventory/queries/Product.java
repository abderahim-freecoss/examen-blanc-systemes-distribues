package ma.enset.inventory.queries;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ma.enset.inventory.common.ProductMessages.*;
import jakarta.persistence.*;
@Entity
@Table(name = "products")
public class Product {
    @Id
    private String id;
    private String name;
    private String categoryId;
    @Column(precision = 12, scale = 2)
    private BigDecimal price;
    private int stock;
    @Enumerated(EnumType.STRING)
    private ProductStatus status;

    protected Product() {}

    public Product(Created event) {
        id = event.id();
        Data data = event.data();
        name = data.name();
        categoryId = data.categoryId();
        price = data.price();
        stock = data.stock();
        status = data.status();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategoryId() { return categoryId; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    public ProductStatus getStatus() { return status; }
}
