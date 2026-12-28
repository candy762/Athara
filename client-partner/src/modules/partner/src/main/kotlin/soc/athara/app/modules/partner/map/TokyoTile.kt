package soc.athara.app.modules.partner.map

import android.content.Context
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionColor
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionHeight
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionOpacity
import org.maplibre.android.style.layers.PropertyFactory.visibility
import org.maplibre.android.style.sources.GeoJsonSource
import soc.athara.app.modules.partner.assets.RemoteAssets

/**
 * PLATEAU buildings for one 1 km tile (mesh 53394611, Tokyo Station), built by tools/tilegen and
 * downloaded from the backend. Source: Project PLATEAU (MLIT).
 * While the camera centre is over the tile, the basemap's own 3D buildings are hidden to avoid overlap.
 */
object TokyoTile {
    // The id must not contain "building": other map code treats such layers as the basemap's.
    private const val LAYER = "tokyo-tile"
    private const val PATH = "map/tiles/53394611.geojson"

    private var indoor = false
    private var inside = false

    fun addLayer(context: Context, style: Style) {
        inside = false
        val file = RemoteAssets.file(context, PATH) ?: return // not downloaded yet
        style.addSource(GeoJsonSource(LAYER, file.toURI()))
        val layer = FillExtrusionLayer(LAYER, LAYER)
        layer.minZoom = 14f
        layer.setProperties(
            fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            fillExtrusionHeight(Expression.get("h")),
            fillExtrusionOpacity(1f),
        )
        style.addLayer(layer)
    }

    fun onCamera(map: MapLibreMap) {
        val style = map.style ?: return
        val camera = map.cameraPosition
        val target = camera.target ?: return
        val now = camera.zoom >= 14.0 &&
            target.latitude in 35.675..35.683334 && target.longitude in 139.7625..139.775
        if (now == inside) return
        inside = now
        apply(style)
    }

    fun setIndoor(style: Style, enabled: Boolean) {
        indoor = enabled
        apply(style)
    }

    private fun apply(style: Style) {
        val tile = style.getLayer(LAYER) ?: return
        tile.setProperties(visibility(if (indoor) Property.NONE else Property.VISIBLE))
        val base = if (indoor || inside) Property.NONE else Property.VISIBLE
        style.layers
            .filter { (it is FillExtrusionLayer && it.id.contains("building")) || it.id == "building-contact-shadow" }
            .forEach { it.setProperties(visibility(base)) }
    }
}
