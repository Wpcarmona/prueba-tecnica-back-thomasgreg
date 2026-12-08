# Backend – Tienda

API REST de e-commerce hecha con Spring Boot 3.5 y Java 21. Gestiona usuarios, productos,
inventario y pedidos, con reportes, auditoría y descuentos automáticos.

## Cómo correrlo

Necesitas Java 21, Maven y Docker.

```bash
# 1. Base de datos PostgreSQL
docker compose up -d db

# 2. API en http://localhost:8080
mvn spring-boot:run
```

Para levantar todo en contenedores (base de datos + API):

```bash
docker compose up --build
```

Pruebas y reporte de cobertura (queda en `target/site/jacoco/index.html`):

```bash
mvn verify
```

Las pruebas usan H2 en memoria, así que no necesitan Docker.

### Usuarios de ejemplo

Al arrancar con la base vacía se crean datos de ejemplo:

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@tienda.com` | `Admin123*` |
| Cliente | `cliente@tienda.com` | `Cliente123*` |

También se crean 8 productos con existencias y un rango de descuento que cubre desde hoy
durante 7 días.

### Variables de entorno

| Variable | Por defecto | Para qué |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/tienda` | Conexión a la base |
| `DB_USER` / `DB_PASSWORD` | `tienda` / `tienda` | Credenciales |
| `JWT_SECRET` | una clave de desarrollo | Firma de los tokens. **Cámbiala en producción.** |

## Arquitectura

Las dependencias apuntan siempre hacia adentro. El dominio no conoce a Spring ni a la base de datos.

```
presentation  ->  application  ->  domain  <-  infrastructure
(controladores)   (servicios)      (modelos,    (JPA, JWT, seguridad)
                                    puertos,
                                    reglas)
```

| Paquete | Contenido |
|---|---|
| `domain.model` | Registros (`record`) del negocio: `Product`, `Order`, `User`... |
| `domain.port` | Interfaces que el negocio necesita (`ProductRepository`, `PasswordHasher`...). |
| `domain.service` | `DiscountCalculator`: las reglas de descuento, lógica pura. |
| `application.service` | Casos de uso: `OrderService`, `ProductService`, `AuthService`... |
| `infrastructure.persistence` | Entidades JPA y adaptadores que implementan los puertos. |
| `infrastructure.security` | JWT, filtro de autenticación y reglas de acceso. |
| `presentation` | Controladores REST, DTOs y manejo de errores. |

Esquema de la base: `src/main/resources/db/migration` (Flyway).

## Reglas de negocio

**Descuentos** (los calcula siempre el backend, en `DiscountCalculator`):

| Situación | Descuento |
|---|---|
| Pedido normal dentro del rango de fechas configurado | 10% |
| Pedido aleatorio dentro del rango de fechas | 50% (reemplaza al 10%) |
| Cliente frecuente (3 o más pedidos previos) | 5% adicional |

Los porcentajes se suman: un pedido aleatorio de un cliente frecuente dentro del rango tiene 55%.
Fuera del rango no hay descuento por fechas ni por pedido aleatorio.
El umbral de cliente frecuente se cambia con `store.frequent-customer-min-orders`.

**Inventario:** al crear un pedido se valida que haya existencias y se descuentan. Un producto
nuevo empieza con 0. Los productos inactivos no se pueden pedir.

**Pedido aleatorio:** elige de 1 a 3 productos activos con existencias y de 1 a 3 unidades de cada uno.

**Auditoría:** se registra quién hizo qué sobre usuarios, productos, inventario, pedidos y el
rango de descuento, además de los inicios de sesión.

## Seguridad

Autenticación con JWT (`Authorization: Bearer <token>`, válido 8 horas).

| Ruta | Quién puede |
|---|---|
| `/api/auth/**` | Público |
| `GET /api/products/**` | Cualquier usuario con sesión |
| `/api/orders/**` | Cualquier usuario con sesión (el cliente solo ve sus pedidos) |
| El resto de `/api/**` (incluye modificar productos) | Solo administradores |

Los errores tienen siempre la forma `{ "message": "..." }`.

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | `{email, password}` → `{token, user}` |
| POST | `/api/auth/register` | `{name, email, password}`, crea un cliente |
| GET, POST | `/api/users` | Listar, crear |
| PUT, DELETE | `/api/users/{id}` | Editar, eliminar |
| GET | `/api/products` | Filtros: `name`, `category`, `minPrice`, `maxPrice`, `onlyActive` |
| POST | `/api/products` | Crear |
| PUT, DELETE | `/api/products/{id}` | Editar, eliminar |
| GET | `/api/inventory` | Existencias por producto |
| PUT | `/api/inventory/{productId}` | `{quantity}` |
| GET | `/api/orders` | Listar pedidos |
| POST | `/api/orders` | `{items: [{productId, quantity}]}` |
| POST | `/api/orders/random` | Pedido aleatorio |
| GET | `/api/reports/active-products` | Productos activos |
| GET | `/api/reports/top-selling-products` | Top 5 más vendidos |
| GET | `/api/reports/frequent-customers` | Top 5 clientes frecuentes |
| GET | `/api/audit` | Registro de auditoría |
| GET, PUT | `/api/settings/discount-window` | `{startsAt, endsAt}` |

## Pruebas

86 pruebas con JUnit 5, Mockito y AssertJ:

- **`DiscountCalculatorTest`, `DiscountWindowTest`:** reglas de descuento y rango de fechas.
- **`OrderServiceTest`:** descuentos en un pedido, stock, pedido aleatorio, líneas repetidas, permisos de consulta.
- **`AuthServiceTest`, `UserServiceTest`, `ProductServiceTest`, `InventoryAndSettingsServiceTest`:** casos de uso con repositorios simulados.
- **`JwtServiceTest`:** generar, leer y rechazar tokens (vencido, otra clave, basura).
- **`StoreApiIntegrationTest`:** la API completa con seguridad y base H2, incluido un flujo de pedido de punta a punta.

## CI

`.github/workflows/ci.yml` compila, ejecuta las pruebas, sube el reporte de cobertura y construye la imagen Docker.
