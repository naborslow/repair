# Приём техники в ремонт

REST API на Java 25 и Spring Boot 4.0.3. Нужны JDK 25 и Maven 3.9.x.
Откройте терминал в папке с pom.xml. Проверьте версию Java командой `mvn -v`.

## Сборка и запуск

```bash
mvn verify
java -jar target/repair-1.0.jar
```

Команда `mvn verify` запускает все тесты и собирает JAR. Для запуска только тестов используйте
`mvn test`. Для запуска из исходников подходит `mvn spring-boot:run`.

При каждом старте создаются мастера Ivan (1) и Anna (2) и три заявки.
Ноутбук (1) ждёт назначения, телефон (2) уже в работе, планшет (3) готов.
Данные хранятся в памяти и сбрасываются после остановки.

## Пример для защиты

Выполните команды в другом терминале Bash. После свежего запуска первая новая
заявка получит номер 4. Если номер другой, возьмите его из заголовка Location.

```bash
base=http://localhost:8080
json='Content-Type: application/json'

# Приём, ответ 201
curl -i -H "$json" -d '{"deviceName":"Телефон","issueDescription":"Нет звука","priority":"URGENT"}' "$base/tickets"
id=4

# Назначение мастера
curl -i -X PATCH -H "$json" -d '{"status":"IN_PROGRESS","technicianId":1}' "$base/tickets/$id/status"

# Попытка выдать до завершения ремонта вернёт 409 INVALID_TRANSITION
curl -i -X PATCH -H "$json" -d '{"status":"ISSUED"}' "$base/tickets/$id/status"

# Завершение, выдача и чтение сохранённой заявки
curl -i -X PATCH -H "$json" -d '{"status":"READY","resolution":"Заменён динамик"}' "$base/tickets/$id/status"
curl -i -X PATCH -H "$json" -d '{"status":"ISSUED"}' "$base/tickets/$id/status"
curl "$base/tickets/$id"

# Очередь и отчёт
curl "$base/tickets"
curl "$base/tickets?priority=URGENT&status=IN_PROGRESS"
curl "$base/reports/workload"
```

## Изменение срока без пересборки

Остановите сервер сочетанием Ctrl+C и запустите тот же файл с параметром.

```bash
java -jar target/repair-1.0.jar --repair.sla.urgent=4h
```

Повторите запрос приёма. Разница между deadline и receivedAt будет 4 часа.
Уберите поле priority из запроса и повторите его для проверки обычного срока в 48 часов.
Запуск с `--repair.sla.urgent=48h` завершится ошибкой, так как срочный срок должен быть меньше обычного.

## Модуль «Файлы»

При работающем сервере выполните из папки запуска приложения

```bash
curl -i -X POST http://localhost:8080/reports/workload/csv
cat reports/workload.csv
```

При успехе сервер вернёт 204. Каталог задаёт repair.report-directory в application.yml.
Файл UTF-8 содержит заголовок и одну строку с количеством заявок по статусам и числом просроченных.
Например, сразу после запуска получится

```csv
RECEIVED,IN_PROGRESS,READY,ISSUED,overdueCount
1,1,1,0,0
```

CsvReport пишет временный файл в тот же каталог и атомарно заменяет отчёт.
Если файловая система не поддерживает операцию, сервер вернёт 500 CSV_EXPORT_FAILED.
Старый файл останется доступным. Этот случай проверяет CsvReportTest.

## Как устроен проект

- RepairController принимает JSON, вызывает RepairService и через TicketMapper возвращает DTO. Errors формирует Problem Details.
- RepairService работает с интерфейсами репозиториев. Реализации MemoryTickets и MemoryTechnicians находятся в storage.
- Ticket проверяет переходы. Метод RepairService.change синхронизирован на единственном экземпляре сервиса. Второй запрос читает уже изменённую заявку и получает 409. Это работает в пределах одного процесса.
- RepairConfig.Sla читает и проверяет длительности из application.yml. RepairConfig передаёт их и Clock сервису. При создании сервис один раз вычисляет deadline. Просрочка начинается строго после deadline и только для открытых заявок.
- spring-boot-starter-webmvc подключает Spring MVC, JSON и встроенный Tomcat. spring-boot-starter-webmvc-test добавляет JUnit Jupiter, MockMvc и средства проверки контекста Spring. Плагин Spring Boot собирает исполняемый JAR.
