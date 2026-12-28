package soc.athara.app.modules.partner.map.world

import android.content.Context
import java.util.concurrent.atomic.AtomicReference

/** Process-wide capability and cache owner for the procedural map subsystem. */
object WorldRuntime {
    private val profileRef = AtomicReference<WorldDeviceProfile?>(null)
    @Volatile private var cacheRef: WorldTileCache? = null

    fun profile(context: Context): WorldDeviceProfile = profileRef.get() ?: synchronized(this) {
        profileRef.get() ?: WorldDeviceProfile.detect(context.applicationContext).also(profileRef::set)
    }

    fun cache(context: Context): WorldTileCache = cacheRef ?: synchronized(this) {
        cacheRef ?: WorldTileCache(context.applicationContext).also { cacheRef = it }
    }

    fun infrastructureFeatureBudget(context: Context): Int = when (profile(context).tier) {
        WorldRenderTier.COMPATIBILITY -> 2_500
        WorldRenderTier.STANDARD -> 7_000
        WorldRenderTier.ENHANCED -> 14_000
    }
}
