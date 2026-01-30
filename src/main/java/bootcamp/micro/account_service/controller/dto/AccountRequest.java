package bootcamp.micro.account_service.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountRequest(
        @NotBlank(message = "El número de cuenta es obligatorio")
        String accountNumber,

        @NotBlank(message = "El tipo de cuenta (SAVINGS, CURRENT, FIXED_TERM) es obligatorio")
        String type,

        @NotNull(message = "El saldo inicial es obligatorio")
        @PositiveOrZero(message = "El monto de apertura debe ser mayor a cero.")
        BigDecimal initialBalance,

        @NotBlank(message = "El ID del cliente es obligatorio")
        String customerId,
        LocalDateTime createdAt
) {}
