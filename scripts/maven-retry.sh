#!/bin/sh
set -u
# Maven Central (repo.maven.apache.org) trả HTTP 429 cho IP build dùng chung của Render
# trong suốt thời gian build. Dùng mirror Google cho 3 lần đầu, lần cuối thử lại Central gốc.
script_dir=$(dirname "$0")
settings="$script_dir/maven-settings.xml"
log=$(mktemp) || exit 1
trap 'rm -f "$log"' 0
attempt=1
delay=15
max_attempts=4
while :; do
    if [ "$attempt" -lt "$max_attempts" ] && [ -f "$settings" ]; then
        printf 'Maven: mirror Google, lần %s/%s.\n' "$attempt" "$max_attempts" >&2
        mvn -B -ntp -s "$settings" "$@" >"$log" 2>&1
    else
        printf 'Maven: Central gốc, lần %s/%s.\n' "$attempt" "$max_attempts" >&2
        mvn -B -ntp "$@" >"$log" 2>&1
    fi
    status=$?
    if [ "$status" -eq 0 ]; then
        cat "$log"
        exit 0
    fi
    cat "$log"
    retryable=0
    if [ "$attempt" -lt "$max_attempts" ] &&
       grep -q 'Could not transfer artifact' "$log" &&
       ! grep -Eiq 'COMPILATION ERROR|There are test failures|Tests run:.*(Failures|Errors): [1-9]|PKIX|SSLHandshakeException|certificate|checksum' "$log"; then
        if grep -Eq 'status code: [0-9]{3}' "$log"; then
            grep -Eq 'status code: (429|5[0-9][0-9])([, ]|$)' "$log" && retryable=1
        elif grep -Eiq 'timed out|connection reset|temporary failure in name resolution' "$log"; then
            retryable=1
        fi
    fi
    if [ "$retryable" -ne 1 ]; then
        exit "$status"
    fi
    next=$((attempt + 1))
    printf 'Tải dependency tạm thất bại (429/5xx/timeout); thử lại lần %s/%s sau %s giây.\n' "$next" "$max_attempts" "$delay" >&2
    sleep "$delay"
    attempt=$next
    delay=$((delay * 2))
done
