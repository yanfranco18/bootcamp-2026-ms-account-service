# Account Service

Microservicio reactivo encargado de la gestión de cuentas bancarias (Ahorros, Corriente, Plazo Fijo) en el sistema bancario.


**Comando Docker para MongoDB:**
```bash
docker run -d --name account-mongodb -p 27018:27017 -e MONGO_INITDB_ROOT_USERNAME=admin -e MONGO_INITDB_ROOT_PASSWORD=password123 mongo:latest
```

**Explicación del comando:**
- `docker run -d`: Ejecuta el contenedor en segundo plano (detached).
- `--name account-mongodb`: Asigna un nombre al contenedor para identificarlo fácilmente.
- `-p 27018:27017`: Redirige el tráfico del puerto 27018 de tu máquina al puerto 27017 del contenedor (útil si ya tienes otro Mongo en el 27017).
- `-e MONGO_INITDB_ROOT_USERNAME=admin`: Define el usuario administrador.
- `-e MONGO_INITDB_ROOT_PASSWORD=password123`: Define la contraseña del administrador.
- `mongo:latest`: Descarga y usa la última versión de la imagen de MongoDB.

## Tecnologías

- **Java 17**
- **Spring Boot 3** (WebFlux para programación reactiva)
- **MongoDB** (Persistencia de datos)
- **Maven** (Gestión de dependencias)

## Características

- Gestión de cuentas: Ahorros, Corriente, Plazo Fijo.
- Validación de reglas de negocio según tipo de cliente (Personal/Empresarial).
- Comunicación con **Customer Service** para validación de clientes.
- Exposición de endpoints REST reactivos.

## Endpoints

### Cuentas
| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/v1/accounts` | Crea una nueva cuenta. Requiere validación de cliente. |
| GET | `/api/v1/accounts/{id}` | Obtiene una cuenta por su ID. |
| GET | `/api/v1/accounts/customer/{customerId}` | Lista todas las cuentas de un cliente específico. |
| PATCH | `/api/v1/accounts/{id}/balance` | Actualiza el saldo de una cuenta (Uso interno). |

## Configuración

### Variables de Entorno y `application.yaml`

El servicio requiere las siguientes configuraciones:

```yaml
server:
  port: 8081

spring:
  data:
    mongodb:
      uri: mongodb://admin:password123@localhost:27018/account_db?authSource=admin

application:
  services:
    customer-url: http://localhost:8080/api/v1/customers # URL del microservicio de clientes
```

## Diagramas de Secuencia

Para ver el detalle del flujo de cada endpoint, consulta el archivo [diagrama-secuencia.md](diagrama-secuencia.md).

## Ejecución

### Requisitos previos
- Customer Service ejecutándose en el puerto 8080.
- MongoDB ejecutándose en el puerto 27018.



### Comando
```bash
mvn spring-boot:run
```
