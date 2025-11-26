# File Exchange Service

REST API сервис для безопасного обмена файлами через временные ссылки с использованием S3-совместимого хранилища (MinIO).

## Технологии

- **Backend**: Spring Boot 3.2.0, Java 17
- **Build Tool**: Gradle 8.5
- **S3 Storage**: MinIO (AWS SDK for Java 2.x)
- **Containerization**: Docker & Docker Compose

## Архитектура проекта

```
src/main/java/ru/pyatkin/
├── FileExchangeApplication.java    # Главный класс приложения
├── config/
│   ├── S3Config.java               # Конфигурация S3 клиента
│   └── SecurityConfig.java         # Конфигурация безопасности
├── controller/
│   ├── FileController.java         # REST контроллер для файлов
│   └── StatsController.java        # REST контроллер для статистики
├── dto/                            # Data Transfer Objects
├── exception/                      # Обработка исключений
├── filter/
│   └── ApiKeyAuthenticationFilter.java  # Фильтр аутентификации
├── model/
│   └── FileMetadata.java           # Модель метаданных файла
└── service/
    ├── FileService.java            # Бизнес-логика
    └── S3Service.java              # Работа с S3
```

## Структура хранения в S3

```
Bucket: file-exchange-service
├── files/user-123/
│   ├── abc-123-456 (metadata: owner=user-123, filename=doc.pdf)
│   └── def-789-012 (metadata: owner=user-123, filename=photo.jpg)
└── files/user-456/
    └── ghi-345-678 (metadata: owner=user-456, filename=report.docx)
```

## API Endpoints

Все запросы требуют заголовок `X-API-Key` с идентификатором пользователя.

### 1. Загрузка файла
```bash
POST /api/v1/files/upload
Headers: X-API-Key: user-123
Body: multipart/form-data с файлом
```

### 2. Список файлов пользователя
```bash
GET /api/v1/files
Headers: X-API-Key: user-123
```

### 3. Информация о файле
```bash
GET /api/v1/files/{file_id}
Headers: X-API-Key: user-123
```

### 4. Создание временной ссылки
```bash
POST /api/v1/files/{file_id}/share
Headers:
  X-API-Key: user-123
  Content-Type: application/json
Body: {"expiresIn": 3600}
```

### 5. Удаление файла
```bash
DELETE /api/v1/files/{file_id}
Headers: X-API-Key: user-123
```

### 6. Статистика пользователя
```bash
GET /api/v1/stats
Headers: X-API-Key: user-123
```

## Быстрый старт

### Подготовка

Для корректной работы pre-signed URLs с виртуальным хостингом MinIO добавьте в hosts файл:

**Windows** (`C:\Windows\System32\drivers\etc\hosts`):
```
127.0.0.1 file-exchange-service.localhost
```

**Linux/Mac** (`/etc/hosts`):
```
127.0.0.1 file-exchange-service.localhost
```

### Запуск с Docker Compose

1. Запустите сервисы:
```bash
docker-compose up --build
```

2. Сервис будет доступен на:
   - API: http://localhost:8082
   - MinIO Console: http://localhost:9004 (login: minioadmin / minioadmin)
   - MinIO API: http://localhost:9003

### Локальная разработка

1. Запустите MinIO:
```bash
docker run -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin \
  -e MINIO_ROOT_PASSWORD=minioadmin \
  minio/minio server /data --console-address ":9001"
```

2. Запустите приложение:
```bash
./gradlew bootRun
```

## Тестирование

Запустите автоматический тест:

```bash
chmod +x test.sh
./test.sh
```

Тест проверяет:
- ✓ Аутентификацию (401 без API ключа)
- ✓ Загрузку файла
- ✓ Получение списка файлов
- ✓ Получение информации о файле
- ✓ Создание временной ссылки
- ✓ Доступ по временной ссылке
- ✓ Получение статистики
- ✓ Контроль доступа (403 для чужих файлов)
- ✓ Удаление файла
- ✓ Проверку удаления (404)

## Ручное тестирование

### Загрузка файла
```bash
curl -X POST http://localhost:8080/api/v1/files/upload \
  -H "X-API-Key: user-123" \
  -F "file=@example.pdf"
```

### Список файлов
```bash
curl -X GET http://localhost:8080/api/v1/files \
  -H "X-API-Key: user-123"
```

### Создание ссылки
```bash
curl -X POST http://localhost:8080/api/v1/files/{file_id}/share \
  -H "X-API-Key: user-123" \
  -H "Content-Type: application/json" \
  -d '{"expiresIn": 3600}'
```

### Статистика
```bash
curl -X GET http://localhost:8080/api/v1/stats \
  -H "X-API-Key: user-123"
```

## Особенности реализации

### Безопасность
- Аутентификация через X-API-Key header
- Проверка владельца при каждой операции с файлом
- Временные pre-signed URL с настраиваемым временем жизни
- Изоляция файлов по пользователям через префиксы

### Архитектурные решения
- Чистая архитектура с разделением на слои (Controller → Service → Repository)
- Использование DTO для API контрактов
- Централизованная обработка исключений
- Builder pattern для создания объектов
- Lombok для уменьшения boilerplate кода

### S3 организация
- Один универсальный bucket для всех пользователей
- Префиксы `files/{api_key}/` для логического разделения
- Метаданные файлов хранятся в S3 metadata
- UUID для уникальных идентификаторов файлов

## Конфигурация

Настройки в `application.properties`:

```properties
s3.endpoint=http://localhost:9000
s3.access-key=minioadmin
s3.secret-key=minioadmin
s3.region=us-east-1
s3.bucket-name=file-exchange-service
```

Можно переопределить через переменные окружения:
- `S3_ENDPOINT`
- `S3_ACCESS_KEY`
- `S3_SECRET_KEY`
- `S3_REGION`
- `S3_BUCKET_NAME`

## Требования

- Java 17+
- Docker & Docker Compose
- Gradle 8.5+ (опционально, есть wrapper)

## Сборка

```bash
./gradlew build
```

## Остановка сервисов

```bash
docker-compose down
```

Для удаления данных:
```bash
docker-compose down -v
```

## Результаты тестирования

Все тесты успешно проходят:
- ✅ Аутентификация по X-API-Key
- ✅ Загрузка файлов
- ✅ Получение списка файлов пользователя
- ✅ Получение информации о конкретном файле
- ✅ Создание временных ссылок (pre-signed URLs)
- ✅ Доступ по временным ссылкам
- ✅ Получение статистики
- ✅ Контроль доступа (403 для чужих файлов)
- ✅ Удаление файлов
- ✅ Проверка удаления

## Соответствие требованиям

| Требование | Статус | Описание |
|-----------|--------|----------|
| Работа с S3 и метаданными | ✅ | Один бакет, префиксы по пользователям, метаданные owner и filename |
| API функциональность | ✅ | Все 6 эндпоинтов работают, включая валидацию |
| Аутентификация и авторизация | ✅ | X-API-Key проверка, разграничение доступа, корректные 401/403 |
| Pre-signed URLs | ✅ | Временные ссылки с настраиваемым временем жизни |
| Docker Compose | ✅ | Полная автоматизация запуска с MinIO |
| Тестовый скрипт | ✅ | Автоматическая проверка всех функций |

## Техническая реализация

- **Чистая архитектура**: Разделение на слои (Controller → Service → Repository)
- **Безопасность**: Фильтр аутентификации, проверка владельца файлов
- **S3 организация**: Префиксы для изоляции, метаданные в S3
- **Pre-signed URLs**: Виртуальный хостинг MinIO с MINIO_DOMAIN
- **Обработка ошибок**: Централизованный GlobalExceptionHandler
- **Валидация**: Bean Validation для запросов
- **Docker**: Полная контейнеризация с health checks
