package bootcamp.micro.account_service.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(
        String id,
        String accountNumber,
        String type,
        BigDecimal balance,
        BigDecimal maintenanceFee, // <--- Para transparencia del cliente
        Integer maxFreeTransactions,    // <--- para cobro comision
        Integer transactionCount,       // <---  para cobro comision
        BigDecimal transactionFeeAmount, // <---  para cobro comision
        String customerId,
        LocalDateTime createdAt
) {}
