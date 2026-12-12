#!/usr/bin/env bash
# Create a separate one-use identity for each build. Never reuse a public debug key.
set -euo pipefail
umask 077
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/37.0.0"
input=app/build/outputs/apk/release/app-release-unsigned.apk
out="${1:-dist}"
name=MusicWallpaper-3.3-personal.apk
mkdir -p "$out"
keydir=$(mktemp -d)
trap 'rm -f "$keydir/key.p12" "$keydir/aligned.apk"; rmdir "$keydir"' EXIT
"$tools/zipalign" -P 16 -f 4 "$input" "$keydir/aligned.apk"
export KEY_PASSWORD
KEY_PASSWORD=$(openssl rand -hex 32)
keytool -genkeypair -noprompt -alias personal -keyalg RSA -keysize 3072 -validity 10000 \
    -storetype PKCS12 -keystore "$keydir/key.p12" -storepass:env KEY_PASSWORD \
    -dname "CN=MusicWallpaper Personal"
"$tools/apksigner" sign --ks "$keydir/key.p12" --ks-key-alias personal \
    --ks-pass env:KEY_PASSWORD --v4-signing-enabled false \
    --out "$out/$name" "$keydir/aligned.apk"
unset KEY_PASSWORD
cd "$out"
"$tools/zipalign" -c -P 16 4 "$name"
"$tools/apksigner" verify --verbose --print-certs "$name" | tee certificate.txt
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
