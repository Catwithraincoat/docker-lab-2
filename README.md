# Лабораторная работа 2.2. Docker Compose

В этой версии у приложения появился счетчик. Spring Boot хранит его значение в PostgreSQL, а Nginx принимает запросы на порту 80 и передает их приложению.

## Как запустить

Понадобятся Docker с Compose и свободный порт 80. Можно сразу запускать с настройками по умолчанию.

```sh
git clone -b lab-2.2 https://github.com/Catwithraincoat/docker-lab-2.git
cd docker-lab-2
docker compose up -d
docker compose ps
```

Откройте [localhost](http://localhost/). В новой базе счетчик равен нулю. По адресу [localhost/health](http://localhost/health) можно проверить, что приложение отвечает и видит базу.

Настройки можно поменять в `.env`. Для этого до первого запуска скопируйте [`.env.example`](.env.example) в `.env` и отредактируйте его.

## Сохранится ли счетчик после перезапуска?

Увеличим счетчик на единицу, удалим контейнеры и запустим их заново.

```sh
curl -X POST http://localhost/counter
docker compose down
docker compose up -d
curl http://localhost/counter
```

Оба запроса должны вернуть одно и то же значение. Например, при первом запуске это будет `{"count":1}`.

PostgreSQL хранит данные в томе `pgdata`. Пароль создается автоматически и хранится в отдельном томе `db-secret`. Команда `docker compose down` сохраняет оба тома, а `docker compose down -v` удаляет их вместе с данными.

## Как связаны контейнеры

Снаружи доступен только Nginx. Он обращается к `app:8080` по сети `frontend`. Приложение подключается к `db:5432` по сети `backend`. У Nginx доступа к этой сети нет.
