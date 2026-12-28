package soc.athara.app.modules.partner.map.world

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/** Fixed, deterministic world-generation settings. */
object WorldConfig {
    const val GENERATOR_VERSION = 1
    const val CACHE_DIRECTORY = "procedural-world-v1"
    const val DEFAULT_BUILDING_HEIGHT_METERS = 8.0
    const val MIN_BUILDING_HEIGHT_METERS = 3.0
    const val MAX_BUILDING_HEIGHT_METERS = 180.0
    const val MAX_FEATURES_PER_TILE = 12_000
    const val MAX_VERTICES_PER_TILE = 180_000
    const val NEAR_DETAIL_ZOOM = 17.0
    const val MID_DETAIL_ZOOM = 14.5
}

enum class WorldRenderTier { COMPATIBILITY, STANDARD, ENHANCED }

data class WorldDeviceProfile(
    val tier: WorldRenderTier,
    val maxVerticesPerTile: Int,
    val maxConcurrentJobs: Int,
    val supportsEs3: Boolean,
    val lowRam: Boolean,
) {
    companion object {
        fun detect(context: Context): WorldDeviceProfile {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val lowRam = manager.isLowRamDevice
            val es3 = manager.deviceConfigurationInfo.reqGlEsVersion >= 0x00030000
            val memoryClass = manager.memoryClass
            val tier = when {
                lowRam || memoryClass < 192 -> WorldRenderTier.COMPATIBILITY
                es3 && memoryClass >= 384 -> WorldRenderTier.ENHANCED
                else -> WorldRenderTier.STANDARD
            }
            return WorldDeviceProfile(
                tier = tier,
                maxVerticesPerTile = when (tier) {
                    WorldRenderTier.COMPATIBILITY -> 24_000
                    WorldRenderTier.STANDARD -> 80_000
                    WorldRenderTier.ENHANCED -> WorldConfig.MAX_VERTICES_PER_TILE
                },
                maxConcurrentJobs = if (lowRam) 1 else 2,
                supportsEs3 = es3,
                lowRam = lowRam,
            )
        }
    }
}

enum class WorldFeatureKind { BUILDING, ROAD, BRIDGE, TUNNEL, RAIL, WATER, VEGETATION, PLAZA, TERRAIN }

data class WorldPoint(val x: Double, val y: Double, val z: Double = 0.0)
data class WorldFeature(
    val id: String,
    val kind: WorldFeatureKind,
    val footprint: List<WorldPoint>,
    val heightMeters: Double = 0.0,
    val baseMeters: Double = 0.0,
    val material: Int = 0,
)

data class WorldMesh(
    val positions: FloatArray,
    val normals: FloatArray,
    val indices: IntArray,
    val materialIds: IntArray,
) {
    val vertexCount: Int get() = positions.size / 3
    val triangleCount: Int get() = indices.size / 3
    fun isValid(): Boolean = positions.size % 3 == 0 && normals.size == positions.size &&
        indices.size % 3 == 0 && materialIds.size == indices.size / 3 &&
        indices.all { it >= 0 && it < vertexCount }
}

data class GeneratedWorldTile(
    val tileKey: String,
    val generatorVersion: Int,
    val meshes: List<WorldMesh>,
) {
    val vertexCount: Int get() = meshes.sumOf { it.vertexCount }
}

/** Deterministic CPU geometry builder. Renderer-specific upload is deliberately separate. */
object ProceduralWorldBuilder {
    fun build(tileKey: String, features: List<WorldFeature>, vertexBudget: Int): GeneratedWorldTile {
        val output = ArrayList<WorldMesh>()
        var used = 0
        for (feature in features.take(WorldConfig.MAX_FEATURES_PER_TILE)) {
            val mesh = when (feature.kind) {
                WorldFeatureKind.BUILDING, WorldFeatureKind.BRIDGE, WorldFeatureKind.TUNNEL,
                WorldFeatureKind.PLAZA -> extrude(feature)
                WorldFeatureKind.ROAD, WorldFeatureKind.RAIL, WorldFeatureKind.WATER,
                WorldFeatureKind.VEGETATION, WorldFeatureKind.TERRAIN -> surface(feature)
            } ?: continue
            if (used + mesh.vertexCount > vertexBudget) continue
            if (mesh.isValid()) {
                output += mesh
                used += mesh.vertexCount
            }
        }
        return GeneratedWorldTile(tileKey, WorldConfig.GENERATOR_VERSION, output)
    }

    private fun extrude(feature: WorldFeature): WorldMesh? {
        val ring = cleanRing(feature.footprint)
        if (ring.size < 3) return null
        val base = feature.baseMeters.coerceAtLeast(0.0)
        val height = feature.heightMeters.takeIf { it.isFinite() && it > 0.0 }
            ?.coerceIn(WorldConfig.MIN_BUILDING_HEIGHT_METERS, WorldConfig.MAX_BUILDING_HEIGHT_METERS)
            ?: WorldConfig.DEFAULT_BUILDING_HEIGHT_METERS
        val top = base + height
        val positions = ArrayList<Float>()
        val normals = ArrayList<Float>()
        val indices = ArrayList<Int>()
        val materials = ArrayList<Int>()
        fun vertex(p: WorldPoint, z: Double, nx: Double, ny: Double, nz: Double): Int {
            val i = positions.size / 3
            positions.add(p.x.toFloat()); positions.add(p.y.toFloat()); positions.add(z.toFloat())
            normals.add(nx.toFloat()); normals.add(ny.toFloat()); normals.add(nz.toFloat())
            return i
        }
        // Side quads, split into triangles. Polygon winding is normalized by cleanRing.
        for (i in ring.indices) {
            val a = ring[i]; val b = ring[(i + 1) % ring.size]
            val dx = b.x - a.x; val dy = b.y - a.y
            val length = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-9)
            val nx = dy / length; val ny = -dx / length
            val v0 = vertex(a, base, nx, ny, 0.0)
            val v1 = vertex(b, base, nx, ny, 0.0)
            val v2 = vertex(b, top, nx, ny, 0.0)
            val v3 = vertex(a, top, nx, ny, 0.0)
            indices.addAll(listOf(v0, v1, v2, v0, v2, v3)); materials.add(feature.material); materials.add(feature.material)
        }
        // Flat roof fan; source footprint polygons are expected to be simple and approximately convex.
        val roofCenter = WorldPoint(ring.map { it.x }.average(), ring.map { it.y }.average(), top)
        val centerIndex = vertex(roofCenter, top, 0.0, 0.0, 1.0)
        val roofIndices = ring.map { vertex(it, top, 0.0, 0.0, 1.0) }
        for (i in roofIndices.indices) {
            indices.addAll(listOf(centerIndex, roofIndices[i], roofIndices[(i + 1) % roofIndices.size]))
            materials.add(feature.material)
        }
        return WorldMesh(positions.toFloatArray(), normals.toFloatArray(), indices.toIntArray(), materials.toIntArray())
    }

    private fun surface(feature: WorldFeature): WorldMesh? {
        val ring = cleanRing(feature.footprint)
        if (ring.size < 3) return null
        val positions = ArrayList<Float>()
        val normals = ArrayList<Float>()
        val indices = ArrayList<Int>()
        val materials = ArrayList<Int>()
        val z = feature.baseMeters.coerceAtLeast(0.0)
        val cx = ring.map { it.x }.average(); val cy = ring.map { it.y }.average()
        positions += cx.toFloat(); positions += cy.toFloat(); positions += z.toFloat()
        normals.addAll(listOf(0f, 0f, 1f))
        for (p in ring) {
            positions += p.x.toFloat(); positions += p.y.toFloat(); positions += z.toFloat()
            normals.addAll(listOf(0f, 0f, 1f))
        }
        for (i in ring.indices) {
            indices.addAll(listOf(0, i + 1, (i + 1) % ring.size + 1))
            materials.add(feature.material)
        }
        return WorldMesh(positions.toFloatArray(), normals.toFloatArray(), indices.toIntArray(), materials.toIntArray())
    }

    private fun cleanRing(points: List<WorldPoint>): List<WorldPoint> {
        val result = ArrayList<WorldPoint>()
        for (p in points) if (p.x.isFinite() && p.y.isFinite() && p.z.isFinite() &&
            (result.isEmpty() || kotlin.math.hypot(p.x - result.last().x, p.y - result.last().y) > 0.001)) result += p
        if (result.size > 1 && kotlin.math.hypot(result.first().x - result.last().x, result.first().y - result.last().y) < 0.001) result.removeAt(result.lastIndex)
        if (result.size < 3) return emptyList()
        val area = result.indices.sumOf { i ->
            val a = result[i]; val b = result[(i + 1) % result.size]
            a.x * b.y - b.x * a.y
        }
        return if (area < 0.0) result.reversed() else result
    }
}

/** Atomic, versioned on-device cache for generated tile geometry. */
class WorldTileCache(context: Context) {
    private val root = File(context.cacheDir, WorldConfig.CACHE_DIRECTORY).apply { mkdirs() }
    private val locks = ConcurrentHashMap<String, Any>()

    suspend fun read(tileKey: String): GeneratedWorldTile? = withContext(Dispatchers.IO) {
        synchronized(locks.getOrPut(tileKey) { Any() }) {
            val file = fileFor(tileKey)
            if (!file.isFile) return@synchronized null
            runCatching {
                DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
                    val magic = input.readInt()
                    val version = input.readInt()
                    if (magic != MAGIC || version != WorldConfig.GENERATOR_VERSION) return@use null
                    val storedKey = input.readUTF()
                    if (storedKey != tileKey) return@use null
                    val meshCount = input.readInt().coerceIn(0, 100_000)
                    val meshes = ArrayList<WorldMesh>(meshCount)
                    repeat(meshCount) {
                        val pc = input.readInt().coerceIn(0, WorldConfig.MAX_VERTICES_PER_TILE * 3)
                        val positions = FloatArray(pc) { input.readFloat() }
                        val nc = input.readInt().coerceIn(0, pc)
                        val normals = FloatArray(nc) { input.readFloat() }
                        val ic = input.readInt().coerceIn(0, WorldConfig.MAX_VERTICES_PER_TILE * 6)
                        val indices = IntArray(ic) { input.readInt() }
                        val mc = input.readInt().coerceIn(0, WorldConfig.MAX_VERTICES_PER_TILE * 2)
                        val materials = IntArray(mc) { input.readInt() }
                        WorldMesh(positions, normals, indices, materials).takeIf { it.isValid() }?.let(meshes::add)
                    }
                    GeneratedWorldTile(tileKey, version, meshes)
                }
            }.getOrNull()
        }
    }

    suspend fun write(tile: GeneratedWorldTile) = withContext(Dispatchers.IO) {
        synchronized(locks.getOrPut(tile.tileKey) { Any() }) {
            val target = fileFor(tile.tileKey)
            val temp = File(target.parentFile, target.name + ".tmp")
            try {
                DataOutputStream(BufferedOutputStream(FileOutputStream(temp))).use { out ->
                    out.writeInt(MAGIC); out.writeInt(tile.generatorVersion); out.writeUTF(tile.tileKey)
                    out.writeInt(tile.meshes.size)
                    tile.meshes.forEach { mesh ->
                        out.writeInt(mesh.positions.size); mesh.positions.forEach(out::writeFloat)
                        out.writeInt(mesh.normals.size); mesh.normals.forEach(out::writeFloat)
                        out.writeInt(mesh.indices.size); mesh.indices.forEach(out::writeInt)
                        out.writeInt(mesh.materialIds.size); mesh.materialIds.forEach(out::writeInt)
                    }
                    out.flush()
                }
                if (!temp.renameTo(target)) {
                    target.delete()
                    check(temp.renameTo(target)) { "Unable to commit world tile cache" }
                }
            } finally { temp.delete() }
        }
    }

    suspend fun getOrGenerate(tileKey: String, features: List<WorldFeature>, profile: WorldDeviceProfile): GeneratedWorldTile {
        read(tileKey)?.let { return it }
        val generated = withContext(Dispatchers.Default) {
            if (Thread.currentThread().isInterrupted) throw CancellationException()
            ProceduralWorldBuilder.build(tileKey, features, min(profile.maxVerticesPerTile, WorldConfig.MAX_VERTICES_PER_TILE))
        }
        write(generated)
        return generated
    }

    fun clear() { root.listFiles()?.forEach { it.delete() } }
    private fun fileFor(key: String): File = File(root, sha256(key) + ".wmesh")
    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    companion object { private const val MAGIC = 0x41545731 }
}
