package ma.enset.customer.queries;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ma.enset.customer.common.CustomerMessages.*;
import jakarta.persistence.*;
@Entity
@Table(name = "customers")
public class Customer {
    @Id
    private String id;
    private String name;
    private String address;
    private String email;
    private String phone;

    protected Customer() {}

    public Customer(Created event) {
        id = event.id();
        Data data = event.data();
        name = data.name();
        address = data.address();
        email = data.email();
        phone = data.phone();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
}
