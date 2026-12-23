# RigIQ

Учебная диспетчерская бурового парка. Сервис отдаёт готовые наборы виджетов,
HTML-пример сводки и Swagger UI. Все данные синтетические, срез зафиксирован
на **30 июня 2026 года**. Авторизация и база данных не нужны.

## Локальный запуск

Понадобится JDK 25. Maven Wrapper при первом запуске скачает Maven и зависимости.
Из корня проекта выполните

```sh
./mvnw verify
java -jar target/rigiq-1.0.0.jar
```

В Windows используйте `mvnw.cmd`. Порт по умолчанию — 8080. Чтобы сменить его,
добавьте к команде запуска JAR параметр `--server.port=8090`.
Остановить приложение можно сочетанием Ctrl+C.

- [Диспетчерская](http://localhost:8080/) — сводка, фильтры, графики и таблица БУ.
- [Swagger UI](http://localhost:8080/docs) — откройте операцию, нажмите **Try it out**, затем **Execute**.
- [OpenAPI JSON](http://localhost:8080/v3/api-docs) и [YAML](http://localhost:8080/v3/api-docs.yaml).
- [Проверка состояния](http://localhost:8080/actuator/health) возвращает `UP`.

## API

Все операции доступны через GET. Базовый путь — `/api/v1`.

| Путь | Что возвращает |
| --- | --- |
| [`/info`](http://localhost:8080/api/v1/info) | Версии сборки и Java, режим данных, дата и размеры набора |
| [`/dashboards`](http://localhost:8080/api/v1/dashboards) | Каталог четырёх дашбордов |
| [`/dashboards/fleet`](http://localhost:8080/api/v1/dashboards/fleet) | Сводка парка. Фильтры `fieldId`, `stage` и `state` действуют совместно |
| [`/dashboards/performance`](http://localhost:8080/api/v1/dashboards/performance) | Сравнение проходки БУ и парка, июньский план, баланс времени |
| [`/dashboards/rigs/BU-23`](http://localhost:8080/api/v1/dashboards/rigs/BU-23) | Карточка БУ по `rigId` из сводки |
| [`/dashboards/movements`](http://localhost:8080/api/v1/dashboards/movements) | Дислокация и журнал перемещений, монтажа и демонтажа |

### Что сверить в браузере

1. На главной странице ожидаются 7 БУ, 18 140 м за июнь и 118 240 м с начала года.
   Лидер июня — БУ-42 с 3 480 м. График начинается в июле 2025 года.
2. Выберите «Бурение». В выборке останутся четыре БУ с проходкой 12 770 м за июнь.
   Диаграмма состояний включает ремонт. Счётчики этапов показывают весь парк.
3. Выберите «Северный склон» и «Монтаж». [Пустая выборка](http://localhost:8080/api/v1/dashboards/fleet?fieldId=north&stage=RIG_UP)
   возвращает 200. Сбросьте фильтры.
4. В Swagger UI выполните `fleet` с `stage=SKIDDING`, затем откройте карточку
   `BU-23`. Ожидается движка на кусте 15 со скважины 301 на 302, 2 540 м за июнь.
   Для БУ-17 проверьте остаток бурения 720 м и готовность 79,4 %.

## Устройство проекта

Java 25, Spring Boot MVC 4.1.2, Actuator и springdoc 3.1.0. Maven запускает
JUnit и MockMvc, Checkstyle, Spotless и JaCoCo с порогом покрытия строк 50 %.
Отчёт покрытия находится в `target/site/jacoco/index.html`.

- [Данные](src/main/resources/mocks) и [компоновка виджетов](src/main/resources/dashboards)
  читаются из JAR при запуске. Показатели считаются для отобранных БУ.
- [Страница](src/main/resources/static) использует обычный JavaScript.
  Apache ECharts 6.0.0 и [лицензия](src/main/resources/static/vendor/echarts/LICENSE)
  поставляются локально. Установка Node.js для сборки не требуется.
- Для проверки на подпути добавьте `--server.servlet.context-path=/rigiq`
  и откройте `http://localhost:8080/rigiq/`. При такой настройке прокси должен
  сохранять префикс и пропускать статику, API, Swagger UI и его редиректы.

Термины описаны в [глоссарии](GLOSSARY.md). Локальные материалы проектирования
хранятся в `docs/HLD.md` и `docs/LLD.md` и исключены из Git.

Docker, CI/CD и Ansible отложены до локальной приёмки. Существующий workflow
пока использует JDK 21 и для сборки RigIQ на Java 25 потребует обновления.
