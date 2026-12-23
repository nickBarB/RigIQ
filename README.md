# RigIQ

[![CI/CD](https://github.com/nickBarB/RigIQ/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/nickBarB/RigIQ/actions/workflows/ci-cd.yml)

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

## CI/CD

[GitHub Actions](.github/workflows/ci-cd.yml) использует JDK 25 и Maven Wrapper.
Публикуемый образ — `ghcr.io/nickbarb/rigiq`. Все действия с сервером выполняет
только задание `deploy`.

| Событие | Результат |
| --- | --- |
| Pull request в `main` | Проверки, сборка Docker и HTTP E2E без публикации и доступа к серверу |
| Push в `main` | Проверки, публикация тегов `main`, `latest`, `sha-<короткий SHA>` и опциональный деплой |
| Тег `v1.2.3` | Проверки, публикация `1.2.3`, `1.2` и `sha-<короткий SHA>`, опциональный деплой |
| Ручной запуск | Проверки и публикация. Деплой разрешён для `main` и тегов с префиксом `v` |

1. Параллельно работают Gitleaks по истории Git, CodeQL с `security-extended`,
   Trivy по зависимостям и `./mvnw verify`. Находки Gitleaks блокируют сборку
   образа. Trivy для зависимостей и образа сохраняет отчёт об исправимых
   HIGH и CRITICAL. Сами находки Trivy не останавливают публикацию.
2. [Dockerfile](Dockerfile) собирает приложение на JDK 25 и переносит JAR
   в образ с JRE 25. Процесс работает от UID 10001. GitHub Actions проверяет
   образ Trivy и запускает его на порту 8080 внутри runner.
3. После `UP` на `/actuator/health` профиль Maven `e2e` запускает
   [сквозной тест](src/test/java/io/github/nickbarb/rigiq/e2e/RigIqE2eIT.java).
   Он читает сводку по движке и открывает карточку БУ-23 по ID из ответа.
   Проверяет маршрут 301 → 302 и 2 540 м за июнь. Все запросы используют GET.
   Для отдельной проверки работающего сервиса предусмотрена команда
   `./mvnw -Pe2e verify -De2e.baseUrl=http://localhost:8080`.
4. В GHCR отправляется образ, который прошёл E2E. Повторной сборки перед
   публикацией нет. Для публикации используется встроенный `GITHUB_TOKEN`.
5. [Ansible](ansible/deploy.yml) запускает контейнер `rigiq` по тегу
   `sha-<короткий SHA>` и проверяет его состояние. Второй прогон с теми же
   параметрами должен дать `changed=0`. Затем runner проверяет доступность
   health, сводки, HTML, JS, CSS, Swagger UI и OpenAPI снаружи.

В артефактах запуска доступны JAR, отчёты Surefire, Failsafe, JaCoCo,
Checkstyle, SARIF и журналы контейнера и Ansible. Срок хранения — 14 дней.
После push в `main` отдельное задание обновляет `coverage.json` в ветке `badges`.

### Подключение сервера

Серверу нужны Docker Engine, Python 3 и SSH-пользователь с доступом к Docker.
Порт приложения должен быть свободен. Если Task Tracker занимает 8080,
для RigIQ укажите другой `APP_PORT`. Внутри контейнера всегда используется 8080.

Для RigIQ откройте **Settings → Secrets and variables → Actions**.
Проверьте доступность секретов в этом репозитории или в окружении `production`.
Имена совпадают с настройками Task Tracker.

| Secret | Содержимое |
| --- | --- |
| `DEPLOY_HOST` | IP или DNS-имя сервера без схемы и порта |
| `DEPLOY_USER` | Пользователь SSH |
| `DEPLOY_PORT` | Порт SSH, по умолчанию 22 |
| `DEPLOY_SSH_KEY` | Приватный ключ SSH с переводами строк |
| `DEPLOY_KNOWN_HOSTS` | Рекомендуемая проверенная запись known_hosts для этого сервера. Без неё используется ssh-keyscan при подключении |

| Переменная репозитория | Назначение |
| --- | --- |
| `DEPLOY_ENABLED` | Только значение `true` включает деплой |
| `APP_PORT` | Порт RigIQ на сервере, по умолчанию 8080 |
| `APP_BASE_URL` | Необязательный внешний адрес проверки через существующий прокси. По умолчанию `http://<DEPLOY_HOST>:<APP_PORT>` |

Для первого запуска оставьте `DEPLOY_ENABLED` выключенным. После публикации
проверьте, что пользователь деплоя может скачать образ. Для закрытого
пакета заранее выполните `docker login ghcr.io` на сервере от этого
пользователя с правом чтения пакета. Затем включите `DEPLOY_ENABLED`
и запустите **Actions → CI/CD → Run workflow** для `main`.

При использовании Traefik направьте существующий маршрут на порт RigIQ
и укажите публичный адрес в `APP_BASE_URL`. Эта переменная меняет адрес
внешней проверки. Сам Traefik и правила маршрутизации playbook не настраивает.

Для ручного запуска скопируйте [пример inventory](ansible/inventory.example.ini)
в `ansible/inventory.ini`, замените заглушки и выберите существующий тег образа.

```sh
ansible-playbook -i ansible/inventory.ini ansible/deploy.yml \
  -e 'image=ghcr.io/nickbarb/rigiq:sha-<короткий-SHA>' -e app_port=8080
```

Файл `ansible/inventory.ini` исключён из Git. Смена образа или порта
пересоздаёт контейнер `rigiq` с кратким перерывом в работе.
