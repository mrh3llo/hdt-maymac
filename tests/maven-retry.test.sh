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
run_case() {
    CASE=$1
    export CASE
    expected_status=$2
    expected_count=$3
    expected_delays=$4
    shift 4
    expected_arguments="-B -ntp $*"
    rm -f "$fixture/count" "$fixture/arguments" "$fixture/delays"
    if sh "$project/scripts/maven-retry.sh" "$@" >"$fixture/output" 2>&1; then status=0; else status=$?; fi
    [ "$status" -eq "$expected_status" ]
    [ "$(cat "$fixture/count")" -eq "$expected_count" ]
    delays=''
    [ ! -f "$fixture/delays" ] || delays=$(tr '\n' ' ' <"$fixture/delays")
    [ "$delays" = "$expected_delays" ]
    [ "$(grep -Fxc -- "$expected_arguments" "$fixture/arguments")" -eq "$expected_count" ]
    printf 'PASS %s\n' "$CASE"
}
run_case success 0 1 '' dependency:go-offline
run_case success 0 1 '' clean verify
run_case recover 0 3 '30 60 ' clean verify
run_case limited 7 4 '30 60 120 ' clean verify
run_case missing 22 1 '' clean verify
run_case compile 2 1 '' clean verify
run_case tests 1 1 '' clean verify
printf 'PASS: 7 kịch bản, giữ tham số Maven và exit code; sleep giả, không gọi mạng.\n'
