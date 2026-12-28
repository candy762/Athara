# tilegen

PLATEAU CityGML buildings to GeoJSON (Tokyo Station tile, mesh 53394611).

CI (`.github/workflows/ci_full-build.yml`) tests, builds, downloads the tile and uploads
`tile-<mesh>` (GeoJSON + attribution).

Local: `cargo run --release -- out.geojson data/*.gml`

MapLibre: GeoJSON source + FillExtrusionLayer, height = get("h"), colour = toColor(get("c")).
Scope: flat roofs from LOD0 outlines; no LOD2 roofs or facades yet.
