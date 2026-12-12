# Galetube

Backend de una plataforma de vídeos al estilo YouTube: usuarios, subida directa al almacenamiento, procesado con FFmpeg, reproducción, likes, comentarios, suscripciones, feed, visitas y búsqueda.

[![CI](https://github.com/EliasLameiro/Galetube/actions/workflows/ci.yml/badge.svg)](https://github.com/EliasLameiro/Galetube/actions/workflows/ci.yml)

## Stack

- **Java 21**, **Spring Boot 4**, Spring Security con **JWT**, Spring Data JPA
- **MySQL 8.4** con migraciones **Flyway**
- **SeaweedFS** como almacenamiento compatible con **S3**
- **RabbitMQ** para encolar el procesado de vídeos
- **FFmpeg** para transcodificar
- **ShedLock** 
- Tests con **JUnit 5**, **Testcontainers** y CI en **GitHub Actions**

## Arquitectura

La aplicación sigue un monolito modular: un único despliegue dividido en módulos con fronteras claras. 
Un módulo **nunca lee las tablas de otro**; se comunica llamando a su servicio público o mediante eventos.

```
backend/src/main/java/io/github/eliaslameiro/galetube/
├── user/          Registro, login, perfil y avatar
├── video/         Vídeos, subida, procesado, barrido de huérfanos y búsqueda
├── interaction/   Likes, comentarios, suscripciones, feed y visitas
└── shared/        Seguridad, almacenamiento S3, mensajería, OpenAPI y errores
```

### Subida y procesado de un vídeo

```
Cliente ──POST /api/videos──────────────▶ API   crea el vídeo y devuelve una URL firmada
Cliente ──PUT <url firmada>─────────────▶ S3    sube el fichero directamente, sin pasar por la API
Cliente ──POST /{id}/upload-complete────▶ API   comprueba el fichero, pasa a PROCESSING y publica un mensaje
                                          RabbitMQ ──▶ Worker   FFmpeg: transcodifica y saca la miniatura
                                                                pasa a READY (o FAILED)
Cliente ──GET /api/videos/{id}──────────▶ API   devuelve playbackUrl y thumbnailUrl firmadas
```

- La API y el worker son **la misma imagen**; el worker arranca sin servidor web y solo consume la cola.
- Un **barrido programado** limpia subidas abandonadas y vídeos atascados en `PROCESSING`.

## Arranque

Requisitos: **Java 21**, **Docker** y, para procesar vídeos fuera de Docker, **FFmpeg** en el `PATH`.

1. Crea el fichero de configuración y rellena los valores marcados:

   ```bash
   cp .env.example .env
   ```

   Para generar los secretos (`JWT_SECRET`, `VIEWS_HASH_SECRET`…):

   ```bash
   openssl rand -base64 32
   ```

2. Elige cómo arrancar:

   **Todo en Docker** (API, worker, MySQL, RabbitMQ y SeaweedFS):

   ```bash
   docker compose up -d --build
   ```

   **Solo la infraestructura en Docker y la app desde el IDE o Maven** (perfil `dev`):

   ```bash
   docker compose up -d mysql rabbitmq seaweedfs
   cd backend
   ./mvnw spring-boot:run
   ```

| Servicio | URL |
|---|---|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Panel de RabbitMQ | http://localhost:15672 |

Todos los puertos se publican solo en `127.0.0.1`.

## Tests

```bash
cd backend
./mvnw verify
```

Necesitan **Docker** arrancado. Testcontainers levanta MySQL, RabbitMQ y SeaweedFS reales. Los de procesado necesitan **FFmpeg**.

## API

Las rutas marcadas como públicas funcionan sin token; el resto necesita la cabecera `Authorization: Bearer <token>`.

### Usuarios

| Método | Ruta | Descripción | Pública |
|---|---|---|---|
| POST | `/api/auth/register` | Registro, devuelve JWT | ✔ |
| POST | `/api/auth/login` | Login, devuelve JWT | ✔ |
| GET | `/api/users/me` | Usuario actual | |
| POST | `/api/users/me/avatar/upload-url` | URL firmada para subir el avatar | |
| PUT | `/api/users/me/avatar` | Confirmar el avatar subido | |
| DELETE | `/api/users/me/avatar` | Quitar el avatar | |
| GET | `/api/users/{id}/avatar` | Redirige a la imagen | ✔ |

### Vídeos

| Método | Ruta | Descripción | Pública |
|---|---|---|---|
| POST | `/api/videos` | Crear un vídeo y obtener la URL de subida | |
| POST | `/api/videos/{id}/upload-url` | Renovar la URL de subida | |
| POST | `/api/videos/{id}/upload-complete` | Confirmar la subida y lanzar el procesado | |
| GET | `/api/videos` | Listado público | ✔ |
| GET | `/api/videos/search?q=` | Búsqueda por título y descripción | ✔ |
| GET | `/api/videos/mine` | Mis vídeos | |
| GET | `/api/videos/{id}` | Detalle, con URL de reproducción | ✔ |
| PATCH | `/api/videos/{id}` | Editar | |
| DELETE | `/api/videos/{id}` | Borrar, también sus ficheros e interacciones | |
| GET | `/api/channels/{channelId}` | Datos públicos de un canal | ✔ |
| GET | `/api/channels/{channelId}/videos` | Vídeos públicos de un canal | ✔ |

### Interacciones

| Método | Ruta | Descripción | Pública |
|---|---|---|---|
| PUT / DELETE | `/api/videos/{videoId}/like` | Dar o quitar like | |
| GET | `/api/videos/{videoId}/likes` | Likes y si le he dado | ✔ |
| POST | `/api/videos/{videoId}/views` | Registrar una visita | ✔ |
| GET | `/api/videos/{videoId}/views` | Número de visitas | ✔ |
| POST | `/api/videos/{videoId}/comments` | Comentar | |
| GET | `/api/videos/{videoId}/comments` | Comentarios del vídeo | ✔ |
| PATCH | `/api/comments/{commentId}` | Editar mi comentario | |
| DELETE | `/api/comments/{commentId}` | Borrar (autor, dueño del vídeo o admin) | |
| PUT / DELETE | `/api/channels/{channelId}/subscription` | Suscribirse o darse de baja | |
| GET | `/api/channels/{channelId}/subscription` | Suscriptores y si estoy suscrito | ✔ |
| GET | `/api/feed` | Vídeos de los canales a los que estoy suscrito | |

### Ejemplo: subir un vídeo

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"ana","email":"ana@example.com","password":"contraseña-segura"}' | jq -r .token)

curl -s -X POST localhost:8080/api/videos \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"Mi vídeo","visibility":"PUBLIC","contentType":"video/mp4","sizeBytes":1048576}'
```

La respuesta trae `video.id` y `upload.url` con las cabeceras (`upload.headers`) que hay que enviar. Después:

```bash
curl -X PUT "<upload.url>" -H 'Content-Type: video/mp4' --data-binary @video.mp4
curl -X POST localhost:8080/api/videos/<id>/upload-complete -H "Authorization: Bearer $TOKEN"
```

Cuando el worker termina, `GET /api/videos/<id>` devuelve `status: READY` y la `playbackUrl`.

## Limitaciones conocidas

- Cada vídeo se genera en una sola calidad, hasta 1080p. El siguiente paso sería HLS con varias calidades.
- Cada intento de transcodificación tiene un límite de 30 minutos.
- El token dura una hora y no se puede revocar ni renovar.
- No hay límite de intentos en el login.

## Licencia

[MIT](LICENSE)
