#!/bin/sh
set -u
log=$(mktemp) || exit 1
trap 'rm -f "$log"' 0
attempt=1
delay=30
while :; do
    if mvn -B -ntp "$@" >"$log" 2>&1; then
        cat "$log"
        exit 0
    else
        status=$?
    fi
    cat "$log"
    if [ "$attempt" -ge 4 ] ||
       ! grep -Eq 'Could not transfer artifact .*status code: 429([, ]|$)' "$log" ||
       grep -Eq 'COMPILATION ERROR|There are test failures|Tests run:.*(Failures|Errors): [1-9]' "$log"; then
        exit "$status"
    fi
    printf 'Maven Central trả HTTP 429; thử lại lần %s/4 sau %s giây.\n' "$((attempt + 1))" "$delay" >&2
    sleep "$delay"
    attempt=$((attempt + 1))
    delay=$((delay * 2))
done
