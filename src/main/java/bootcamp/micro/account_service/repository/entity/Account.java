package bootcamp.micro.account_service.repository.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "accounts")
public class Account {
    @Id
    private String id;
    @Indexed(unique = true)
    private String accountNumber; // Número único de cuenta
    private String type; // SAVINGS, CURRENT, FIXED_TERM
    private BigDecimal balance;
    private BigDecimal maintenanceFee; // <--- Nuevo campo: Comisión de mantenimiento
    // --- Campos para control de transacciones cobro comision---
    private Integer maxFreeTransactions;    // Límite de movimientos gratuitos
    private Integer transactionCount;       // Contador actual de movimientos
    private BigDecimal transactionFeeAmount; // Costo por movimiento excedido
    private String customerId; // ID proveniente del microservicio Customer
    private LocalDateTime createdAt;
}
