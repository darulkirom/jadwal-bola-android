#!/usr/bin/env bash
# Ambil AOSP testkey (kunci PUBLIK dari tree AOSP) ke direktori ./keys
# dan validasi dengan openssl. Diagnostik per-sumber keluar sebagai ::warning::.
set -uo pipefail

OUT_DIR="${1:-keys}"
mkdir -p "$OUT_DIR"
cd "$OUT_DIR"
tmp="$(mktemp -d)"

# get <url> <raw|b64> <dest>
get() {
  local url="$1" mode="$2" dest="$3" code
  code="$(curl -sSL -o "$tmp/raw" -w '%{http_code}' "$url")" || { echo "::warning::curl gagal <- $url"; return 1; }
  if [ "$code" != 200 ]; then
    echo "::warning::HTTP $code <- $url"
    return 1
  fi
  if [ "$mode" = b64 ]; then
    base64 -d < "$tmp/raw" > "$dest" 2>/dev/null || { echo "::warning::base64 tidak valid <- $url"; return 1; }
  else
    cp "$tmp/raw" "$dest"
  fi
}

try_source() {
  local mode="$1" base="$2" q="" err
  [ "$mode" = b64 ] && q="?format=TEXT"
  get "$base/testkey.pk8$q" "$mode" testkey.pk8 || return 1
  get "$base/testkey.x509.pem$q" "$mode" testkey.x509.pem || return 1
  err="$(openssl pkcs8 -inform DER -nocrypt -in testkey.pk8 -noout 2>&1)" \
    || { echo "::warning::testkey.pk8 tidak valid ($(echo "$err" | head -1)) <- $base"; return 1; }
  err="$(openssl x509 -in testkey.x509.pem -noout 2>&1)" \
    || { echo "::warning::testkey.x509.pem tidak valid ($(echo "$err" | head -1)) <- $base"; return 1; }
}

P=target/product/security
SOURCES=(
  "raw https://raw.githubusercontent.com/aosp-mirror/platform_build/master/$P"
  "raw https://raw.githubusercontent.com/aosp-mirror/platform_build/main/$P"
  "raw https://raw.githubusercontent.com/aosp-mirror/platform_build/android-14.0.0_r1/$P"
  "raw https://raw.githubusercontent.com/aosp-mirror/platform_build/android-13.0.0_r1/$P"
  "b64 https://android.googlesource.com/platform/build/+/refs/heads/main/$P"
  "b64 https://android.googlesource.com/platform/build/+/refs/heads/master/$P"
  "b64 https://android.googlesource.com/platform/build/+/refs/tags/android-14.0.0_r1/$P"
  "b64 https://android.googlesource.com/platform/build/make/+/refs/heads/main/$P"
  "raw https://raw.githubusercontent.com/LineageOS/android_build/lineage-21.0/$P"
  "raw https://raw.githubusercontent.com/LineageOS/android_build/lineage-20.0/$P"
  "raw https://raw.githubusercontent.com/LineageOS/android_build/lineage-18.1/$P"
)

for s in "${SOURCES[@]}"; do
  mode="${s%% *}"
  url="${s#* }"
  echo "Coba: $url"
  if try_source "$mode" "$url"; then
    echo "OK  : $url"
    openssl x509 -in testkey.x509.pem -noout -subject -fingerprint -sha256
    exit 0
  fi
  rm -f testkey.pk8 testkey.x509.pem
done

echo "::error::Gagal ambil AOSP testkey dari semua sumber"
exit 1
