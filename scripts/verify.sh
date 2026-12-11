#!/usr/bin/env bash
# Cổng kiểm tra: build + toàn bộ test. --final: thêm E2E và yêu cầu docs/TASKS.md không còn việc mở.
set -uo pipefail
cd "$(dirname "$0")/.."
fail=0
# Lớp do IDE biên dịch có thể mới hơn mã nguồn và làm Maven bỏ qua biên dịch lại: luôn build sạch.
rm -rf */target/classes */target/test-classes
echo "== build + test =="
log="$(mktemp)"
if ! mvn -B install > "$log" 2>&1; then
  fail=1
  grep -E "ERROR|FAIL" "$log" | head -40
fi
grep -E "Tests run:.*Time" "$log" | sed 's/^\[[A-Z]*\] //'
rm -f "$log"
echo "== mobile (Android) =="
if [ -f mobile/local.properties ] || [ -n "${ANDROID_HOME:-}" ]; then
  if (cd mobile && ./gradlew -q --no-daemon testDebugUnitTest > /dev/null 2>&1); then
    n=$(grep -ho '<testsuite [^>]*' mobile/app/build/test-results/testDebugUnitTest/*.xml \
      | grep -o ' tests="[0-9]*"' | grep -o '[0-9]*' | awk '{t+=$1} END {print t}')
    echo "test JVM mobile: PASS ($n test)"
  else
    echo "test JVM mobile: FAIL (cd mobile && ./gradlew testDebugUnitTest)"
    fail=1
  fi
else
  echo "bỏ qua: chưa có Android SDK (tạo mobile/local.properties, xem mobile/README.md)"
fi
if [ "${1:-}" = "--final" ]; then
  echo "== e2e =="
  if [ -x scripts/e2e.sh ]; then scripts/e2e.sh || fail=1; else echo "thiếu scripts/e2e.sh"; fail=1; fi
  echo "== việc còn mở =="
  if grep -nE '^- \[ \]' docs/TASKS.md; then fail=1; else echo "không còn"; fi
fi
[ $fail -eq 0 ] && echo "VERIFY: PASS" || echo "VERIFY: FAIL"
exit $fail
