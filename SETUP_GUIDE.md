# Руководство по настройке инструментов для анализа производительности

## 1. Настройка Micrometer и Prometheus

### Быстрый запуск через Docker Compose (рекомендуется)

Самый простой способ запустить все инструменты мониторинга:

```bash
docker-compose up -d
```

Это запустит Prometheus, Grafana и Jaeger. Подробнее см. раздел в README.md.

### Альтернативный способ: Установка Prometheus вручную

1. Скачайте Prometheus: https://prometheus.io/download/

2. Файл `prometheus.yml` уже создан в корне проекта

3. Запустите Prometheus:
```bash
./prometheus --config.file=prometheus.yml
```

4. Откройте в браузере: http://localhost:9090

### Доступ к метрикам

- Метрики приложения: http://localhost:8081/actuator/metrics (для api-gateway)
- Prometheus endpoint: http://localhost:8081/actuator/prometheus (для api-gateway)
- Health check: http://localhost:8081/actuator/health (для api-gateway)

Для других сервисов (parser-service и vacancy-storage-service) метрики доступны только внутри Docker-сети по порту 8080 каждого контейнера.

### Основные метрики

- `parser_parsing_duration_seconds` - время выполнения парсинга
- `parser_parsing_successful_total` - количество успешных парсингов
- `parser_parsing_failed_total` - количество ошибочных парсингов
- `parser_saved_to_db_total` - количество записей в БД

## 2. Настройка Grafana

### Через Docker Compose (рекомендуется)

Grafana уже настроена в `docker-compose.yml`. После запуска:

1. Откройте: http://localhost:3000
   - Логин: admin
   - Пароль: admin

2. Добавьте источник данных:
   - Type: Prometheus
   - URL: http://prometheus:9090 (изнутри Docker сети) или http://localhost:3000

3. Создайте dashboard с метриками парсинга

### Альтернативный способ: Установка вручную

1. Установите Grafana: https://grafana.com/grafana/download

2. Запустите Grafana:
```bash
grafana-server
```

3. Следуйте шагам выше

## 3. Настройка Java Flight Recorder (JFR)

### Запуск приложения с JFR

```bash
java -XX:+UnlockDiagnosticVMOptions \
     -XX:+DebugNonSafepoints \
     -XX:+FlightRecorder \
     -XX:StartFlightRecording=duration=60s,filename=recording.jfr \
     -jar target/data-parser-1.0.0.jar
```

### Анализ записи

1. Используйте JDK Mission Control (JMC):
   - Скачайте: https://adoptium.net/jmc/
   - Откройте файл `recording.jfr`

2. Или используйте встроенные инструменты:
```bash
jfr print recording.jfr
```

### Настройки JVM для мониторинга GC

```bash
-XX:+PrintGCDetails
-XX:+PrintGCDateStamps
-Xloggc:gc.log
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200
-XX:+HeapDumpOnOutOfMemoryError
-XX:HeapDumpPath=./heap.hprof
```

## 4. Настройка VisualVM

1. VisualVM входит в JDK или скачайте отдельно:
   https://visualvm.github.io/

2. Запустите VisualVM:
```bash
jvisualvm
```

3. Подключитесь к процессу приложения

4. Используйте вкладки:
   - **Sampler** - профилирование CPU и памяти
   - **Monitor** - мониторинг GC, CPU, память
   - **Threads** - анализ потоков
   - **Profiler** - детальное профилирование

### Создание Thread Dump

1. Через VisualVM: Threads -> Thread Dump
2. Через командную строку:
```bash
jstack <pid> > thread_dump.txt
```

### Создание Heap Dump

1. Через VisualVM: Monitor -> Heap Dump
2. Через командную строку:
```bash
jmap -dump:format=b,file=heap.hprof <pid>
```

3. Анализ через VisualVM или Eclipse MAT:
   - Eclipse MAT: https://www.eclipse.org/mat/

## 5. Запуск JMH бенчмарков

### Сборка проекта

```bash
mvn clean package
```

### Запуск бенчмарков

```bash
java -jar target/benchmarks.jar
```

### Запуск конкретного бенчмарка

```bash
java -jar target/benchmarks.jar ParsingBenchmark
```

### Результаты

Бенчмарки сравнят производительность:
- for loop
- for-each loop
- Stream API
- parallelStream
- IntStream

## 6. Настройка OpenTelemetry и Jaeger

### Через Docker Compose (рекомендуется)

Jaeger уже настроен в `docker-compose.yml`. После запуска `docker-compose up -d`:

Откройте в браузере: http://localhost:16686

### Альтернативный способ: Запуск Jaeger вручную

```bash
docker run -d --name jaeger \
  -e COLLECTOR_ZIPKIN_HOST_PORT=:9411 \
  -p 5775:5775/udp \
  -p 6831:6831/udp \
  -p 6832:6832/udp \
  -p 5778:5778 \
  -p 16686:16686 \
  -p 14250:14250 \
  -p 14268:14268 \
  -p 14269:14269 \
  -p 9411:9411 \
  jaegertracing/all-in-one:latest
```

### Просмотр трейсов

Откройте в браузере: http://localhost:16686

### Конфигурация

Настройки в `application.properties`:
```properties
otel.exporter.jaeger.endpoint=http://localhost:14250
```

### Использование

Трейсы создаются автоматически при:
- Парсинге URL
- Сохранении в БД
- Сохранении в файл

## 7. Оптимизации производительности

### Добавленные индексы

Индексы добавлены в `Vacancy` entity:
- `idx_source` - для поиска по источнику
- `idx_city` - для поиска по городу
- `idx_publication_date` - для сортировки по дате
- `idx_created_at` - для сортировки по времени создания

### Batch операции

Используется `saveAll()` для batch сохранения вместо отдельных `save()`.

### Оптимизация синхронизации

- Использование `ReentrantReadWriteLock` вместо `synchronized`
- `ConcurrentLinkedQueue` для потокобезопасных операций

## 8. Мониторинг в реальном времени

### Prometheus запросы

#### Время выполнения парсинга
```promql
rate(parser_parsing_duration_seconds_sum[5m]) / rate(parser_parsing_duration_seconds_count[5m])
```

#### Количество успешных парсингов
```promql
rate(parser_parsing_successful_total[5m])
```

#### Процент ошибок
```promql
rate(parser_parsing_failed_total[5m]) / (rate(parser_parsing_successful_total[5m]) + rate(parser_parsing_failed_total[5m]))
```

## 9. Рекомендуемые настройки JVM для продакшн

```bash
-Xms2g
-Xmx4g
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200
-XX:+HeapDumpOnOutOfMemoryError
-XX:HeapDumpPath=/var/log/heap.hprof
-XX:+PrintGCDetails
-XX:+PrintGCDateStamps
-Xloggc:/var/log/gc.log
-XX:+UseStringDeduplication
-XX:ParallelGCThreads=4
```

## 10. Проверка производительности

### Тестирование нагрузки

Используйте curl или JMeter:

```bash
# Запуск парсинга
curl -X POST http://localhost:8080/api/parse \
  -H "Content-Type: application/json" \
  -d '{"urls": ["http://example.com"]}'

# Получение результатов
curl http://localhost:8080/api/answer?page=0&size=10
```

### Мониторинг во время теста

1. Откройте VisualVM
2. Запустите тесты
3. Наблюдайте за:
   - Использованием CPU
   - Использованием памяти
   - Частотой GC
   - Активными потоками

## 11. Анализ результатов

### Основные метрики для анализа

1. **Время отклика** - должно быть < 500ms
2. **Пропускная способность** - количество запросов/сек
3. **Использование памяти** - не должно превышать 80%
4. **Частота GC** - Full GC должен быть < 1 раза/час
5. **Ошибки** - процент ошибок должен быть < 1%

### Типичные проблемы и решения

1. **Высокое использование памяти**
   - Увеличьте heap size
   - Оптимизируйте аллокации объектов
   - Проверьте на утечки памяти

2. **Медленные запросы**
   - Проверьте индексы БД
   - Оптимизируйте запросы
   - Проверьте сетевую задержку

3. **Частый GC**
   - Увеличьте heap size
   - Оптимизируйте аллокации
   - Используйте G1GC

4. **Высокая нагрузка на CPU**
   - Проверьте узкие места в коде
   - Оптимизируйте алгоритмы
   - Увеличьте количество потоков

