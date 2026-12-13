#!/bin/sh
set -eu

usage() {
    echo "Использование: $0 registry/namespace/image:version" >&2
    echo "Укажите имя образа с тегом версии, например ghcr.io/owner/spring-health:1.0.0" >&2
    exit 2
}

[ "$#" -eq 1 ] || usage
image=$1
case "$image" in
    -*|*@*|*:latest) usage ;;
    */*) ;;
    *) usage ;;
esac
case "${image##*/}" in
    ?*:?*) ;;
    *) usage ;;
esac

cd "$(dirname "$0")"
docker build --build-arg SOURCE_DATE_EPOCH=1796083200 --tag "$image" .
docker push "$image"
