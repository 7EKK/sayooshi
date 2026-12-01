#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
version=3.4.16
sha=7322236cd12090c3eb40b9728be4d49c76f66ad17d04369584d4ecad5cf77c68
mkdir -p .deps/notices
archive=".deps/SDL3-$version.tar.gz"
if [ ! -f "$archive" ]; then
    curl --fail --location --retry 3 "https://github.com/libsdl-org/SDL/releases/download/release-$version/SDL3-$version.tar.gz" -o "$archive.tmp"
    mv "$archive.tmp" "$archive"
fi
python3 - "$archive" "$sha" <<'PY'
import hashlib, sys
with open(sys.argv[1], 'rb') as f:
    digest = hashlib.file_digest(f, 'sha256').hexdigest() if hasattr(hashlib, 'file_digest') else hashlib.sha256(f.read()).hexdigest()
if digest != sys.argv[2]:
    raise SystemExit('SDL SHA-256 mismatch; delete the archive and retry.')
PY
if [ ! -f ".deps/SDL3-$version/CMakeLists.txt" ]; then
    tar -xzf "$archive" -C .deps
fi
cp "../engine/third_party/fonts/Kosugi-LICENSE.txt" .deps/notices/Kosugi-LICENSE.txt
cp "../site/licenses/SDL3.txt" .deps/notices/SDL3.txt
cp "../site/licenses/stb.txt" .deps/notices/stb.txt
cp ../LICENSE .deps/notices/Sayooshi-LICENSE.txt
