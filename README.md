# Sistema de Reservas de Hoteles - Backend API REST

API REST para la gestión integral de reservas hoteleras, desarrollada bajo una arquitectura de **Monolito Modular en capas**.

## Stack tecnológico

- **Lenguaje:** Java 17
- **Framework:** Spring Boot 4.2.0
- **Gestor de dependencias:** Maven (Maven Wrapper incluido)
- **Base de datos:** PostgreSQL (desarrollo) / H2 en memoria (pruebas)
- **Seguridad:** Spring Security (BCrypt y configuración stateless lista para JWT)
- **Documentación API:** SpringDoc OpenAPI 3 / Swagger UI (`3.2.1`)
- **Utilidades y calidad:** Lombok y JaCoCo (`0.8.12`)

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

El archivo `src/main/resources/application.yaml` ya apunta por defecto a `jdbc:postgresql://localhost:5432/hotel_reservas` usando esas credenciales (y admite sobreescribirlas mediante las variables de entorno `DB_USER` y `DB_PASSWORD`).

## 2. Ejecución del proyecto y Swagger UI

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
3. Verifica la documentación interactiva en:
   - **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
   - **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

## 3. Pruebas y cobertura (H2 + JaCoCo)

Las pruebas automatizadas utilizan el perfil `test` (`src/test/resources/application-test.yaml`) con base de datos **H2 en memoria**, por lo que no requieren conexión activa a PostgreSQL ni modifican datos locales.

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
│   ├── config/          # SecurityConfig, OpenApiConfig
│   ├── exception/       # GlobalExceptionHandler y excepciones de dominio (404, 409, 422)
│   └── response/        # ResponseRest y ErrorRest (contrato JSON estándar)
├── configuracion/       # Usuarios, perfiles, roles, permisos y autenticación JWT
├── clientes/            # Gestión de clientes y huéspedes
├── habitaciones/        # Categorías, habitaciones y reservas
├── facturacion/         # Facturas, detalles y pagos
├── finanzas/            # Caja, movimientos y contabilidad
├── reportes/            # Indicadores y consultas consolidadas
└── ReservasApplication.java
```

Cada módulo de negocio organiza sus clases en los subpaquetes: `controller`, `service`, `repository`, `model` y `dto`.

## 5. Flujo de trabajo en Git

No realizar `push` directo a la rama `main`. Cada integrante debe crear su propia rama desde `main` actualizada antes de implementar un módulo o funcionalidad:

```bash
git checkout main
git pull origin main
git checkout -b feature/nombre-modulo
```

Al finalizar el desarrollo y comprobar que `.\mvnw.cmd clean test` pasa sin errores, sube tu rama y abre un **Pull Request** hacia `main`.