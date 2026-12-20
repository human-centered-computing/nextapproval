#!/bin/bash
# Deliberate local test entry point. This does not send the result to NextApprove.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
module="${NEXTAPPROVE_AKIS_MODULE:-}"
safe_module_pattern="^/(Library|usr/local)/[a-zA-Z0-9_./ -]+[.]dylib$"
if [[ ! "$module" =~ $safe_module_pattern || ! -f "$module" ]]; then
  echo 'Doğrulanmış AKİS PKCS#11 kütüphanesi henüz yapılandırılmadı.'
  exit 2
fi
if [[ -z "${1:-}" ]]; then
  echo 'Örnek PDF dosyanı bu komuta parametre olarak ver.'
  exit 2
fi
if [[ ! -r "$here/target/classpath.txt" || ! -r "$here/target/nextapproval-device-0.1.0-SNAPSHOT.jar" ]]; then
  echo 'Yerel PDF imza aracı henüz derlenmemiş.'
  exit 2
fi
out="$HOME/Downloads/NextApprove-Kart-Test-Imzali.pdf"
if [[ -n "${2:-}" ]]; then out="$2"; fi
dir="$(mktemp -d "${TMPDIR:-/tmp}/nextapprove-p11.XXXXXX")"
trap 'rm -f "$dir/akis.cfg"; rmdir "$dir"' EXIT
umask 077
printf 'name = NextApproveLocalCard\nlibrary = "%s"\n' "$module" > "$dir/akis.cfg"
java -cp "$here/target/nextapproval-device-0.1.0-SNAPSHOT.jar:$(cat "$here/target/classpath.txt")" \
  org.hcc.nextapproval.device.LocalCardSigner sign "$dir/akis.cfg" "$1" "$out"
