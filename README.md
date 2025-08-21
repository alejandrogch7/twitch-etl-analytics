# Twitch ETL Analytics

Proyecto de ETL (Extract, Transform, Load) que consume la API de Twitch y carga los datos relevantes en una base de datos PostgreSQL. Desarrollado con Spring Boot para alimentar una aplicación que muestra información a usuarios que quieren empezar un canal de Twitch y ser streamers.

## 🚀 Características

- Extracción de datos en tiempo real de la API de Twitch
- Almacenamiento en base de datos PostgreSQL
- Rankings de streamers por seguidores y viewers
- Búsqueda de streamers y juegos
- Interfaz web para visualización de datos

## 🛠️ Tecnologías

- **Spring Boot** (Web, JPA, PostgreSQL)
- **PostgreSQL** - Base de datos
- **Twitch API v5 / Helix**
- **Maven** - Gestión de dependencias
- **Thymeleaf** - Motor de plantillas para la interfaz web

## ⚙️ Configuración

### Variables de Entorno

Crea un archivo `.env` con las siguientes variables:

```env
# Twitch API Credentials
TWITCH_CLIENT_ID=tu_client_id
TWITCH_CLIENT_SECRET=tu_client_secret
TWITCH_REDIRECT_URI=http://localhost/callback

# Database Configuration
DB_URL=jdbc:postgresql://localhost:5432/twitchdb
DB_USERNAME=tu_usuario
DB_PASSWORD=tu_contraseña
```

### Base de Datos

1. Instalar PostgreSQL
2. Crear base de datos: `twitchdb`
3. Crear usuario con permisos

## 🏃‍♂️ Ejecución

```bash
# Compilar el proyecto
./mvnw clean package

# Ejecutar la aplicación
./mvnw spring-boot:run
```

## 🌐 Endpoints Disponibles

### Web Interface
- `/` - Página principal
- `/ranking/followers` - Ranking por seguidores
- `/ranking/viewers` - Ranking por viewers
- `/search` - Búsqueda de streamers
- `/streamer/{id}` - Detalles de un streamer

### API REST

- `GET /api/streamers/search?query={nombre}&limit={n}` - Buscar streamers
- `GET /api/streams/live?limit={n}` - Streams en vivo
- `GET /api/games/search?query={juego}&limit={n}` - Buscar juegos
- `GET /api/streamers/ranking/viewers?limit={n}` - Ranking por viewers
- `GET /api/channels/{broadcaster_id}` - Detalles de canal

## 📊 Funcionalidades

### 🏆 Rankings
- Top streamers por número de seguidores en vivo
- Top streams por número de viewers en vivo

### 🔍 Búsqueda
- Buscar streamers por nombre de usuario
- Buscar juegos/categorías por nombre

### ℹ️ Información Detallada
- Perfil completo de streamers
- Estadísticas en tiempo real
- Información de juegos y categorías

## 📄 Licencia

Este proyecto es totalmente libre de licencias!

## 👥 Autores

- AlexDev - [@alejandrogch7](https://github.com/alejandrogch7)

## 🙏 Agradecimientos

- Twitch por su API
- Spring Boot por el framework
