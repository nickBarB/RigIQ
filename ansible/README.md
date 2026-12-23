# CI/CD и развёртывание RigIQ

[GitHub Actions](../.github/workflows/ci-cd.yml) проверяет код, собирает образ
и запускает HTTP-тесты. Только push в `main` публикует образ и запускает
[Ansible](deploy.yml) в окружении `production`.

| Событие | Проверки, сборка и E2E | Публикация в GHCR и деплой |
| --- | --- | --- |
| Push в `main` | Да | Да |
| Push в `dev` | Да | Нет |
| Pull request в `main` или `dev` | Да | Нет |
| Ручной запуск `workflow_dispatch` | Да | Нет |

Отдельный push тега и push в рабочую ветку без открытого PR не запускают
конвейер. Для обязательных проверок ветки используйте имена `Test` и `Build image`.

## Настройка перед первым push в main

1. На сервере Linux нужны Python 3, Docker Engine с плагином Compose,
   внешняя Docker-сеть `proxy` и SSH-пользователь с доступом к Docker
   и правом записи в каталог приложения.
2. Уточните выделенное имя проекта. По умолчанию это `rigiq`. Для такого
   имени Ansible создаёт файл `/opt/apps/rigiq/compose.yml`, а обратный
   прокси должен направлять трафик с публичного HTTPS-домена на
   `http://rigiq-app:8080` внутри сети `proxy`. Прокси должен передавать
   исходные хост и протокол в заголовках `X-Forwarded-Host` и `X-Forwarded-Proto`.
   [Шаблон Compose](templates/compose.yml.j2) не открывает порт на хосте.
3. В настройках GitHub Actions репозитория или окружения `production`
   задайте переменные и секреты из таблицы. Разрешите Actions публикацию
   отчётов Code Scanning и доступ к пакету GHCR. Workflow использует
   встроенный `GITHUB_TOKEN` для публикации и скачивания образа.

| Тип | Имя | Значение |
| --- | --- | --- |
| Variable | `APP_DOMAIN` | Обязательное DNS-имя публичного сайта без схемы и пути, например `rigiq.example.org` |
| Variable | `APP_PROJECT_NAME` | Имя проекта, по умолчанию `rigiq`. Определяет каталог `/opt/apps/<имя>` и сервис `<имя>-app` |
| Secret | `SSH_HOST` | IP-адрес или DNS-имя SSH-сервера |
| Secret | `SSH_USER` | Пользователь для деплоя |
| Secret | `SSH_PRIVATE_KEY` | Приватный ключ SSH без парольной фразы, с переводами строк |
| Secret | `SSH_PORT` | Порт SSH, по умолчанию 22 |
| Secret | `SSH_KNOWN_HOSTS` | Рекомендуемая проверенная запись сервера. Если её нет, workflow использует `ssh-keyscan` |

При переходе со старой настройки перенесите значения секретов
`DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_SSH_KEY`, `DEPLOY_PORT` и `DEPLOY_KNOWN_HOSTS`
в соответствующие `SSH_*`. Переменные `DEPLOY_ENABLED`, `APP_PORT` и
`APP_BASE_URL` больше не используются. Если на сервере остался прежний
отдельный контейнер `rigiq`, Compose им не управляет.

## Что проверяет конвейер

1. Параллельно работают CodeQL для Java с запросами `security-extended`,
   Trivy по зависимостям, Gitleaks по всей истории коммитов и
   `./mvnw verify` на Java 25. Найденные секреты и исправимые уязвимости
   зависимостей HIGH и CRITICAL блокируют сборку образа.
2. Buildx собирает [образ](../Dockerfile). После ответа `UP` от
   `/actuator/health` Maven Failsafe запускает [сквозной тест](../src/test/java/io/github/nickbarb/rigiq/e2e/RigIqE2eIT.java).
   Trivy сохраняет отчёт по образу. Находки в образе не блокируют публикацию,
   ошибка выполнения сканера останавливает задание.
3. При push в `main` GitHub Actions отправляет проверенный образ в
   `ghcr.io/nickbarb/rigiq` с тегами `sha-<первые 7 символов SHA>` и `latest`.
   Ansible использует тег коммита. Для входа в GHCR на сервере playbook
   создаёт временный каталог настроек Docker и удаляет его после скачивания.
4. Ansible применяет Compose и проверяет `/actuator/health` внутри контейнера.
   При повторном запуске с теми же параметрами ожидается `changed=0`.
   Через `https://<APP_DOMAIN>` проверяются готовность, сводка семи БУ,
   главная страница, статические файлы, Swagger UI, OpenAPI и переход
   из сводки в карточку БУ-23.

В **Actions → CI/CD** доступны JAR, отчёты Surefire, Failsafe, JaCoCo,
Checkstyle и SARIF, журналы контейнера и Ansible. Для ручной проверки
синтаксиса используйте [пример inventory](inventory.example.ini).

```sh
ansible-playbook -i ansible/inventory.example.ini ansible/deploy.yml --syntax-check
```

[Вернуться к описанию RigIQ](../README.md)
