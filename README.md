

Microservicio desarrollado con Spring Boot para la gestión de parámetros de configuración del sistema de logística de transporte. Permite la administración centralizada de configuraciones del sistema mediante una API REST.





## Endpoints API

### Parámetros del Sistema

- `GET /config/sys_parameters/all` - Obtener todos los parámetros
- `GET /config/sys_parameters/{param_key}` - Obtener parámetro específico
- `PUT /config/sys_parameters/{param_key}` - Actualizar parámetro
- `POST /config/sys_parameters/{param_key}/routes` - Agregar nueva ruta a un parámetro


### Base de Datos

El microservicio se conecta a PostgreSQL con la siguiente configuración:

- **Host**: localhost
- **Puerto**: 5434
- **Base de datos**: logistic_dev_db
- **Esquema**: transport_logistics

### Puerto de Aplicación

- **Puerto**: 8081

## Instalación y Ejecución

### Prerrequisitos

- Java 17 o superior
- Maven 3.6 o superior
- PostgreSQL 12 o superior
