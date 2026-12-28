# World map rendering update

Visible native MapLibre rendering changes:
- Building extrusions start at zoom 12.5 instead of 14.
- Existing building extrusion layers are kept enabled through street-level zoom and receive vertical gradient shading.
- Building footprints use a cool blue-gray stylized palette with a darker outline and underlay.
- Building contact-shadow passes are tuned for the earlier zoom range.
- Procedural infrastructure generation (roads, sidewalks, rail, platforms, bridges, tunnels and stairs) starts at zoom 14 instead of 15.

No WebView or HTML renderer is used by this update. The existing GitHub Actions workflow builds the `client-partner` debug APK on push.
