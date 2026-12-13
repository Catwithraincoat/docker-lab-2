# Лабораторная работа 2. Spring Boot в Docker

Небольшой сервис на Java 21. По адресу `/health` он возвращает свой статус и имя. Имя можно менять при запуске контейнера без пересборки образа.

## Как запустить

Понадобится Docker с Compose. Maven соберет приложение внутри Docker, а в готовом контейнере Java будет работать без прав root.

```sh
git clone -b lab-2 https://github.com/Catwithraincoat/docker-lab-2.git
cd docker-lab-2
docker compose -p lab-2 -f docker_compose.yml up --build --wait
curl http://localhost:8080/health
```

В ответе будет `{"status":"UP","application":"demo"}`. Имя `demo` взято из [docker_compose.yml](docker_compose.yml).

Если порт 8080 занят, перед запуском Compose выполните `export HOST_PORT=8082`. Тогда сервис будет доступен по адресу [localhost:8082/health](http://localhost:8082/health).

Чтобы остановить приложение, выполните `docker compose -p lab-2 -f docker_compose.yml down`.

## Запуск без Compose

Зададим имя `lab2` через переменную `SPRING_APPLICATION_NAME`.

```sh
docker build --build-arg SOURCE_DATE_EPOCH=1796083200 -t spring-health:1.0.0 .
docker run --rm -d --name lab2-run -p 127.0.0.1:8082:8080 \
  -e SPRING_APPLICATION_NAME=lab2 spring-health:1.0.0
```

Через несколько секунд можно проверить ответ и остановить контейнер.

```sh
curl http://localhost:8082/health
docker stop lab2-run
```

В ответе появится новое имя — `{"status":"UP","application":"lab2"}`.

## Как перенести образ

Для публикации в Docker Hub замените `your-user` на свой логин.

```sh
docker login
./build-and-push.sh docker.io/your-user/spring-health:1.0.0
```

Можно обойтись и без Docker Hub. Сохраните образ командой `docker save -o app.tar spring-health:1.0.0`, перенесите файл на другой компьютер с той же архитектурой и выполните `docker load -i app.tar`.

## Скриншоты

![Контейнер запущен, Java работает без прав root](screenshots/01-compose.png)

![Ответ сервиса при запуске через Compose](screenshots/02-health.png)

![Имя приложения изменилось на lab2](screenshots/03-docker-run.png)
