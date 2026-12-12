#!/usr/bin/env bash
# Align and inspect the unsigned input before sending it to the isolated signer.
set -euo pipefail
umask 077
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/37.0.0"
input=app/build/outputs/apk/release/app-release-unsigned.apk
out="${1:-dist}"
name=aligned-unsigned.apk
mkdir -p "$out"
"$tools/zipalign" -P 16 -f 4 "$input" "$out/$name"
cd "$out"
"$tools/zipalign" -c -P 16 4 "$name"
"$tools/aapt" dump permissions "$name" | tee permissions.txt
"$tools/aapt" dump xmltree "$name" AndroidManifest.xml > manifest.txt
# Release resource optimization can shorten the packaged XML filename.
config=$("$tools/aapt2" dump resources "$name" | awk '$3 == "xml/network_security_config" {getline; print $3}')
test -n "$config"
"$tools/aapt" dump xmltree "$name" "$config" > network.txt
python3 - <<'PY'
import re
from pathlib import Path

text = Path("permissions.txt").read_text()
package = "com.lucasvinicius.musicwallpaper2.personal"
expected = {"android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE",
            package + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}
actual = set(re.findall(r"uses-permission[^:]*: name='([^']+)'", text))
if "package: " + package not in text or actual != expected:
    raise SystemExit(f"Unexpected permission list or package: {actual}")
manifest = Path("manifest.txt").read_text()
for name in ("allowBackup", "usesCleartextTraffic"):
    if not re.search(rf"android:{name}.*\(type 0x12\)0x0\s", manifest):
        raise SystemExit(f"Expected {name} to be disabled")
if "android:debuggable" in manifest or "android:networkSecurityConfig" not in manifest:
    raise SystemExit("Unexpected release security settings")
if not re.search(r"cleartextTrafficPermitted.*\(type 0x12\)0x0\s", Path("network.txt").read_text()):
    raise SystemExit("Network security configuration must block cleartext traffic")
PY
sha256sum "$name" > "$name.sha256"
sha256sum --check "$name.sha256"
cat "$name.sha256"
