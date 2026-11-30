package ma.enset.inventory.queries;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ma.enset.inventory.common.CategoryMessages.*;
import jakarta.persistence.*;
@Entity
@Table(name = "categories")
public class Category {
    @Id
    private String id;
    private String name;
    private String description;

    protected Category() {}

    public Category(Created event) {
        id = event.id();
        Data data = event.data();
        name = data.name();
        description = data.description();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
}
