package ma.enset.inventory.common;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
public final class CategoryMessages {
    private CategoryMessages() {}

    public record Data(@NotBlank @Size(max = 150) String name, @NotBlank @Size(max = 255) String description) {}

    public record Create(@org.axonframework.modelling.command.TargetAggregateIdentifier String id, Data data) {}
    public record Created(String id, Data data) {}
    public record Find(String id) {}
    public record ListAll() {}
}
