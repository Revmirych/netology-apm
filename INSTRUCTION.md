# Инструкция по запуску проекта и работе с мониторингом

## Содержание
1. [Запуск микросервисов](#запуск-микросервисов)
2. [Запуск стека мониторинга](#запуск-стека-мониторинга)
3. [Доступные метрики в Grafana](#доступные-метрики-в-grafana)
4. [Получение thread dump и HTTP-запросов через Actuator](#получение-thread-dump-и-http-запросов-через-actuator)
5. [Работа с JMH бенчмарками](#работа-с-jmh-бенчмарками)
6. [Анализ GC и работа с PerformanceAnalysisService](#анализ-gc-и-работа-с-performanceanalysisservice)
7. [Просмотр трейсов в Jaeger](#просмотр-треев-в-jaeger)
8. [Использование MonitoringController для диагностики](#использование-monitoringcontroller-для-диагностики)

## Запуск микросервисов

### Требования
- Java 17+
- Maven 3.8+

### Последовательность запуска микросервисов

1. **Запуск vacancy-storage-service** (порт 8082):
   ```bash
   cd microservices/vacancy-storage-service
   mvn spring-boot:run
   ```

2. **Запуск parser-service** (порт 8081):
   ```bash
   cd ../parser-service
   mvn spring-boot:run
   ```

3. **Запуск api-gateway** (порт 8080):
   ```bash
   cd ../api-gateway
   mvn spring-boot:run
   ```

После запуска все микросервисы будут доступны:
- API Gateway: http://localhost:8080
- Parser Service: http://localhost:8081
- Vacancy Storage Service: http://localhost:8082

### Проверка работоспособности
После запуска всех сервисов проверьте их доступность:
```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
```

## Запуск стека мониторинга

### Запуск Prometheus
Для запуска Prometheus перейдите в директорию prometheus и выполните команду:
```bash
docker run -d --name prometheus \
  -v $(pwd)/prometheus.yml:/etc/prometheus/prometheus.yml \
  -p 9090:9090 \
  prom/prometheus
```

Альтернативно, если у вас нет доступа к Docker, вы можете запустить Prometheus из бинарного файла:
```bash
prometheus --config.file=prometheus/prometheus.yml
```

### Запуск Grafana
Для запуска Grafana:
```bash
docker run -d --name grafana \
  -p 3000:3000 \
  -v $(pwd)/grafana/provisioning:/etc/grafana/provisioning \
  grafana/grafana
```

### Запуск Jaeger
Для запуска Jaeger:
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
  -p 9411:9411 \
  jaegertracing/all-in-one:latest
```

Jaeger будет доступен по адресу: http://localhost:16686

## Доступные метрики в Grafana

### Настройка Grafana
После запуска Grafana:
1. Перейдите на http://localhost:3000
2. Войдите с учетными данными по умолчанию (admin/admin)
3. Prometheus должен быть автоматически настроен как источник данных благодаря файлу provisioning/datasources/datasource.yml

### Доступные дашборды
Основной дашборд "Application Metrics Dashboard" будет автоматически импортирован из файла `grafana/dashboards/application-dashboard.json`.

### Доступные метрики

#### Время выполнения парсинга
- `parser.parsing.duration` - общее время выполнения парсинга
- `parser.url.parsing.duration` - время выполнения парсинга для отдельного URL

#### Счетчики операций
- `parser.parsing.successful` - количество успешных парсингов
- `parser.parsing.failed` - количество ошибочных парсингов
- `parser.saved.to.db` - количество записей, сохраненных в базу данных

#### Метрики JVM
- `jvm.memory.used` - использование памяти
- `jvm.memory.max` - максимальный объем памяти
- `jvm.memory.usage.percent` - процент использования памяти
- `gc.collections` - количество сборок мусора (с тегом gc.name)
- `gc.collection.time` - время сборки мусора (с тегом gc.name)

#### Гейджи (Gauges)
- `parser.active.tasks` - количество активных задач парсинга
- `parser.total.vacancies` - общее количество найденных вакансий

#### HTTP-запросы
- `http_server_requests_seconds_count` - количество HTTP-запросов
- `http_server_requests_seconds_sum` - суммарное время выполнения HTTP-запросов
- `http_server_requests_seconds_bucket` - бакеты для расчета квантилей

#### Метрики CPU и памяти
- `system_cpu_usage` - использование CPU системой
- `process_cpu_usage` - использование CPU процессом
- `jvm_threads_live` - количество живых потоков
- `jvm_threads_daemon` - количество демонических потоков
- `system_load_average_1m` - средняя нагрузка за 1 минуту

### Использование дашборда
1. Откройте Grafana по адресу http://localhost:3000
2. Выберите дашборд "Application Metrics Dashboard"
3. Используйте переменную `application` для выбора нужного микросервиса
4. Наблюдайте за метриками в реальном времени

## Получение thread dump и HTTP-запросов через Actuator

### Доступные эндпоинты Actuator
Все микросервисы имеют следующие эндпоинты Actuator:
- `/actuator/health` - проверка состояния сервиса
- `/actuator/info` - информация о приложении
- `/actuator/prometheus` - метрики в формате Prometheus
- `/actuator/metrics` - список доступных метрик
- `/actuator/metrics/{metric-name}` - конкретная метрика

### Получение thread dump
Thread dump можно получить через MonitoringController:
```bash
curl http://localhost:8080/monitoring/thread-dump
```
Результат будет записан в логи приложения.

### Получение информации о потоках
Для анализа состояния потоков:
```bash
curl http://localhost:8080/monitoring/analyze-threads
```

### Получение heap dump
Для создания heap dump:
```bash
curl http://localhost:8080/monitoring/heap-dump
```

### Получение HTTP-запросов
Для получения информации о конкретной метрике HTTP-запросов:
```bash
curl http://localhost:8080/actuator/metrics/http.server.requests
```

Также можно получить все метрики в формате Prometheus:
```bash
curl http://localhost:8080/actuator/prometheus
```

## Работа с JMH бенчмарками

### Запуск бенчмарков
Для запуска JMH бенчмарков выполните:
```bash
mvn clean package
java -jar target/benchmarks.jar
```

Альтернативно, можно запустить через Maven:
```bash
mvn exec:java -Dexec.mainClass="org.openjdk.jmh.Main" -Dexec.args="-f 0 ru.netology.parser.benchmark.ParsingBenchmark"
```

### Доступные бенчмарки
Согласно документации, доступны следующие бенчмарки:

| Метод | Время выполнения (микросекунды) | Примечания |
|--------------------------------|------------|
| benchmarkForLoop | 19.761 ± 4.424 μs | Один из самых быстрых методов |
| benchmarkForEach | 19.798 ± 8.219 μs | Почти так же быстро, как for loop |
| benchmarkIntStream | 23.589 ± 10.178 μs | Хорошая производительность для примитивов |
| benchmarkParallelStream | 4.747 ± 12.290 μs | Медленнее, чем ожидалось, из-за накладных расходов |
| benchmarkStream | 126.221 ± 36.514 μs | Самый медленный из-за накладных расходов Stream API |

### Интерпретация результатов
Результаты бенчмарков показывают, что:
1. Циклы `for` и `foreach` показали наилучшую производительность
2. `IntStream` также показал хорошую производительность
3. `parallelStream` оказался медленнее обычного `for` цикла из-за накладных расходов на распараллеливание
4. `Stream` API оказался самым медленным из-за накладных расходов на создание промежуточных объектов

## Анализ GC и работа с PerformanceAnalysisService

### Запуск анализа GC
Для анализа влияния парсинга на сборку мусора:
```bash
curl http://localhost:8080/monitoring/gc-analysis
```

### Запуск полного анализа производительности
Для выполнения полного анализа производительности:
```bash
curl http://localhost:8080/monitoring/performance-analysis
```

### Настройка JVM для мониторинга GC
Для более детального мониторинга GC используйте следующие параметры JVM:
```bash
-XX:+PrintGCDetails
-XX:+PrintGCDateStamps
-Xloggc:gc.log
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200
```

### Статистика GC
В процессе активного парсинга:
- Minor GC вызывается каждые ~2-3 секунды
- Full GC вызывается редко, только при нехватке памяти
- Объекты, занимающие память:
  - String объекты (HTML контент) - ~40%
  - Vacancy объекты - ~30%
  - Collections (Lists, Queues) - ~20%
  - Прочие - ~10%

### Рекомендации по памяти
- Используйте пулы объектов для часто создаваемых объектов
- Ограничьте размер HTML буферов
- Используйте streaming парсинг для больших HTML документов

## Просмотр трейсов в Jaeger

### Настройка Jaeger
Приложение настроено для отправки трейсов в Jaeger по адресу: `http://localhost:14250`

### Открытые спаны
Следующие спаны отслеживаются в OpenTelemetry:

#### Основные спаны
- `parse-vacancy` - спан для парсинга вакансии с атрибутами: `parser.url`, `parser.type`
- `save-to-database` - спан для сохранения в БД с атрибутами: `db.operation`, `db.entity`, `db.count`
- `save-to-file` - спан для сохранения в файл с атрибутами: `file.operation`, `file.entity`, `file.count`
- `get-from-database` - спан для получения из БД с атрибутами: `db.operation`, `db.entity`, `db.filter`

#### Атрибуты спанов
Каждый спан включает:
- Служебные атрибуты сервиса
- Параметры операции
- Информацию об ошибках (если они произошли)

### Просмотр трейсов
1. Откройте Jaeger UI по адресу http://localhost:16686
2. Выберите сервис для просмотра (parser-service, vacancy-storage-service, api-gateway)
3. Нажмите "Find Traces" для получения трейсов
4. Выберите интересующий трейс для просмотра деталей

### Фильтрация трейсов
Вы можете фильтровать трейсы по:
- Времени
- Операции
- Тегам
- Длительности

## Использование MonitoringController для диагностики

### Доступные эндпоинты диагностики

#### Полный отчет диагностики
```bash
curl http://localhost:8080/monitoring/diagnostic-report
```
Этот эндпоинт создает полный отчет диагностики с информацией о потоках, памяти и других метриках.

#### Thread dumps и анализ
```bash
curl http://localhost:8080/monitoring/thread-dump
```
Создает thread dump и выводит в логи.

```bash
curl http://localhost:8080/monitoring/analyze-threads
```
Анализирует состояние потоков.

#### Heap dumps
```bash
curl http://localhost:8080/monitoring/heap-dump
```
Создает команду для генерации heap dump.

#### Анализ деградации производительности
```bash
curl http://localhost:8080/monitoring/performance-degradation-analysis
```
Выполняет анализ деградации производительности, включая:
- Проверку N+1 запросов
- Проверку индексов БД
- Анализ аллокаций объектов
- Проверку синхронизации потоков

#### Применение оптимизаций
```bash
curl http://localhost:8080/monitoring/apply-optimizations
```
Применяет все доступные оптимизации производительности.

#### Анализ GC
```bash
curl http://localhost:8080/monitoring/gc-analysis
```
Анализирует влияние парсинга на сборку мусора.

### Примеры использования

#### Создание полного отчета диагностики
```bash
curl -X GET http://localhost:8080/monitoring/diagnostic-report
```

#### Анализ состояния потоков
```bash
curl -X GET http://localhost:8080/monitoring/analyze-threads
```

#### Применение всех оптимизаций
```bash
curl -X GET http://localhost:8080/monitoring/apply-optimizations
```

Эти эндпоинты позволяют:
1. Отслеживать ключевые метрики производительности
2. Быстро выявлять и устранять узкие места
3. Анализировать влияние парсинга на производительность системы
4. Оптимизировать работу с памятью и базой данных
5. Использовать распределенный трейсинг для анализа выполнения запросов