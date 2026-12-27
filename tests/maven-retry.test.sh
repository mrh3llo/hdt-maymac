#!/bin/sh
set -eu
project=$(pwd)
fixture="$project/target/maven-retry-test-$$"
mkdir -p "$fixture/bin"
export RETRY_TEST_DIR="$fixture"
cat >"$fixture/bin/mvn" <<'STUB'
#!/bin/sh
count=0
[ ! -f "$RETRY_TEST_DIR/count" ] || count=$(cat "$RETRY_TEST_DIR/count")
count=$((count + 1))
printf '%s\n' "$count" >"$RETRY_TEST_DIR/count"
printf '%s\n' "$*" >>"$RETRY_TEST_DIR/arguments"
case "$CASE" in
    success) echo 'BUILD SUCCESS'; exit 0 ;;
    recover) [ "$count" -ge 3 ] && { echo 'BUILD SUCCESS'; exit 0; } ;;
    unavailable)
        [ "$count" -ge 4 ] && { echo 'BUILD SUCCESS'; exit 0; }
        echo 'Could not transfer artifact sample:pom:1 from/to google-maven-central (https://maven-central.storage-download.googleapis.com/maven2/): status code: 503, Service Unavailable'
        exit 7 ;;
    timeout)
        [ "$count" -ge 4 ] && { echo 'BUILD SUCCESS'; exit 0; }
        echo 'Could not transfer artifact sample:pom:1: Read timed out'; exit 7 ;;
    forbidden) echo 'Could not transfer artifact sample:pom:1: status code: 403, Forbidden'; exit 23 ;;
    tls) echo 'Could not transfer artifact sample:pom:1: PKIX path building failed'; exit 24 ;;
    checksum) echo 'Could not transfer artifact sample:pom:1: Checksum validation failed'; exit 25 ;;
    unknown) echo 'Could not transfer artifact sample:pom:1: repository configuration invalid'; exit 26 ;;
    missing) echo 'Could not transfer artifact sample:pom:1: status code: 404, Not Found'; exit 22 ;;
    compile) echo 'COMPILATION ERROR'; exit 2 ;;
    tests) echo 'Tests run: 4, Failures: 1, Errors: 0'; echo 'Could not transfer artifact sample:pom:1: status code: 429, Too Many Requests'; exit 1 ;;
esac
echo 'Non-resolvable parent POM: Could not transfer artifact sample:pom:1: status code: 429, reason phrase: Too Many Requests (429)'
exit 7
STUB
cat >"$fixture/bin/sleep" <<'STUB'
#!/bin/sh
printf '%s\n' "$1" >>"$RETRY_TEST_DIR/delays"
STUB
chmod +x "$fixture/bin/mvn" "$fixture/bin/sleep"
PATH="$fixture/bin:$PATH"
export PATH
settings="$project/scripts/maven-settings.xml"
run_case() {
    CASE=$1
    export CASE
    expected_status=$2
    expected_count=$3
    expected_delays=$4
    shift 4
    rm -f "$fixture/count" "$fixture/arguments" "$fixture/delays"
    if sh "$project/scripts/maven-retry.sh" "$@" >"$fixture/output" 2>&1; then status=0; else status=$?; fi
    [ "$status" -eq "$expected_status" ]
    [ "$(cat "$fixture/count")" -eq "$expected_count" ]
    delays=''
    [ ! -f "$fixture/delays" ] || delays=$(tr '\n' ' ' <"$fixture/delays")
    [ "$delays" = "$expected_delays" ]
    mirror_args="-B -ntp -s $settings $*"
    central_args="-B -ntp $*"
    expected_mirror=$expected_count
    [ "$expected_mirror" -gt 3 ] && expected_mirror=3
    expected_central=$((expected_count - expected_mirror))
    [ "$(grep -Fxc -- "$mirror_args" "$fixture/arguments")" -eq "$expected_mirror" ]
    [ "$(grep -Fxc -- "$central_args" "$fixture/arguments")" -eq "$expected_central" ]
    printf 'PASS %s\n' "$CASE"
}
run_case success 0 1 '' dependency:go-offline
run_case success 0 1 '' clean verify
run_case recover 0 3 '15 30 ' clean verify
run_case limited 7 4 '15 30 60 ' clean verify
run_case unavailable 0 4 '15 30 60 ' clean verify
run_case timeout 0 4 '15 30 60 ' clean verify
run_case forbidden 23 1 '' clean verify
run_case tls 24 1 '' clean verify
run_case checksum 25 1 '' clean verify
run_case unknown 26 1 '' clean verify
run_case missing 22 1 '' clean verify
run_case compile 2 1 '' clean verify
run_case tests 1 1 '' clean verify
printf 'PASS: 13 kịch bản, mirror 3 lần rồi fallback Central, giữ tham số Maven và exit code; sleep giả, không gọi mạng.\n'
