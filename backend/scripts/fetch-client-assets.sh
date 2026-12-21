#!/usr/bin/env bash
# Downloads the third-party map libraries (maplibre-gl, pmtiles, three.js + glTF/DRACO decoders) into the folder the
# backend serves to the partner app at /v1/assets (CLIENT_ASSETS_DIR, default backend/client-assets).
# Run it once on the server (needs internet), and again after changing the versions below.
#   bash backend/scripts/fetch-client-assets.sh
# The app downloads these on first launch and caches them, so they are no longer packed in the APK.
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEST="${CLIENT_ASSETS_DIR:-$HERE/../client-assets}"
LIB="$DEST/map/lib"
CDN="https://cdn.jsdelivr.net/npm"

# "<package path on jsDelivr>|<file inside map/lib>"
FILES=(
  "maplibre-gl@4.7.1/dist/maplibre-gl.js|maplibre-gl.js"
  "maplibre-gl@4.7.1/dist/maplibre-gl.css|maplibre-gl.css"
  "pmtiles@3.2.0/dist/pmtiles.js|pmtiles.js"
  "three@0.160.0/build/three.module.js|three/build/three.module.js"
  "three@0.160.0/examples/jsm/loaders/GLTFLoader.js|three/examples/jsm/loaders/GLTFLoader.js"
  "three@0.160.0/examples/jsm/loaders/DRACOLoader.js|three/examples/jsm/loaders/DRACOLoader.js"
  "three@0.160.0/examples/jsm/utils/BufferGeometryUtils.js|three/examples/jsm/utils/BufferGeometryUtils.js"
  "three@0.160.0/examples/jsm/utils/SkeletonUtils.js|three/examples/jsm/utils/SkeletonUtils.js"
  "three@0.160.0/examples/jsm/environments/RoomEnvironment.js|three/examples/jsm/environments/RoomEnvironment.js"
  "three@0.160.0/examples/jsm/libs/meshopt_decoder.module.js|three/examples/jsm/libs/meshopt_decoder.module.js"
  "three@0.160.0/examples/jsm/libs/draco/gltf/draco_decoder.js|three/examples/jsm/libs/draco/gltf/draco_decoder.js"
  "three@0.160.0/examples/jsm/libs/draco/gltf/draco_decoder.wasm|three/examples/jsm/libs/draco/gltf/draco_decoder.wasm"
  "three@0.160.0/examples/jsm/libs/draco/gltf/draco_wasm_wrapper.js|three/examples/jsm/libs/draco/gltf/draco_wasm_wrapper.js"
)

for entry in "${FILES[@]}"; do
  src="${entry%%|*}"
  rel="${entry##*|}"
  out="$LIB/$rel"
  mkdir -p "$(dirname "$out")"
  if [ -s "$out" ]; then echo "have    $rel"; continue; fi
  echo "fetch   $rel"
  curl -fsSL --retry 3 -o "$out.part" "$CDN/$src"
  mv "$out.part" "$out"
done
echo "Done. Assets folder: $(cd "$DEST" && pwd)"
echo "Other files in that folder (fonts/, map/models/, offline/ style + .pmtiles terrain) are served as they are."
