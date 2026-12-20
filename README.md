# Sistema de Reservas de Hoteles - Backend API REST

API REST para la gestión integral de reservas hoteleras, facturación, contabilidad por partida doble y reportes administrativos, desarrollada bajo una arquitectura de **Monolito Modular en capas** (`controller` → `service` → `repository` → `model` / `dto`).

## Stack tecnológico

- **Lenguaje:** Java 17
- **Framework:** Spring Boot 4.2.0
- **Gestor de dependencias:** Maven (Maven Wrapper incluido)
- **Base de datos:** PostgreSQL (desarrollo) / H2 en memoria (pruebas)
- **Seguridad:** Spring Security (stateless), BCrypt, **JJWT 0.12.6** (JWT Bearer) y control de acceso **RBAC** basado en 17 permisos
- **Documentación API:** SpringDoc OpenAPI 3 / Swagger UI (`3.2.1`)
- **Utilidades y calidad:** Lombok, JUnit 5, Mockito, AssertJ y JaCoCo (`0.8.12`)

## Requisitos previos

- **JDK 17** instalado y configurado en el proyecto.
- **PostgreSQL** con **pgAdmin 4**.
- **IntelliJ IDEA** (o VS Code con extensiones de Java y Lombok).
  - *Importante en IntelliJ IDEA:* activar **Enable annotation processing** en `File → Settings → Build, Execution, Deployment → Compiler → Annotation Processors` para el soporte de Lombok.

## 1. Configuración de la base de datos (solo una vez)

Abre **pgAdmin 4**, abre el **Query Tool** sobre tu servidor PostgreSQL y ejecuta estas dos sentencias para crear el usuario de desarrollo y la base de datos del proyecto:

```sql
CREATE USER hotel_user WITH PASSWORD 'hotel_password';
CREATE DATABASE hotel_reservas OWNER hotel_user;
```

El archivo `src/main/resources/application.yaml` apunta por defecto a `jdbc:postgresql://localhost:5432/hotel_reservas` y admite sobreescribir la configuración mediante variables de entorno:

| Variable de entorno | Valor por defecto | Descripción |
| :--- | :--- | :--- |
| `DB_USER` | `hotel_user` | Usuario de PostgreSQL |
| `DB_PASSWORD` | `hotel_password` | Contraseña de PostgreSQL |
| `JWT_SECRET` | *(clave de desarrollo ≥ 32 bytes)* | Clave secreta HMAC-SHA para firmar tokens JWT |
| `JWT_EXPIRATION_SECONDS` | `3600` | Tiempo de expiración del token JWT en segundos |

Al arrancar la aplicación por primera vez, Hibernate genera automáticamente las 19 tablas del modelo y `ConfiguracionDataInitializer` carga de forma idempotente la semilla inicial:
- **Perfiles y permisos:** `ADMIN` (17 permisos), `RECEPCION` (6 permisos) y `CONTABILIDAD` (7 permisos).
- **Usuario administrador inicial:** `admin` / `Admin123*`.
- **Parámetros del sistema:** `IVA_PORCENTAJE = 15`, `MONEDA = USD`, `NOMBRE_HOTEL`, `HORA_CHECKIN = 15:00`, `HORA_CHECKOUT = 12:00`.
- **Plan de cuentas inicial:** `1` Activo (`1.1` Activo Corriente, `1.1.01` Caja, `1.1.02` Bancos), `4` Ingresos (`4.1.01` Ingresos por Hospedaje) y `5` Gastos (`5.1.01` Gastos Operativos y Mantenimiento).

## 2. Ejecución del proyecto y autenticación en Swagger UI

1. Clona el repositorio y abre la carpeta raíz en tu IDE.
2. Inicia la aplicación ejecutando `ReservasApplication.java` o desde la terminal:
   - **Windows (PowerShell):**
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```
   - **Linux / macOS:**
     ```bash
     ./mvnw spring-boot:run
     ```
3. Accede a la documentación interactiva:
   - **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
   - **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
4. **Autenticación con JWT en Swagger UI:**
   - Todos los endpoints bajo `/api/v1/**` están protegidos con JWT y permisos RBAC, excepto `POST /api/v1/auth/login`.
   - Ejecuta `POST /api/v1/auth/login` con el cuerpo:
     ```json
     {
       "nombreUsuario": "admin",
       "password": "Admin123*"
     }
     ```
   - Copia el valor del campo `token` de la respuesta, haz clic en el botón **Authorize** en la parte superior derecha de Swagger UI, pega el token (sin el prefijo `Bearer`) y confirma con **Authorize**.

## 3. Pruebas y cobertura (H2 + JaCoCo)

La suite incluye **110 pruebas automatizadas** (pruebas unitarias de dominio, servicios y controladores con Mockito, más pruebas de integración sobre **H2 en memoria** con el perfil `test` definido en `src/test/resources/application-test.yaml`), por lo que no requieren conexión activa a PostgreSQL ni alteran datos locales.

Ejecuta las pruebas y genera el reporte de cobertura con:

- **Windows (PowerShell):**
  ```powershell
  .\mvnw.cmd clean test
  ```
- **Linux / macOS:**
  ```bash
  ./mvnw clean test
  ```

El reporte HTML de cobertura de **JaCoCo** se genera en `target/site/jacoco/index.html`.

## 4. Estructura del proyecto (`ec.hotel.reservas`)

```text
src/main/java/ec/hotel/reservas/
├── compartido/
│   ├── config/          # SecurityConfig (JWT + RBAC), OpenApiConfig, ClockConfig
│   ├── exception/       # GlobalExceptionHandler y excepciones de dominio (401, 403, 404, 409, 422)
│   ├── response/        # ResponseRest y ErrorRest (contrato JSON estándar)
│   └── security/        # AuthController, AuthService, JwtService, CustomUserDetailsService, FiltroJwt
├── configuracion/       # Usuarios, perfiles, permisos, parámetros del sistema y plan de cuentas contables
├── clientes/            # Registro, consulta, actualización e historial de reservas por cliente
├── habitaciones/        # Catálogo de habitaciones, disponibilidad, huéspedes, reservas, estadías e historial
├── facturacion/         # Emisión de facturas, detalles y registro transaccional de pagos
├── finanzas/            # Consulta de ingresos, registro de egresos y asientos contables de partida doble
├── reportes/            # Reportes de solo lectura: libro diario, registro de huéspedes y ocupación
└── ReservasApplication.java
```

Cada módulo organiza sus clases en los subpaquetes `controller`, `service`, `repository`, `model` y `dto` (con `reportes` operando únicamente en modo lectura sin entidades propias).

## 5. Resumen de módulos y endpoints (`/api/v1`)

| Módulo | Rutas principales | Permisos RBAC |
| :--- | :--- | :--- |
| **Autenticación** | `POST /auth/login` | Público |
| **Configuración** | `/usuarios/**`, `/perfiles/**`, `/parametros/**`, `/cuentas/**` | `USUARIO_GESTIONAR`, `PERFIL_GESTIONAR`, `PARAMETRO_GESTIONAR`, `CUENTA_CONTABLE_GESTIONAR` |
| **Clientes** | `/clientes`, `/clientes/{id}`, `/clientes/{id}/reservas` | `CLIENTE_CONSULTAR`, `CLIENTE_GESTIONAR` (`RESERVA_CONSULTAR` en reservas) |
| **Habitaciones** | `/habitaciones`, `/habitaciones/{id}`, `/habitaciones/disponibilidad` | `HABITACION_CONSULTAR`, `HABITACION_GESTIONAR` |
| **Reservas** | `/reservas`, `/reservas/pendientes`, `/{id}/confirmacion`, `/{id}/cancelacion`, `/{id}/huespedes`, `/{id}/entrada`, `/{id}/salida`, `/{id}/historial` | `RESERVA_CONSULTAR`, `RESERVA_REGISTRAR`, `RESERVA_GESTIONAR` |
| **Facturación** | `/facturas`, `/facturas/{id}`, `/facturas/{id}/pagos` | `FACTURA_CONSULTAR`, `FACTURA_EMITIR`, `PAGO_REGISTRAR` |
| **Finanzas** | `GET /ingresos`, `GET /egresos`, `POST /egresos` | `FINANZA_CONSULTAR`, `EGRESO_REGISTRAR` |
| **Reportes** | `/reportes/libro-diario`, `/reportes/huespedes`, `/reportes/ocupacion` | `REPORTE_CONSULTAR` |

## 6. Documentación técnica

La carpeta `docs/` almacena los artefactos de análisis y diseño del proyecto (especificación de requisitos SRS y documento de diseño de software SDD).

## 7. Flujo de trabajo en Git (GitFlow)

No realizar `push` directo a `main` ni a `develop`. Todo cambio se desarrolla en una rama `feature/*` creada desde `develop` actualizada:

```bash
git checkout develop
git pull origin develop
git checkout -b feature/nombre-modulo
```

Al finalizar y verificar que `.\mvnw.cmd clean test` termina en `BUILD SUCCESS`, sube la rama y abre un **Pull Request hacia `develop`** referenciando el issue correspondiente (`Closes #<numero>`). La integración a `main` se realiza únicamente mediante una rama de liberación (`release/x.y.z`) y etiqueta de versión (`v1.0.0`).
````[cite: 13]

Si vas a incluir este `README.md` junto con la limpieza de `GlobalExceptionHandler.java` en tu rama `release/1.0.0`, te puedo pasar los comandos exactos para crear `release/1.0.0`, fusionarla a `main` y `develop`, y publicar el tag `v1.0.0`.