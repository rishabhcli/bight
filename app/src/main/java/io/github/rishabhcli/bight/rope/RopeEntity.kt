package io.github.rishabhcli.bight.rope

import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshIndexSizeType
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.MeshVertexAttribute
import com.pico.spatial.core.ecs.resource.MeshVertexAttributeType
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.PrimitiveType
import com.pico.spatial.core.ecs.resource.RawMesh
import com.pico.spatial.core.ecs.resource.RawMeshDescriptorBuilder
import com.pico.spatial.core.ecs.resource.RawMeshStreamAttribute
import com.pico.spatial.core.ecs.resource.RawMeshStreamLayout
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3

/** One rope on screen. The mesh is created once and its vertices are rewritten whenever the rope moves. */
class Rope(rows: Int, radius: Float, first: FloatArray, color: Color4, guide: Boolean = false) {
    private val tube = Tube(rows, radius = radius)
    private val mesh: MeshResource = create(first)
    val entity = ModelEntity(
        mesh,
        if (guide) UnlitMaterial.create(BlendingMode.TRANSPARENT).apply { setBaseColor(color) }
        else PhysicallyBasedMaterial.create().apply { setBaseColor(color); setRoughness(0.75f); setMetallic(0f) },
    )

    fun update(line: FloatArray) = mesh.updateRawMeshVertexBuffer(0) { tube.write(line, it) }

    private fun create(first: FloatArray): MeshResource {
        val descriptor = RawMeshDescriptorBuilder().use { b ->
            b.streamLayout(RawMeshStreamLayout(bufferSlot = 0, stride = Tube.STRIDE))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.POSITION, MeshVertexAttributeType.FLOAT3))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.NORMAL, MeshVertexAttributeType.FLOAT3, recordByteOffset = 12))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.TANGENT, MeshVertexAttributeType.FLOAT4, recordByteOffset = 24))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.UV0, MeshVertexAttributeType.FLOAT2, recordByteOffset = 40))
                .streamAttribute(RawMeshStreamAttribute(MeshVertexAttribute.COLOR, MeshVertexAttributeType.FLOAT4, recordByteOffset = 48))
                .vertexCount(tube.vertexCount)
                .indexCount(tube.indexCount)
                .indexType(MeshIndexSizeType.UNSIGNED_SHORT)
                .isDynamic(true)
                .boundingBox(BoundingBox(center = Vector3.ZERO, halfExtent = Vector3(1f, 1.6f, 1f)))
                .addSubMesh(0, tube.indexCount, 0, "rope", PrimitiveType.TRIANGLES)
                .build()
        }
        return descriptor.use { d ->
            RawMesh.create(d).use { raw ->
                check(raw.populateVertexBuffer(0) { tube.write(first, it) })
                check(raw.populateIndicesBuffer(tube::writeIndices))
                MeshResource.createWithRawMesh(raw, "rope")
            }
        }
    }
}
