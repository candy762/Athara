package soc.athara.app.modules.partner.map

import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/**
 * Dropped pins only. Deliberately plain: one fixed icon, no text, font, filter or expressions, and it never
 * takes part in collision, so nothing on the map can hide it.
 */
internal object UserPinLayer {
    const val LAYER = "userpins-layer"
    private const val SOURCE = "userpins-source"

    fun show(style: Style, pins: List<Triple<String, Double, Double>>) {
        if (style.getSource(SOURCE) == null)
            style.addSource(GeoJsonSource(SOURCE, FeatureCollection.fromFeatures(emptyList<Feature>())))
        if (style.getLayer(LAYER) == null) {
            val layer = SymbolLayer(LAYER, SOURCE).withProperties(
                iconImage("pin-drop"),
                iconSize(0.8f),
                iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
            )
            // under the selection overlay, so a tapped pin still shows its highlight
            if (style.getLayer(PinAnim.LAYER) != null) style.addLayerBelow(layer, PinAnim.LAYER) else style.addLayer(layer)
        }
        val features = pins.map { (key, lat, lon) ->
            Feature.fromGeometry(Point.fromLngLat(lon, lat)).also {
                it.addStringProperty("pid", key)
                it.addStringProperty("cat", "drop")
                it.addStringProperty("name", "Dropped pin")
                it.addStringProperty("color", PinCats.labelColor("drop"))
                it.addNumberProperty("sc", 1.15f)
            }
        }
        style.getSourceAs<GeoJsonSource>(SOURCE)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }
}
