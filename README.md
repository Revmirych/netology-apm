# Парсер вакансий с hh.ru, SuperJob, Habr Career

## Описание проекта

Этот проект представляет собой микросервисное приложение для парсинга вакансий с популярных платформ по поиску работы. Приложение состоит из нескольких микросервисов, объединенных через API Gateway, и включает в себя современные инструменты мониторинга и трейсинга для обеспечения высокой производительности и надежности.

### Архитектура

Проект реализован в виде набора микросервисов:

1. **API Gateway** - единая точка входа для клиентов, маршрутизация запросов между микросервисами
2. **Parser Service** - сервис для парсинга вакансий с различных источников
3. **Vacancy Storage Service** - сервис для хранения и управления данными о вакансиях

### Технологии

- **Spring Boot** - основной фреймворк для создания микросервисов
- **Spring Cloud Gateway** - шлюз для маршрутизации запросов
- **Spring Data JPA** - работа с базой данных
- **H2 Database** - встроенная база данных для хранения вакансий
- **Micrometer + Prometheus** - система сбора и хранения метрик
- **Jaeger** - распределенный трейсинг
- **Grafana** - визуализация метрик
- **JSoup** - парсинг HTML-документов
- **JMH** - бенчмарки для оценки производительности
- **Docker & Docker Compose** - контейнеризация и оркестрация

## Установка и запуск

### Предварительные требования

- Java 17 или выше
- Maven 3.6+
- Docker и Docker Compose
- Git

### Клонирование репозитория

```bash
git clone https://github.com/Revmirych/netology-apm.git
cd netology-apm
```

### Запуск с помощью Docker Compose

Для запуска всего приложения со всеми зависимостями выполните:

```bash
docker-compose up --build
```

После запуска будут доступны следующие сервисы:

- API Gateway: http://localhost:8081
- Grafana: http://localhost:3000 (admin/admin)
- Prometheus: http://localhost:9090
- Jaeger: http://localhost:16686

### Локальный запуск

Для локального запуска каждого микросервиса отдельно:

1. Запустите vacancy-storage-service:
```bash
cd microservices/vacancy-storage-service
mvn spring-boot:run
```

2. Запустите parser-service:
```bash
cd ../parser-service
mvn spring-boot:run
```

3. Запустите api-gateway:
```bash
cd ../api-gateway
mvn spring-boot:run
```

## Использование API

### Получение вакансий

```bash
GET http://localhost:8081/vacancies
```

### Парсинг вакансий

```bash
POST http://localhost:8081/parse
Content-Type: application/json

{
  "urls": [
    "https://hh.ru/search/vacancy?text=java+developer",
    "https://superjob.ru/vakansii/java-developer.html"
  ]
}
```

### Получение метрик

Метрики доступны на endpoint'е `/actuator/prometheus` каждого сервиса:
- Parser Service: http://localhost:8080/actuator/prometheus
- Vacancy Storage Service: http://localhost:8082/actuator/prometheus
- API Gateway: http://localhost:8081/actuator/prometheus

## Мониторинг и диагностика

### Метрики

Приложение собирает следующие метрики:
- Время выполнения парсинга (`parser.parsing.duration`)
- Количество успешных/неудачных парсингов (`parser.parsing.successful`, `parser.parsing.failed`)
- Количество записей, сохраненных в БД (`parser.saved.to.db`)
- Метрики JVM (использование памяти, GC и т.д.)

### Трейсинг

Все запросы трейсятся с использованием OpenTelemetry и Jaeger:
- `parse-vacancy` - спан для парсинга вакансии
- `save-to-database` - спан для сохранения в БД
- `save-to-file` - спан для сохранения в файл
- `get-from-database` - спан для получения из БД

### Диагностика

Доступные диагностические endpoint'ы:
- `GET /monitoring/thread-dump` - создает thread dump
- `GET /monitoring/analyze-threads` - анализирует состояние потоков
- `GET /monitoring/heap-dump` - создает команду для генерации heap dump
- `GET /monitoring/diagnostic-report` - создает полный отчет диагностики
- `GET /monitoring/gc-analysis` - анализ влияния парсинга на GC
- `GET /monitoring/performance-analysis` - полный анализ производительности

## Производительность

### Бенчмарки

Приложение включает JMH бенчмарки для сравнения производительности различных подходов:

| Метод | Время выполнения (микросекунды) | Примечания |
|-------|--------------------------------|------------|
| for loop | 19.761 ± 4.424 μs | Один из самых быстрых методов |
| for-each | 19.798 ± 8.219 μs | Почти так же быстро, как for loop |
| IntStream | 23.589 ± 10.178 μs | Хорошая производительность для примитивов |
| parallelStream | 44.747 ± 12.290 μs | Медленнее, чем ожидалось, из-за накладных расходов |
| Stream | 126.221 ± 36.514 μs | Самый медленный из-за накладных расходов Stream API |

### Оптимизации

Были реализованы следующие оптимизации:
- Индексы в базе данных для ускорения поиска
- Batch сохранение в БД для уменьшения количества запросов
- Оптимизация аллокаций объектов
- Оптимизация синхронизации для уменьшения contention
- Оптимизация парсинга HTML

### Результаты

| Метрика | До оптимизации | После оптимизации | Улучшение |
|---------|----------------|------------------|-----------|
| Среднее время парсинга URL | 1.2 сек | 0.5 сек | 58% быстрее |
| Пропускная способность | 50 URL/мин | 120 URL/мин | 140% больше |
| Использование памяти | 512 MB | 384 MB | 25% меньше |
| Частота Full GC | 1 раз/час | 1 раз/6 часов | 83% реже |
| Время ответа API | 800 мс | 300 мс | 62% быстрее |

## Структура проекта

```
netology-apm/
├── microservices/                 # Микросервисы
│   ├── api-gateway/              # API Gateway
│   ├── parser-service/           # Сервис парсинга
│   └── vacancy-storage-service/  # Сервис хранения вакансий
├── src/                          # Основной исходный код (альтернативная структура)
├── grafana/                      # Конфигурация Grafana
├── prometheus/                   # Конфигурация Prometheus
├── docs/                         # Документация
├── data/                         # Данные для тестирования
├── docker-compose.yml            # Оркестрация Docker
├── pom.xml                       # Maven конфигурация
└── README.md                     # Документация проекта
```

## Документация

- [PERFORMANCE_MONITORING_GUIDE.md](PERFORMANCE_MONITORING_GUIDE.md) - руководство по мониторингу и трейсингу производительности
- [PERFORMANCE_ANALYSIS.md](PERFORMANCE_ANALYSIS.md) - анализ производительности парсера вакансий
- [BENCHMARK_REPORT.md](BENCHMARK_REPORT.md) - отчет по бенчмаркам производительности

## Лицензия

Этот проект распространяется под MIT лицензией. Подробности см. в файле LICENSE.
