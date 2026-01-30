package bootcamp.micro.account_service.client.dto;

public record CustomerExternalResponse(
        String id,
        String name,
        String type,
        String profile, // <--- Agregamos esto: STANDARD, VIP o PYME
        String taxId
) {}
