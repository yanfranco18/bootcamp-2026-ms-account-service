# Diagramas de Secuencia - Account Service

## 1. Crear Cuenta (POST /api/v1/accounts)
Este flujo valida la existencia del cliente y aplica reglas de negocio según el tipo de cliente (Personal/Empresarial) antes de crear la cuenta.

```mermaid
sequenceDiagram
    autonumber
    actor Client as Cliente/API Consumer
    participant Controller as AccountController
    participant Service as AccountService
    participant CustomerClient as Customer WebClient
    participant CustomerService as Customer Microservice
    participant Repository as AccountRepository
    participant DB as MongoDB

    Client->>Controller: POST /api/v1/accounts <br/> {customerId, type, ...}
    Controller->>Service: create(request)
    Service->>CustomerClient: getCustomerById(customerId)
    CustomerClient->>CustomerService: GET /api/v1/customers/{id}
    
    alt Cliente No Existe
        CustomerService-->>CustomerClient: 404 Not Found (or Empty)
        CustomerClient-->>Service: Mono.empty() -> Error(404)
        Service-->>Controller: Error CustomerException
        Controller-->>Client: 404 Not Found
    else Cliente Existe
        CustomerService-->>CustomerClient: 200 OK (Customer Data)
        CustomerClient-->>Service: CustomerResponse
        
        Service->>Service: validateRulesByCustomerType(customer, request)
        
        par Validar Unicidad y Reglas
            Service->>Repository: findByAccountNumber(accountNumber)
            Repository->>DB: Query
            DB-->>Repository: Result (Empty if new)
            
            Service->>Repository: findByCustomerId(customerId)
            Repository->>DB: Query account list
            DB-->>Repository: List<Account>
        end

        alt Reglas de Negocio Fallan
            Service-->>Controller: Error Exception
            Controller-->>Client: 400 Bad Request
        else Validaciones Exitosas
            Service->>Repository: save(account)
            Repository->>DB: Insert Doc
            DB-->>Repository: Account Entity
            Repository-->>Service: Account Entity
            Service-->>Controller: AccountResponse
            Controller-->>Client: 201 Created
        end
    end
```

## 2. Obtener Cuentas por Cliente (GET /api/v1/accounts/customer/{customerId})
Obtiene toda la lista de cuentas asociadas a un cliente específico.

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Controller as AccountController
    participant Service as AccountService
    participant Repository as AccountRepository
    participant DB as MongoDB

    Client->>Controller: GET /api/v1/accounts/customer/{id}
    Controller->>Service: findByCustomerId(id)
    Service->>Repository: findByCustomerId(id)
    Repository->>DB: Query
    DB-->>Repository: List<Account>
    Repository-->>Service: List<Account>
    Service-->>Controller: Flux<AccountResponse>
    Controller-->>Client: 200 OK [List]
```

## 3. Obtener Cuenta por ID (GET /api/v1/accounts/{id})
Recupera el detalle de una cuenta específica.

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Controller as AccountController
    participant Service as AccountService
    participant Repository as AccountRepository
    participant DB as MongoDB

    Client->>Controller: GET /api/v1/accounts/{id}
    Controller->>Service: findById(id)
    Service->>Repository: findById(id)
    Repository->>DB: Find by ID
    
    alt Cuenta No Encontrada
        DB-->>Repository: Empty
        Repository-->>Service: Mono.empty()
        Service-->>Controller: Mono.error(404)
        Controller-->>Client: 404 Not Found
    else Cuenta Encontrada
        DB-->>Repository: Account Entity
        Repository-->>Service: Account Entity
        Service-->>Controller: AccountResponse
        Controller-->>Client: 200 OK {Account}
    end
```

## 4. Actualizar Saldo (PATCH /api/v1/accounts/{id}/balance)
Actualiza el saldo de una cuenta (usado internamente por Transaction Service).

```mermaid
sequenceDiagram
    autonumber
    actor Client as Transaction Service
    participant Controller as AccountController
    participant Service as AccountService
    participant Repository as AccountRepository
    participant DB as MongoDB

    Client->>Controller: PATCH /api/v1/accounts/{id}/balance?amount=X
    Controller->>Service: updateBalance(id, amount)
    Service->>Repository: findById(id)
    Repository->>DB: Query
    
    alt Cuenta No Existe
        DB-->>Repository: Empty
        Repository-->>Service: Mono.empty()
        Service-->>Controller: Error 404
        Controller-->>Client: 404 Not Found
    else Cuenta Existe
        DB-->>Repository: Account Entity
        Service->>Service: Update Balance Logic
        Service->>Repository: save(account)
        Repository->>DB: Update Doc
        DB-->>Repository: Updated Account
        Repository-->>Service: Void
        Service-->>Controller: Void
        Controller-->>Client: 204 No Content
    end
```
