# Лабораторная работа 2 · Spring Boot в Docker

Минимальный HTTP-сервис на Spring Boot 4.2.0 и Java 21. Запрос `GET /health` проверяет, что приложение принимает запросы. Внешних зависимостей вроде базы данных у сервиса нет.

## Сборка и запуск через Compose

Нужны Git, Docker с BuildKit и Compose v2 с поддержкой `--wait`, а также curl. Для первой сборки нужен доступ к Docker Hub и Maven Central. Java и Maven на хосте устанавливать не нужно.

До слияния PR клонируйте ветку решения. После слияния можно указать `master`.

```sh
git clone --branch codex/lab-2 https://github.com/Catwithraincoat/docker-lab-2.git
cd docker-lab-2
docker compose -f docker_compose.yml up --build --wait --wait-timeout 60
docker compose -f docker_compose.yml ps
curl -i http://localhost:8080/health
```

Команда `up --wait` дожидается статуса `healthy`. Ожидается HTTP 200 и тело ответа `{"status":"UP","application":"demo"}`. Если порт 8080 занят, перед запуском задайте `export HOST_PORT=8081` и обращайтесь к `localhost:8081`.

Для просмотра журнала и завершения работы выполните

```sh
docker compose -f docker_compose.yml logs app
docker compose -f docker_compose.yml down
```

## Сборка и запуск без Compose

Освободите порт 8080. Выполните команды в каталоге с Dockerfile.

```sh
docker build --build-arg SOURCE_DATE_EPOCH=1796083200 -t spring-health:1.0.0 .
docker run --rm -d --name lab2-run -p 8080:8080 \
  -e SPRING_APPLICATION_NAME=lab2 spring-health:1.0.0
docker logs -f lab2-run
```

Дождитесь строки `Started HealthApplication` и нажмите Ctrl+C, чтобы выйти из просмотра журнала. Контейнер продолжит работать.

```sh
curl -i http://localhost:8080/health
docker inspect --format '{{.State.Health.Status}}' lab2-run
docker exec lab2-run id
```

Ожидается HTTP 200 и тело ответа `{"status":"UP","application":"lab2"}`. После первой успешной проверки Docker покажет `healthy`. Идентификаторы пользователя и группы процесса — `10001:10001`.

Для остановки выполните `docker stop lab2-run`. Флаг `--rm` удалит остановленный контейнер.

## Скриншоты проверки

### Compose · состояние контейнера и процесс Java

![Контейнер healthy, UID и GID 10001, Java работает как PID 1](screenshots/01-compose.png)

### Ответ /health при запуске через Compose

![curl получает HTTP 200, статус UP и имя demo](screenshots/02-health.png)

### Запуск через docker run с другим именем приложения

![После передачи имени lab2 через -e контейнер healthy, ответ HTTP 200 содержит lab2](screenshots/03-docker-run.png)

## Перенос образа на другую машину

Соберите проект из исходников по инструкции выше или перенесите готовый образ одним из двух способов ниже. Одноплатформенный образ рассчитан на машину с той же архитектурой процессора.

### Публикация в реестре

Пример для Docker Hub. Замените `your-user` своим логином и убедитесь, что у вас есть право на запись в репозиторий образов. Скрипт собирает образ и выполняет `docker push` только после успешной сборки. Он принимает имя с явным тегом версии и использует учётные данные Docker.

```sh
docker login docker.io
./build-and-push.sh docker.io/your-user/spring-health:1.0.0
```

На другой машине скопируйте `docker_compose.yml`. В его каталоге задайте то же имя образа. Для приватного образа сначала выполните `docker login`.

```sh
export APP_IMAGE=docker.io/your-user/spring-health:1.0.0
docker compose -f docker_compose.yml up --no-build --pull always --wait
curl -i http://localhost:8080/health
docker compose -f docker_compose.yml down
unset APP_IMAGE
```

### Передача без реестра

После локальной сборки сохраните образ.

```sh
docker save spring-health:1.0.0 | gzip -n > spring-health-1.0.0.tar.gz
```

Перенесите архив и `docker_compose.yml` в один каталог на другой машине. Запустите контейнер без обращения к сети для скачивания зависимостей или образа.

```sh
docker load -i spring-health-1.0.0.tar.gz
docker compose -f docker_compose.yml up --no-build --pull never --wait
curl -i http://localhost:8080/health
docker compose -f docker_compose.yml down
```

## Настройки и безопасность

- `SPRING_APPLICATION_NAME` задаёт имя в ответе. По умолчанию в образе используется `spring-health`, в Compose — `demo`.
- `SERVER_PORT` задаёт внутренний порт приложения и проверки Docker. При запуске через `docker run` для порта 9090 используйте `-p 8080:9090 -e SERVER_PORT=9090`. В Compose внутренний порт фиксирован, внешний задаёт `HOST_PORT`.
- `-p 8080:8080` публикует порт на всех интерфейсах хоста. Для локальной проверки используйте `-p 127.0.0.1:8080:8080`.
- Из этапа сборки в Alpine с JRE копируется только JAR. Процесс Java запускается напрямую, без прав root. Файл JAR доступен процессу только для чтения. Проверка использует встроенный в Alpine `wget`.

Для локального запуска с файловой системой только для чтения оставьте временные файлы Java и Tomcat в памяти. Сначала освободите порт 8080.

```sh
docker run --rm --read-only --tmpfs /tmp:rw,noexec,nosuid,size=32m \
  --cap-drop ALL --security-opt no-new-privileges \
  -p 127.0.0.1:8080:8080 -e SPRING_APPLICATION_NAME=demo spring-health:1.0.0
```

## Проверка воспроизводимости

У обоих базовых образов указаны тег и SHA-256. Версии зависимостей и плагинов задаёт родительский POM Spring Boot. Maven проверяет контрольные суммы при скачивании. Фиксированная дата применяется к содержимому JAR и самому файлу. Чтобы Docker зафиксировал и время создания образа, передавайте `SOURCE_DATE_EPOCH` явно в команде сборки.

Сравните идентификаторы двух сборок на одной архитектуре и с одной версией BuildKit.

```sh
for n in 1 2; do
  docker build --no-cache --build-arg SOURCE_DATE_EPOCH=1796083200 \
    -t spring-health:1.0.0 . || break
  docker image inspect --format '{{.Id}}' spring-health:1.0.0
done
```

Для получения исправлений безопасности обновляйте теги и SHA-256 базовых образов вместе, а также версию Spring Boot. После обновления повторите проверки.

Подробнее о настройках времени сборки в [документации Docker](https://docs.docker.com/build/ci/github-actions/reproducible-builds/) и [описании плагина Spring Boot для Maven](https://docs.spring.io/spring-boot/maven-plugin/packaging.html).
