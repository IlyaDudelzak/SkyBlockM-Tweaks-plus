package despairscent.skyblockm.tweaks.features.itemdisplay;

import net.minecraft.client.render.model.BakedQuad;
import org.joml.Matrix4f;
//? if >=1.21.11 {
import org.joml.Vector3fc;
//?}

/**
 * Compact flat-array pre-transformed quad storage computed off-thread.
 * Eliminates millions of per-quad heap objects on 80k+ entity islands and allows
 * BarrierBakedModel to emit quads with zero allocations and zero matrix math.
 */
public final class PreBakedQuad {
    public static final byte LAYER_CUTOUT = 0;
    public static final byte LAYER_TRANSLUCENT = 1;
    public static final byte LAYER_SOLID = 2;

    public static final byte FLAG_LAYER_MASK = 0x03;
    public static final byte FLAG_FLIP_WINDING = 0x04;
    public static final byte FLAG_HAS_NORMAL = 0x08;

    public static final int FLOATS_PER_QUAD = 15; // 4 * (x, y, z) + (nx, ny, nz)

    private PreBakedQuad() {}

    /**
     * Flat primitive storage for all pre-baked quads of one BakedEntityInfo.
     * Uses only 3-4 arrays per entity instead of dozens of per-quad objects.
     */
    public static final class PackedQuads {
        public final int count;
        public final BakedQuad[] sourceQuads;
        public final float[] coords;
        public final int[] tintColors; // nullable when no quad in entity has a tint
        public final byte[] flags;

        public PackedQuads(int count, BakedQuad[] sourceQuads, float[] coords, int[] tintColors, byte[] flags) {
            this.count = count;
            this.sourceQuads = sourceQuads;
            this.coords = coords;
            this.tintColors = tintColors;
            this.flags = flags;
        }
    }

    public static final class Builder {
        private BakedQuad[] sourceQuads;
        private float[] coords;
        private int[] tintColors;
        private byte[] flags;
        private int count = 0;

        public Builder(int initialCapacity) {
            int cap = Math.max(1, initialCapacity);
            this.sourceQuads = new BakedQuad[cap];
            this.coords = new float[cap * FLOATS_PER_QUAD];
            this.flags = new byte[cap];
        }

        public void addQuad(BakedQuad quad, Matrix4f matrix, boolean flipWinding, byte layerId, int tintColor) {
            addQuad(quad, matrix, flipWinding, layerId, tintColor, 0.0f);
        }

        public void addQuad(BakedQuad quad, Matrix4f matrix, boolean flipWinding, byte layerId, int tintColor, float normalOffset) {
            if (quad == null || matrix == null) return;

            float sx0, sy0, sz0;
            float sx1, sy1, sz1;
            float sx2, sy2, sz2;
            float sx3, sy3, sz3;

            //? if >=1.21.11 {
            Vector3fc vp0 = quad.getPosition(0);
            Vector3fc vp1 = quad.getPosition(1);
            Vector3fc vp2 = quad.getPosition(2);
            Vector3fc vp3 = quad.getPosition(3);
            sx0 = vp0.x(); sy0 = vp0.y(); sz0 = vp0.z();
            sx1 = vp1.x(); sy1 = vp1.y(); sz1 = vp1.z();
            sx2 = vp2.x(); sy2 = vp2.y(); sz2 = vp2.z();
            sx3 = vp3.x(); sy3 = vp3.y(); sz3 = vp3.z();
            //?} elif =1.21.8 {
            /*int[] vd = quad.vertexData();
            if (vd == null || vd.length < 32) return;
            sx0 = Float.intBitsToFloat(vd[0]);  sy0 = Float.intBitsToFloat(vd[1]);  sz0 = Float.intBitsToFloat(vd[2]);
            sx1 = Float.intBitsToFloat(vd[8]);  sy1 = Float.intBitsToFloat(vd[9]);  sz1 = Float.intBitsToFloat(vd[10]);
            sx2 = Float.intBitsToFloat(vd[16]); sy2 = Float.intBitsToFloat(vd[17]); sz2 = Float.intBitsToFloat(vd[18]);
            sx3 = Float.intBitsToFloat(vd[24]); sy3 = Float.intBitsToFloat(vd[25]); sz3 = Float.intBitsToFloat(vd[26]);
            *///?} else {
            /*int[] vd = quad.getVertexData();
            if (vd == null || vd.length < 32) return;
            sx0 = Float.intBitsToFloat(vd[0]);  sy0 = Float.intBitsToFloat(vd[1]);  sz0 = Float.intBitsToFloat(vd[2]);
            sx1 = Float.intBitsToFloat(vd[8]);  sy1 = Float.intBitsToFloat(vd[9]);  sz1 = Float.intBitsToFloat(vd[10]);
            sx2 = Float.intBitsToFloat(vd[16]); sy2 = Float.intBitsToFloat(vd[17]); sz2 = Float.intBitsToFloat(vd[18]);
            sx3 = Float.intBitsToFloat(vd[24]); sy3 = Float.intBitsToFloat(vd[25]); sz3 = Float.intBitsToFloat(vd[26]);
            *///?}

            float m00 = matrix.m00(), m10 = matrix.m10(), m20 = matrix.m20(), m30 = matrix.m30();
            float m01 = matrix.m01(), m11 = matrix.m11(), m21 = matrix.m21(), m31 = matrix.m31();
            float m02 = matrix.m02(), m12 = matrix.m12(), m22 = matrix.m22(), m32 = matrix.m32();

            float tx0 = m00 * sx0 + m10 * sy0 + m20 * sz0 + m30;
            float ty0 = m01 * sx0 + m11 * sy0 + m21 * sz0 + m31;
            float tz0 = m02 * sx0 + m12 * sy0 + m22 * sz0 + m32;

            float tx1 = m00 * sx1 + m10 * sy1 + m20 * sz1 + m30;
            float ty1 = m01 * sx1 + m11 * sy1 + m21 * sz1 + m31;
            float tz1 = m02 * sx1 + m12 * sy1 + m22 * sz1 + m32;

            float tx2 = m00 * sx2 + m10 * sy2 + m20 * sz2 + m30;
            float ty2 = m01 * sx2 + m11 * sy2 + m21 * sz2 + m31;
            float tz2 = m02 * sx2 + m12 * sy2 + m22 * sz2 + m32;

            float tx3 = m00 * sx3 + m10 * sy3 + m20 * sz3 + m30;
            float ty3 = m01 * sx3 + m11 * sy3 + m21 * sz3 + m31;
            float tz3 = m02 * sx3 + m12 * sy3 + m22 * sz3 + m32;

            if (flipWinding) {
                float tmpX = tx1, tmpY = ty1, tmpZ = tz1;
                tx1 = tx3; ty1 = ty3; tz1 = tz3;
                tx3 = tmpX; ty3 = tmpY; tz3 = tmpZ;
            }

            float v0x = tx2 - tx0, v0y = ty2 - ty0, v0z = tz2 - tz0;
            float v1x = tx3 - tx1, v1y = ty3 - ty1, v1z = tz3 - tz1;

            float nx = v0y * v1z - v0z * v1y;
            float ny = v0z * v1x - v0x * v1z;
            float nz = v0x * v1y - v0y * v1x;

            float lenSq = nx * nx + ny * ny + nz * nz;
            boolean hasNormal = false;
            if (Float.isFinite(lenSq) && lenSq > 1e-6f) {
                float invLen = (float) (1.0 / Math.sqrt(lenSq));
                nx *= invLen;
                ny *= invLen;
                nz *= invLen;
                if (Float.isFinite(nx) && Float.isFinite(ny) && Float.isFinite(nz)) {
                    hasNormal = true;
                }
            }

            if (normalOffset != 0.0f && hasNormal) {
                float ox = nx * normalOffset;
                float oy = ny * normalOffset;
                float oz = nz * normalOffset;
                tx0 += ox; ty0 += oy; tz0 += oz;
                tx1 += ox; ty1 += oy; tz1 += oz;
                tx2 += ox; ty2 += oy; tz2 += oz;
                tx3 += ox; ty3 += oy; tz3 += oz;
            }

            int finalTint = tintColor;
            if (finalTint != -1 && (finalTint & 0xFF000000) == 0) {
                finalTint |= 0xFF000000;
            }

            ensureCapacity(count + 1);
            int idx = count++;
            sourceQuads[idx] = quad;

            int base = idx * FLOATS_PER_QUAD;
            coords[base]      = tx0; coords[base + 1]  = ty0; coords[base + 2]  = tz0;
            coords[base + 3]  = tx1; coords[base + 4]  = ty1; coords[base + 5]  = tz1;
            coords[base + 6]  = tx2; coords[base + 7]  = ty2; coords[base + 8]  = tz2;
            coords[base + 9]  = tx3; coords[base + 10] = ty3; coords[base + 11] = tz3;
            coords[base + 12] = nx;  coords[base + 13] = ny;  coords[base + 14] = nz;

            byte f = (byte) (layerId & FLAG_LAYER_MASK);
            if (flipWinding) f |= FLAG_FLIP_WINDING;
            if (hasNormal) f |= FLAG_HAS_NORMAL;
            flags[idx] = f;

            if (finalTint != -1) {
                if (tintColors == null) {
                    tintColors = new int[sourceQuads.length];
                    java.util.Arrays.fill(tintColors, -1);
                }
                tintColors[idx] = finalTint;
            } else if (tintColors != null) {
                tintColors[idx] = -1;
            }
        }

        private void ensureCapacity(int needed) {
            if (needed <= sourceQuads.length) return;
            int newCap = Math.max(needed, sourceQuads.length + (sourceQuads.length >> 1) + 4);
            sourceQuads = java.util.Arrays.copyOf(sourceQuads, newCap);
            coords = java.util.Arrays.copyOf(coords, newCap * FLOATS_PER_QUAD);
            flags = java.util.Arrays.copyOf(flags, newCap);
            if (tintColors != null) {
                int oldLen = tintColors.length;
                tintColors = java.util.Arrays.copyOf(tintColors, newCap);
                java.util.Arrays.fill(tintColors, oldLen, newCap, -1);
            }
        }

        public PackedQuads build() {
            if (count == 0) return null;
            BakedQuad[] q = (count == sourceQuads.length) ? sourceQuads : java.util.Arrays.copyOf(sourceQuads, count);
            float[] c = (count * FLOATS_PER_QUAD == coords.length) ? coords : java.util.Arrays.copyOf(coords, count * FLOATS_PER_QUAD);
            byte[] f = (count == flags.length) ? flags : java.util.Arrays.copyOf(flags, count);
            int[] t = null;
            if (tintColors != null) {
                t = (count == tintColors.length) ? tintColors : java.util.Arrays.copyOf(tintColors, count);
            }
            return new PackedQuads(count, q, c, t, f);
        }
    }
}
