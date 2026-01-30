package bootcamp.micro.account_service.mapper;

import bootcamp.micro.account_service.controller.dto.AccountRequest;
import bootcamp.micro.account_service.controller.dto.AccountResponse;
import bootcamp.micro.account_service.repository.entity.Account;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface AccountMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "balance", source = "initialBalance")
    // Ignoramos los campos de reglas de negocio en el mapeo inicial
    // porque se asignan manualmente en el método applyBusinessRules
    @Mapping(target = "maintenanceFee", ignore = true)
    @Mapping(target = "maxFreeTransactions", ignore = true)
    @Mapping(target = "transactionCount", ignore = true)
    @Mapping(target = "transactionFeeAmount", ignore = true)
    Account toEntity(AccountRequest request);

    // Mapea automáticamente todos los campos hacia el Response,
    // incluyendo los nuevos campos de límites y comisiones.
    AccountResponse toResponse(Account entity);
}
