package ma.enset.order.common;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
public final class PurchaseOrderMessages {
    private PurchaseOrderMessages() {}

    public enum OrderStatus {
        CREEE, ACTIVEE, ABANDONNEE, EN_PREPARATION, EXPEDIEE, LIVREE;

        public boolean allows(OrderStatus next) {
            return switch (this) {
                case CREEE -> next == ACTIVEE || next == ABANDONNEE;
                case ACTIVEE -> next == EN_PREPARATION || next == ABANDONNEE;
                case EN_PREPARATION -> next == EXPEDIEE;
                case EXPEDIEE -> next == LIVREE;
                case ABANDONNEE, LIVREE -> false;
            };
        }
    }

    public record OrderLine(String id, @NotBlank @Size(max = 36) String productId,
                            @Positive int quantity, BigDecimal unitPrice,
                            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2)
                            BigDecimal discountPercent) {
        public BigDecimal total() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity))
                    .multiply(BigDecimal.ONE.subtract(discountPercent.movePointLeft(2)))
                    .setScale(2, java.math.RoundingMode.HALF_UP);
        }
    }

    public record Data(@NotBlank @Size(max = 36) String customerId, @NotNull @FutureOrPresent LocalDate deliveryDate, @NotBlank @Size(max = 255) String deliveryAddress, @NotEmpty @Size(max = 100) List<@NotNull @Valid OrderLine> lines) {}

    public record Create(@org.axonframework.modelling.command.TargetAggregateIdentifier String id, Data data, Instant orderedAt) {}
    public record Created(String id, Data data, Instant orderedAt) {}
    public record ChangeStatus(@org.axonframework.modelling.command.TargetAggregateIdentifier String id, OrderStatus status) {}
    public record StatusChanged(String id, OrderStatus status) {}
    public record StatusRequest(@NotNull OrderStatus status) {}
    public record Find(String id) {}
    public record ListAll() {}
}

