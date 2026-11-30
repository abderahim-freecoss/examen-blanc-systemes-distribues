package ma.enset.order.web;


import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import ma.enset.order.common.PurchaseOrderMessages.Data;
import ma.enset.order.common.PurchaseOrderMessages.OrderLine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderReferences {
    private final RestClient customers;
    private final RestClient inventory;

    public OrderReferences(RestClient.Builder builder,
                           @Value("${CUSTOMER_URL:http://localhost:8081}") String customerUrl,
                           @Value("${INVENTORY_URL:http://localhost:8082}") String inventoryUrl) {
        customers = builder.clone().baseUrl(customerUrl).build();
        inventory = builder.clone().baseUrl(inventoryUrl).build();
    }

    public Data price(Data data) {
        read(customers, "/customers/{id}", data.customerId(), CustomerRef.class);
        Map<String, Long> quantities = data.lines().stream().collect(
                Collectors.groupingBy(OrderLine::productId, Collectors.summingLong(OrderLine::quantity)));
        Map<String, ProductRef> products = quantities.keySet().stream().collect(
                Collectors.toMap(id -> id, id -> read(inventory, "/products/{id}", id, ProductRef.class)));
        quantities.forEach((id, quantity) -> {
            ProductRef product = products.get(id);
            if (!"DISPONIBLE".equals(product.status()) || quantity > product.stock()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Stock insuffisant ou produit indisponible");
            }
        });
        var lines = data.lines().stream().map(line -> new OrderLine(UUID.randomUUID().toString(),
                line.productId(), line.quantity(), products.get(line.productId()).price(), line.discountPercent())).toList();
        return new Data(data.customerId(), data.deliveryDate(), data.deliveryAddress(), lines);
    }

    private <T> T read(RestClient client, String path, String id, Class<T> type) {
        try {
            return client.get().uri(path, id).retrieve().body(type);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Référence inconnue");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service métier indisponible", e);
        }
    }

    record CustomerRef(String id) {}
    record ProductRef(BigDecimal price, int stock, String status) {}
}
