package ma.enset.inventory.common;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
public final class ProductMessages {
    private ProductMessages() {}

    public enum ProductStatus { DISPONIBLE, RUPTURE, PRODUCTION, ABANDON }

    public record Data(@NotBlank @Size(max = 150) String name, @NotBlank @Size(max = 36) String categoryId, @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price, @PositiveOrZero int stock, @NotNull ProductStatus status) {}

    public record Create(@org.axonframework.modelling.command.TargetAggregateIdentifier String id, Data data) {}
    public record Created(String id, Data data) {}
    public record Find(String id) {}
    public record ListAll() {}
}
