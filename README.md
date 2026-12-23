# RigIQ

[![CI/CD](https://github.com/nickBarB/RigIQ/actions/workflows/ci-cd.yml/badge.svg?branch=main)](https://github.com/nickBarB/RigIQ/actions/workflows/ci-cd.yml)
[![Java 25](https://img.shields.io/badge/Java-25-1d516b)](pom.xml)
[![MIT](https://img.shields.io/badge/license-MIT-007c74)](LICENSE)

RigIQ — учебная диспетчерская бурового парка. На одной странице можно найти
буровую установку (БУ), увидеть текущий этап работ и состояние, сравнить
проходку за сутки, месяц и с начала года.

**Срез на 30 июня 2026 года** включает 7 БУ эшелонного типа, 7 бригад,
3 месторождения, 10 кустов и 25 скважин. Данные синтетические. Дата отчёта
фиксирована, все запросы доступны без авторизации и только для чтения.

## Быстрый старт

Понадобится **JDK 25**. В корне проекта выполните

```sh
./mvnw spring-boot:run
```

В PowerShell используйте `.\mvnw.cmd spring-boot:run`. При первом запуске
Maven Wrapper скачает Maven и зависимости. База данных и Node.js не требуются.

| Адрес | Что откроется |
| --- | --- |
| [localhost:8080](http://localhost:8080/) | Сводка парка с фильтрами, графиками и таблицей |
| [/docs](http://localhost:8080/docs) | Swagger UI с возможностью выполнить запрос |
| [/v3/api-docs](http://localhost:8080/v3/api-docs) · [YAML](http://localhost:8080/v3/api-docs.yaml) | Спецификация OpenAPI |
| [/actuator/health](http://localhost:8080/actuator/health) | Состояние сервиса. После запуска ожидается `UP` |

В IntelliJ IDEA можно запустить [RigIqApplication](src/main/java/io/github/nickbarb/rigiq/RigIqApplication.java)
с JDK 25. Если Maven ещё не сформировал сведения о сборке, API и Swagger покажут версию `dev`.

## Что посмотреть

Весь парк прошёл **18 140 м за июнь** и **118 240 м с начала года**.
Лидер июня — БУ-42 с результатом 3 480 м.

1. Выберите этап «Бурение». В таблице останутся четыре БУ с проходкой
   12 770 м за июнь. Счётчики «Весь парк» сохраняют исходные значения.
2. Добавьте состояние «Ремонт». Останется БУ-78. Ремонт приостановил работу,
   при этом этап бурения продолжается.
3. Сбросьте фильтры и выберите «Движка». БУ-23 перемещается между скважинами
   301 и 302 одного куста. Для сравнения, БУ-56 переезжает между кустами 3 и 7.

## REST API

Базовый путь — `/api/v1`. Все операции используют `GET`. Главная страница
показывает сводку `fleet`. В Swagger UI доступны все четыре дашборда.

| Путь | Ответ |
| --- | --- |
| [`/info`](http://localhost:8080/api/v1/info) | Версии приложения и Java, режим данных, дата среза и размеры набора |
| [`/dashboards`](http://localhost:8080/api/v1/dashboards) | Каталог дашбордов, пути и доступные фильтры |
| [`/dashboards/fleet`](http://localhost:8080/api/v1/dashboards/fleet) | Сводка по выбранным БУ |
| [`/dashboards/performance`](http://localhost:8080/api/v1/dashboards/performance) | Проходка за 12 месяцев, сравнение БУ, выполнение плана и баланс времени |
| [`/dashboards/rigs/{rigId}`](http://localhost:8080/api/v1/dashboards/rigs/BU-17) | Паспорт БУ, бригада, дислокация и ход бурения. Пример для БУ-17 |
| [`/dashboards/movements`](http://localhost:8080/api/v1/dashboards/movements) | Дислокация БУ и журнал перемещений, монтажа и демонтажа |

Сервер формирует экран за один запрос. В массиве `widgets` каждый виджет
содержит идентификатор, тип, заголовок, положение в сетке (`layout`) и
значения (`data`). Клиент может взять `rigId` из строк виджета `rigs` и
запросить карточку установки.

```sh
curl -fsS 'http://localhost:8080/api/v1/dashboards/fleet?fieldId=north&stage=SKIDDING&state=OPERATING'
curl -fsS http://localhost:8080/api/v1/dashboards/rigs/BU-23
```

Оба ответа показывают для БУ-23 проходку 2 540 м за июнь.
У установки в пути `location` равна `null`, а `movement` содержит обе точки маршрута.

### Фильтры сводки

| Параметр | Значения |
| --- | --- |
| `fieldId` | `north`, `east`, `lake` |
| `stage` | `DRILLING`, `RIG_UP`, `RIG_DOWN`, `SKIDDING`, `RELOCATING` |
| `state` | `OPERATING`, `STANDBY`, `REPAIR`, `MAINTENANCE`, `EMERGENCY`, `CONSERVATION` |

Условия действуют одновременно. До прибытия БУ учитывается по месторождению
отправления. [Монтаж на Северном склоне](http://localhost:8080/api/v1/dashboards/fleet?fieldId=north&stage=RIG_UP)
даёт `200` и пустую таблицу. Ошибочный фильтр, например `stage=REPAIR`,
даёт `400`, неизвестная БУ — `404`. Описание ошибки приходит в формате
`application/problem+json`.

## Сборка и проверка

```sh
./mvnw clean verify && java -jar target/rigiq-1.0.0.jar
```

Команда запускает JAR после успешного прохождения JUnit, MockMvc, Checkstyle,
Spotless и JaCoCo. Минимальное покрытие строк — 50 %. Отчёт находится в
`target/site/jacoco/index.html`. Если порт 8080 занят, добавьте к команде
запуска JAR `--server.port=8090`.

[Сквозной HTTP-тест](src/test/java/io/github/nickbarb/rigiq/e2e/RigIqE2eIT.java)
проверяет готовность сервиса и переходит из сводки по движке в карточку БУ-23.
Запустите его во втором терминале при работающем приложении.
Для этой проверки запустите сервис через `./mvnw spring-boot:run` или из
копии JAR вне `target/`. Во время `verify` Maven пересобирает JAR в `target/`.

```sh
./mvnw -Pe2e verify -De2e.baseUrl=http://localhost:8080
```

### Docker

[Dockerfile](Dockerfile) собирает JAR на JDK 25. В итоговом образе приложение
работает на JRE 25 от непривилегированного пользователя.

```sh
docker build -t rigiq:local .
docker run --rm -p 127.0.0.1:8080:8080 rigiq:local
```

## CI/CD

[GitHub Actions](.github/workflows/ci-cd.yml) выполняет проверки безопасности,
тесты Maven, сборку образа и E2E для push и pull request в `main` и `dev`,
а также при ручном запуске. Только push в `main` публикует проверенный образ
в GHCR и запускает Ansible. Перед первым релизом
[настройте домен, SSH и сеть `proxy`](ansible/README.md).

## Устройство проекта

- [Spring Boot MVC](src/main/java/io/github/nickbarb/rigiq) загружает
  [данные](src/main/resources/mocks) и [шаблоны виджетов](src/main/resources/dashboards)
  из JAR. Проверка связей и расчёт показателей выполняются на сервере.
- [HTML, CSS и JavaScript](src/main/resources/static) поставляются вместе с
  приложением. Для графиков используется локальная копия Apache ECharts 6.0.0.

## Лицензия

Код RigIQ распространяется по [MIT](LICENSE). Для Apache ECharts и компонентов
библиотеки сохранены [лицензия](src/main/resources/static/vendor/echarts/LICENSE),
[NOTICE](src/main/resources/static/vendor/echarts/NOTICE) и
[лицензия D3](src/main/resources/static/vendor/echarts/LICENSE-d3).
