# 👻 Casas Embrujadas — Backend (API REST)

API REST de la tienda **Casas Embrujadas**, desarrollada con **Spring Boot** para la asignatura **DSY1104 · Desarrollo FullStack II** (Duoc UC), Evaluación Parcial 3.

Frontend (React): https://github.com/Dangelo-Rojas/casas-embrujadas-frontend

## 🛠️ Tecnologías

| Herramienta | Uso |
|---|---|
| Java 21+ / Spring Boot 4 | Framework del backend |
| Spring Web MVC | Controladores REST |
| Spring Data JPA + Hibernate | Entidades y repositorios (ORM) |
| MySQL 8 | Base de datos |
| Spring Security + JJWT | Autenticación con tokens JWT y roles |
| BCrypt | Hash de contraseñas |
| springdoc-openapi (Swagger) | Documentación interactiva de la API |
| Bean Validation | Validación de los datos de entrada |

## 🚀 Cómo ejecutarlo

1. Tener **MySQL** corriendo en `localhost:3306` con usuario `root` sin contraseña (por ejemplo con Laragon).
   La base `casas_embrujadas` se crea sola.
2. Ejecutar:
   ```bash
   ./mvnw spring-boot:run        # Linux / Mac
   mvnw.cmd spring-boot:run      # Windows (o doble clic en correr-backend.bat)
   ```
3. La API queda en **http://localhost:8080** y Swagger en **http://localhost:8080/swagger-ui.html**.

La primera vez se cargan automáticamente las categorías, propiedades, blogs, regiones, comunas y los usuarios de prueba.

### Usuarios de prueba

| Rol | Correo | Contraseña |
|---|---|---|
| ADMIN (acceso total) | `admin@duoc.cl` | `admin123` |
| VENDEDOR (ve productos y órdenes) | `vendedor@duoc.cl` | `vende123` |
| CLIENTE (solo la tienda) | `cliente@gmail.com` | `cliente123` |

### Variables de entorno (opcionales)

| Variable | Para qué |
|---|---|
| `DB_URL` · `DB_USER` · `DB_PASSWORD` | Conexión a otra base de datos (por defecto MySQL local de Laragon) |
| `JWT_SECRET` | Clave (Base64, 256 bits o más) con que se firman los tokens. En producción **siempre** se debe definir; el valor de `application.yml` es solo de desarrollo |

## 🧱 Arquitectura en capas

```
Petición HTTP ─▶ Controller ─▶ Service ─▶ Repository ─▶ MySQL
                 (recibe)      (reglas)    (consultas)
```

```
src/main/java/cl/duoc/casasembrujadas/
├── model/        Entidades JPA (Propiedad, Categoria, Usuario, Pedido, DetallePedido, Blog, MensajeContacto, Region, Comuna)
├── repository/   Interfaces JpaRepository
├── service/      Lógica de negocio
├── controller/   Endpoints REST
├── dto/          Datos de entrada/salida (login, registro, pedido)
├── security/     JWT (JwtService, JwtAuthFilter) y SecurityConfig
├── exception/    Manejo global de errores (@RestControllerAdvice)
└── config/       DataLoader (datos iniciales), MigracionEsquema y OpenApiConfig (Swagger)

src/test/java/...  25 pruebas JUnit 5 + Mockito de la lógica de negocio y del JWT (mvnw test)
```

## 🔐 Seguridad

- **Login** (`POST /api/v1/auth/login`) devuelve un **token de acceso** (30 min) y un **refresh token** (7 días).
- Cada petición protegida envía `Authorization: Bearer <token>`. El filtro `JwtAuthFilter` verifica la **firma** y la **expiración**.
- **Renovación**: `POST /api/v1/auth/refresh` entrega tokens nuevos sin pedir la contraseña.
- **Roles**: `CLIENTE`, `VENDEDOR` y `ADMIN`. Las reglas están en `SecurityConfig` (por URL) y en cada endpoint con `@PreAuthorize` (doble control).
- Respuestas: **401** sin sesión o token inválido/expirado · **403** con sesión pero sin el rol necesario.

## 📚 Endpoints

Todas las rutas están versionadas con `/api/v1`. Detalle completo en Swagger (`/swagger-ui.html`).

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/v1/auth/registro` | Público | Crea una cuenta de cliente y deja la sesión iniciada |
| POST | `/api/v1/auth/login` | Público | Inicia sesión y entrega los tokens JWT |
| POST | `/api/v1/auth/refresh` | Público | Renueva los tokens sin volver a pedir la contraseña |
| GET | `/api/v1/auth/me` | CLIENTE, VENDEDOR, ADMIN | Datos del usuario de la sesión actual |
| GET | `/api/v1/propiedades` | Público | Lista los productos activos del catálogo |
| GET | `/api/v1/propiedades/destacadas` | Público | Lista los productos destacados del Home |
| GET | `/api/v1/propiedades/slug/{slug}` | Público | Detalle público de un producto |
| GET | `/api/v1/propiedades/todas` | ADMIN, VENDEDOR | Lista todos los productos, incluso los desactivados |
| GET | `/api/v1/propiedades/{id}` | ADMIN, VENDEDOR | Detalle de un producto por id |
| POST | `/api/v1/propiedades` | ADMIN | Crea un producto |
| PUT | `/api/v1/propiedades/{id}` | ADMIN | Actualiza todos los datos de un producto |
| DELETE | `/api/v1/propiedades/{id}` | ADMIN | Elimina un producto |
| GET | `/api/v1/categorias` | Público | Lista las categorías de productos |
| GET | `/api/v1/categorias/{id}` | Público | Detalle de una categoría |
| POST | `/api/v1/categorias` | ADMIN | Crea una categoría |
| PUT | `/api/v1/categorias/{id}` | ADMIN | Actualiza una categoría |
| DELETE | `/api/v1/categorias/{id}` | ADMIN | Elimina una categoría |
| POST | `/api/v1/pedidos` | CLIENTE (cualquier sesión) | Finaliza la compra (crea la boleta con su detalle) |
| GET | `/api/v1/pedidos/mis-pedidos` | CLIENTE (cualquier sesión) | Pedidos del usuario de la sesión |
| GET | `/api/v1/pedidos` | ADMIN, VENDEDOR | Lista todas las órdenes |
| GET | `/api/v1/pedidos/{id}` | ADMIN, VENDEDOR | Detalle de una orden |
| PATCH | `/api/v1/pedidos/{id}/estado?valor=PAGADO` | ADMIN | Cambia el estado de una orden |
| GET | `/api/v1/usuarios` | ADMIN | Lista los usuarios |
| GET | `/api/v1/usuarios/{id}` | ADMIN | Detalle de un usuario |
| PATCH | `/api/v1/usuarios/{id}/rol?valor=VENDEDOR` | ADMIN | Cambia el rol de un usuario |
| DELETE | `/api/v1/usuarios/{id}` | ADMIN | Elimina un usuario |
| GET | `/api/v1/blogs` | Público | Lista los casos del blog |
| GET | `/api/v1/blogs/{slug}` | Público | Detalle de un caso del blog |
| POST | `/api/v1/blogs` | ADMIN | Crea un caso del blog |
| PUT | `/api/v1/blogs/{id}` | ADMIN | Actualiza un caso del blog |
| DELETE | `/api/v1/blogs/{id}` | ADMIN | Elimina un caso del blog |
| POST | `/api/v1/contacto` | Público | Envía un mensaje de contacto |
| GET | `/api/v1/contacto` | ADMIN | Lista los mensajes de contacto |
| PATCH | `/api/v1/contacto/{id}/leido?valor=true` | ADMIN | Marca un mensaje como leído o no leído |
| DELETE | `/api/v1/contacto/{id}` | ADMIN | Elimina un mensaje |
| GET | `/api/v1/regiones` | Público | Lista las regiones |
| GET | `/api/v1/regiones/{codigo}/comunas` | Público | Comunas de una región |

## 👤 Autor

**Dangelo Rojas** — Duoc UC

## Despliegue en Render + Neon

- **Base de datos:** PostgreSQL en [Neon](https://neon.tech).
- **API:** [Render](https://render.com), Web Service con runtime **Docker** (usa el `Dockerfile` del repo).

Variables de entorno en Render:

| Variable | Valor |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://<host-de-neon>/<base>?sslmode=require` |
| `DB_USER` | usuario de Neon |
| `DB_PASSWORD` | contraseña de Neon |
| `DB_URL` · `DB_USER` · `DB_PASSWORD` | Conexión a otra base de datos (por defecto MySQL local de Laragon) |
| `JWT_SECRET` | clave larga y aleatoria (mínimo 32 caracteres) |

Sin esas variables el backend sigue usando MySQL local (Laragon).
