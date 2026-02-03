# 🚀 API REST - Sistema de Gestión de Reclamos

Backend API REST desarrollado con **Spring Boot 3.4.5** y **Java 21** para la gestión de reclamos.

## 📋 Características

- ✅ **Autenticación JWT** - Seguridad basada en tokens
- ✅ **API RESTful** - Endpoints bien estructurados
- ✅ **Validación** - Validación de datos de entrada
- ✅ **CORS habilitado** - Permite consumo desde cualquier frontend
- ✅ **Manejo de errores** - Respuestas consistentes
- ✅ **Roles y permisos** - Control de acceso basado en roles (ADMIN/USER)

## 🛠️ Tecnologías

- Java 21
- Spring Boot 3.4.5
- Spring Security + JWT
- Spring Data JPA
- MySQL
- Maven
- Lombok
- MapStruct

## ⚙️ Configuración

### Base de datos

Configura tu base de datos MySQL en `application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/reclamos_bd
spring.datasource.username=root
spring.datasource.password=tu_password
```

### JWT

La configuración del JWT se encuentra en `application.properties`:

```properties
jwt.secret=tu_secret_key_en_base64
jwt.expiration=86400000  # 24 horas en milisegundos
```

## 🚀 Ejecutar el proyecto

```bash
# Clonar el repositorio
git clone https://github.com/tu-usuario/AppReclamos-api.git

# Navegar al directorio
cd AppReclamos-api

# Compilar
./mvnw clean install

# Ejecutar
./mvnw spring-boot:run
```

La API estará disponible en: `http://localhost:8080`

## 📚 Documentación de la API

### Autenticación

#### Login
```http
POST /api/auth/login
Content-Type: application/json

{
    "email": "usuario@email.com",
    "password": "contraseña"
}
```

**Respuesta exitosa:**
```json
{
    "success": true,
    "message": "Login exitoso",
    "data": {
        "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
        "type": "Bearer",
        "id": 1,
        "email": "usuario@email.com",
        "nombre": "Nombre Usuario",
        "rol": "ROLE_ADMIN"
    },
    "timestamp": "2026-02-03T10:30:00"
}
```

#### Validar Token
```http
GET /api/auth/validate
Authorization: Bearer {token}
```

### Usuarios (Solo ADMIN)

#### Listar usuarios
```http
GET /api/admin/usuarios
Authorization: Bearer {token}
```

#### Obtener usuario por ID
```http
GET /api/admin/usuarios/{id}
Authorization: Bearer {token}
```

#### Crear usuario
```http
POST /api/admin/usuarios
Authorization: Bearer {token}
Content-Type: application/json

{
    "nombre": "Nuevo Usuario",
    "email": "nuevo@email.com",
    "password": "contraseña123",
    "rolId": 1
}
```

#### Actualizar usuario
```http
PUT /api/admin/usuarios/{id}
Authorization: Bearer {token}
Content-Type: application/json

{
    "nombre": "Usuario Actualizado",
    "email": "actualizado@email.com",
    "rolId": 2
}
```

#### Desactivar usuario
```http
PATCH /api/admin/usuarios/{id}/desactivar
Authorization: Bearer {token}
```

#### Reactivar usuario
```http
PATCH /api/admin/usuarios/{id}/reactivar
Authorization: Bearer {token}
```

#### Listar roles
```http
GET /api/admin/usuarios/roles
Authorization: Bearer {token}
```

### Reclamos (ADMIN y USER)

#### Listar reclamos
```http
GET /api/admin/reclamos
Authorization: Bearer {token}

# Parámetros opcionales:
# ?estado=PENDIENTE&buscarPor=TODO&query=texto&anio=2026&mes=2
```

#### Obtener reclamo por ID
```http
GET /api/admin/reclamos/{id}
Authorization: Bearer {token}
```

#### Crear reclamo
```http
POST /api/admin/reclamos
Authorization: Bearer {token}
Content-Type: application/json

{
    "presentante": { ... },
    "afectado": { ... },
    "detalles": [ ... ],
    "gestion": { ... }
}
```

#### Actualizar reclamo
```http
PUT /api/admin/reclamos/{id}
Authorization: Bearer {token}
Content-Type: application/json

{ ... datos del reclamo ... }
```

#### Eliminar reclamo
```http
DELETE /api/admin/reclamos/{id}
Authorization: Bearer {token}
```

#### Exportar a Excel
```http
GET /api/admin/reclamos/exportar
Authorization: Bearer {token}
```

#### Importar desde Excel
```http
POST /api/admin/reclamos/importar
Authorization: Bearer {token}
Content-Type: multipart/form-data

archivo: [archivo.xlsx]
```

#### Obtener enums para formularios
```http
GET /api/admin/reclamos/enums
Authorization: Bearer {token}
```

### Medidas Adoptadas (ADMIN y USER)

#### Listar medidas por reclamo
```http
GET /api/admin/medidas/reclamo/{reclamoId}
Authorization: Bearer {token}
```

#### Obtener medida por ID
```http
GET /api/admin/medidas/{id}
Authorization: Bearer {token}
```

#### Crear medida
```http
POST /api/admin/medidas
Authorization: Bearer {token}
Content-Type: application/json

{
    "reclamoId": 1,
    "naturaleza": "CORRECTIVA",
    "proceso": "EN_PROCESO",
    "descripcion": "Descripción de la medida",
    "fechaInicioImplementacion": "2026-02-03",
    "fechaCulminacionPrevista": "2026-03-03"
}
```

#### Actualizar medida
```http
PUT /api/admin/medidas/{id}
Authorization: Bearer {token}
Content-Type: application/json

{ ... datos de la medida ... }
```

#### Eliminar medida
```http
DELETE /api/admin/medidas/{id}
Authorization: Bearer {token}
```

### Perfil de Usuario

#### Obtener perfil
```http
GET /api/user/profile
Authorization: Bearer {token}
```

#### Dashboard del usuario
```http
GET /api/user/dashboard
Authorization: Bearer {token}
```

## 📁 Estructura del Proyecto

```
src/main/java/com/AppReclamos/AppReclamosCms/
├── Controladores/          # REST Controllers
│   ├── AuthController.java
│   ├── AdminUsuarioController.java
│   ├── ReclamosController.java
│   ├── MedidaAdoptadaController.java
│   └── UserController.java
├── Modelos/               # Entidades y DTOs
│   ├── dto/
│   │   ├── ApiResponse.java
│   │   ├── LoginRequest.java
│   │   ├── LoginResponse.java
│   │   └── UsuarioDTO.java
│   └── ...
├── Repositorios/          # Spring Data JPA Repositories
├── Seguridad/            # Configuración de seguridad
│   ├── jwt/
│   │   ├── JwtUtils.java
│   │   ├── JwtAuthenticationFilter.java
│   │   └── JwtAuthEntryPoint.java
│   ├── SecurityConfig.java
│   └── GlobalExceptionHandler.java
├── Servicios/            # Lógica de negocio
└── Utils/               # Utilidades
```

## 🔐 Formato de Respuesta API

Todas las respuestas siguen el formato estándar `ApiResponse`:

```json
{
    "success": true,
    "message": "Mensaje opcional",
    "data": { ... },
    "timestamp": "2026-02-03T10:30:00"
}
```

## 👨‍💻 Autor

Desarrollado como proyecto de backend para demostración de habilidades en Spring Boot.

## 📄 Licencia

MIT License
