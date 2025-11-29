# File Exchange Service

REST API сервис для безопасного обмена файлами через временные ссылки с использованием S3-совместимого хранилища (MinIO).

## Структура хранения в S3

```
Bucket: file-exchange-service
├── files/user-123/
│   ├── abc-123-456 (metadata: owner=user-123, filename=doc.pdf)
│   └── def-789-012 (metadata: owner=user-123, filename=photo.jpg)
└── files/user-456/
    └── ghi-345-678 (metadata: owner=user-456, filename=report.docx)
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


### S3 организация
- Один универсальный bucket для всех пользователей
- Префиксы `files/{api_key}/` для логического разделения
- Метаданные файлов хранятся в S3 metadata
- UUID для уникальных идентификаторов файлов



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
