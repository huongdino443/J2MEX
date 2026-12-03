package javax.microedition.m3g;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Bounded per-mesh diagnostics, enabled only with the runtime render profile. */
final class M3GRenderDiagnostic {
    private static final int MAX_EVENTS = 512;
    private static final Set<String> EVENTS = new HashSet<String>();
    private static final Map<String, Boolean> DIRECT_CULL_STATES =
            new HashMap<String, Boolean>();
    private static final Map<Image2D, String> PARTIAL_ALPHA =
            new IdentityHashMap<Image2D, String>();
    private static final Map<String, float[]> LAST_MESH_TRANSFORMS =
            new HashMap<String, float[]>();
    private static final Map<String, Long> LAST_MESH_TRANSFORM_LOGS =
            new HashMap<String, Long>();
    private static int eventCount;
    private static int directCullTransitions;
    private static int meshTransformEvents;

    private M3GRenderDiagnostic() { }

    static void mesh(Mesh mesh, int submesh, float parentAlpha, float nodeAlpha,
            float effectiveAlpha, Transform modelTransform, Transform cameraTransform,
            String route) {
        if (!enabled()) return;
        String id = Integer.toHexString(System.identityHashCode(mesh));
        String key = "mesh:" + id + ":" + submesh;
        boolean firstRender = claim(key);
        traceMeshTransform(id,submesh,mesh.getVertexBuffer(),modelTransform,cameraTransform);
        if (!firstRender) return;

        VertexBuffer vertices = mesh.getVertexBuffer();
        VertexArray colors = vertices == null ? null : vertices.getColors();
        String vertexAlpha = vertexAlphaRange(colors);
        IndexBuffer indices = mesh.getIndexBuffer(submesh);
        Appearance appearance = mesh.getAppearance(submesh);
        CompositingMode mode = appearance == null ? null : appearance.getCompositingMode();
        Material material = appearance == null ? null : appearance.getMaterial();
        int diffuseAlpha = material == null
                ? -1 : (material.getColor(Material.DIFFUSE) >>> 24) & 255;
        String modelPosition = transformPosition(modelTransform);
        String cameraPosition = transformPosition(cameraTransform);

        System.out.println(String.format(Locale.US,
                "[m3g-mesh] id=%s class=%s submesh=%d vertices=%d indices=%d "
                        + "defaultColor=0x%08x "
                        + "modelPosition=%s cameraPosition=%s "
                        + "parentAlpha=%.4f localAlpha=%.4f effectiveAlpha=%.4f "
                        + "route=%s blend=%s alphaThreshold=%.4f depthTest=%s "
                        + "depthWrite=%s depthOffset=(%.4f,%.4f) "
                        + "alphaWrite=%s colorWrite=%s "
                        + "materialDiffuseAlpha=%d vertexColorComponents=%d "
                        + "vertexAlpha=%s textures=%s",
                id, mesh.getClass().getSimpleName(), submesh,
                vertices == null ? 0 : vertices.getVertexCount(),
                indices == null ? 0 : indices.getIndexCount(),
                vertices == null ? 0xffffffff : vertices.getDefaultColor(),
                modelPosition,cameraPosition,
                parentAlpha, mesh.getAlphaFactor(), effectiveAlpha, route,
                mode == null ? "default" : Integer.toString(mode.getBlending()),
                mode == null ? 0f : mode.getAlphaThreshold(),
                mode == null || mode.isDepthTestEnabled(),
                mode == null || mode.isDepthWriteEnabled(),
                mode == null ? 0f : mode.getDepthOffsetFactor(),
                mode == null ? 0f : mode.getDepthOffsetUnits(),
                mode == null || mode.isAlphaWriteEnabled(),
                mode == null || mode.isColorWriteEnabled(), diffuseAlpha,
                colors == null ? 0 : colors.getComponentCount(), vertexAlpha,
                textureSummary(appearance)));
    }

    static void cull(Mesh mesh, int submesh, boolean culled) {
        if (!enabled()) return;
        String id = Integer.toHexString(System.identityHashCode(mesh));
        if (!claim("cull:" + id + ":" + submesh)) return;
        System.out.println("[m3g-mesh-cull] id=" + id + " submesh=" + submesh
                + " culled=" + culled);
    }

    static void directDraw(VertexBuffer vertices, IndexBuffer indices,
            Appearance appearance, Transform transform, boolean culled, String route) {
        if (!enabled() || vertices == null) return;
        String vertexId = Integer.toHexString(System.identityHashCode(vertices));
        String indexId = indices == null ? "none"
                : Integer.toHexString(System.identityHashCode(indices));
        String appearanceId = appearance == null ? "none"
                : Integer.toHexString(System.identityHashCode(appearance));
        String key = "direct:" + vertexId + ":" + indexId + ":" + appearanceId;
        boolean first = false;
        boolean transition = false;
        boolean previousCull = false;
        synchronized (M3GRenderDiagnostic.class) {
            Boolean previous = DIRECT_CULL_STATES.get(key);
            if (previous == null && !EVENTS.contains(key) && eventCount < MAX_EVENTS) {
                EVENTS.add(key);
                eventCount++;
                DIRECT_CULL_STATES.put(key, Boolean.valueOf(culled));
                first = true;
            } else if (previous != null) {
                previousCull = previous.booleanValue();
                if (previousCull != culled && directCullTransitions < 128
                        && eventCount < MAX_EVENTS) {
                    DIRECT_CULL_STATES.put(key, Boolean.valueOf(culled));
                    directCullTransitions++;
                    eventCount++;
                    transition = true;
                }
            }
        }
        if (!first && !transition) return;

        String matrixHash = transformHash(transform);
        if (transition) {
            System.out.println("[m3g-direct-cull] vertexBuffer=" + vertexId
                    + " indexBuffer=" + indexId + " appearance=" + appearanceId
                    + " previousCulled=" + previousCull + " culled=" + culled
                    + " transformHash=" + matrixHash);
            return;
        }

        VertexArray colors = vertices.getColors();
        CompositingMode mode = appearance == null ? null : appearance.getCompositingMode();
        Material material = appearance == null ? null : appearance.getMaterial();
        PolygonMode polygon = appearance == null ? null : appearance.getPolygonMode();
        int diffuseAlpha = material == null
                ? -1 : (material.getColor(Material.DIFFUSE) >>> 24) & 255;
        System.out.println(String.format(Locale.US,
                "[m3g-direct] vertexBuffer=%s indexBuffer=%s appearance=%s "
                        + "vertices=%d indices=%d defaultColor=0x%08x "
                        + "transformHash=%s culled=%s route=%s "
                        + "blend=%s alphaThreshold=%.4f depthTest=%s depthWrite=%s "
                        + "depthOffset=(%.4f,%.4f) alphaWrite=%s colorWrite=%s "
                        + "polygonCulling=%s polygonWinding=%s "
                        + "materialDiffuseAlpha=%d "
                        + "vertexColorComponents=%d vertexAlpha=%s textures=%s",
                vertexId, indexId, appearanceId, vertices.getVertexCount(),
                indices == null ? 0 : indices.getIndexCount(), vertices.getDefaultColor(),
                matrixHash, culled, route,
                mode == null ? "default" : Integer.toString(mode.getBlending()),
                mode == null ? 0f : mode.getAlphaThreshold(),
                mode == null || mode.isDepthTestEnabled(),
                mode == null || mode.isDepthWriteEnabled(),
                mode == null ? 0f : mode.getDepthOffsetFactor(),
                mode == null ? 0f : mode.getDepthOffsetUnits(),
                mode == null || mode.isAlphaWriteEnabled(),
                mode == null || mode.isColorWriteEnabled(),
                polygon == null ? "default" : Integer.toString(polygon.getCulling()),
                polygon == null ? "default" : Integer.toString(polygon.getWinding()),
                diffuseAlpha, colors == null ? 0 : colors.getComponentCount(),
                vertexAlphaRange(colors), textureSummary(appearance)));
    }

    private static boolean enabled() {
        return Boolean.getBoolean("j2mex.render.profile");
    }

    private static String transformHash(Transform transform) {
        if (transform == null) return "identity";
        float[] matrix = new float[16];
        transform.getColumnMajor(matrix);
        int hash = 1;
        for (float value : matrix) hash = 31 * hash + Float.floatToIntBits(value);
        return Integer.toHexString(hash);
    }

    private static String transformPosition(Transform transform) {
        if (transform == null) return "identity";
        float[] matrix = new float[16];
        transform.getColumnMajor(matrix);
        return String.format(Locale.US, "(%.3f,%.3f,%.3f)",
                matrix[12], matrix[13], matrix[14]);
    }

    private static synchronized void traceMeshTransform(String id,int submesh,
            VertexBuffer vertices,Transform modelTransform,Transform cameraTransform) {
        if (vertices==null||vertices.getVertexCount()!=82||meshTransformEvents>=96
                ||eventCount>=MAX_EVENTS) return;
        String key=id+":"+submesh;
        float[] current=positionPair(modelTransform,cameraTransform);
        float[] previous=LAST_MESH_TRANSFORMS.get(key);
        if (previous==null) {
            LAST_MESH_TRANSFORMS.put(key,current);
            return;
        }
        float modelDelta=distance(previous,0,current,0);
        float cameraDelta=distance(previous,3,current,3);
        long now=System.currentTimeMillis();
        Long lastLog=LAST_MESH_TRANSFORM_LOGS.get(key);
        if (Math.max(modelDelta,cameraDelta)<0.75f
                ||(lastLog!=null&&now-lastLog.longValue()<1000L)) return;
        LAST_MESH_TRANSFORMS.put(key,current);
        LAST_MESH_TRANSFORM_LOGS.put(key,Long.valueOf(now));
        meshTransformEvents++;
        eventCount++;
        System.out.println(String.format(Locale.US,
                "[m3g-mesh-transform] id=%s submesh=%d vertices=82 "
                        + "modelPosition=(%.3f,%.3f,%.3f) modelDelta=%.3f "
                        + "cameraPosition=(%.3f,%.3f,%.3f) cameraDelta=%.3f",
                id,submesh,current[0],current[1],current[2],modelDelta,
                current[3],current[4],current[5],cameraDelta));
    }

    private static float[] positionPair(Transform modelTransform,Transform cameraTransform) {
        float[] values=new float[6];
        fillPosition(values,0,modelTransform);
        fillPosition(values,3,cameraTransform);
        return values;
    }

    private static void fillPosition(float[] values,int offset,Transform transform) {
        if (transform==null) return;
        float[] matrix=new float[16];
        transform.getColumnMajor(matrix);
        values[offset]=matrix[12];
        values[offset+1]=matrix[13];
        values[offset+2]=matrix[14];
    }

    private static float distance(float[] first,int firstOffset,float[] second,int secondOffset) {
        float x=second[firstOffset]-first[firstOffset];
        float y=second[firstOffset+1]-first[firstOffset+1];
        float z=second[firstOffset+2]-first[firstOffset+2];
        return (float)Math.sqrt(x*x+y*y+z*z);
    }

    private static synchronized boolean claim(String key) {
        if (eventCount >= MAX_EVENTS || !EVENTS.add(key)) return false;
        eventCount++;
        return true;
    }

    private static String vertexAlphaRange(VertexArray colors) {
        if (colors == null || colors.getComponentCount() < 4) return "opaque";
        int minimum = 255;
        int maximum = 0;
        for (int vertex = 0; vertex < colors.getVertexCount(); vertex++) {
            int alpha = (int)colors.unsignedComponent(vertex, 3);
            minimum = Math.min(minimum, alpha);
            maximum = Math.max(maximum, alpha);
        }
        return minimum + ".." + maximum;
    }

    private static String textureSummary(Appearance appearance) {
        if (appearance == null) return "none";
        StringBuilder result = new StringBuilder();
        for (int unit = 0; unit < 8; unit++) {
            Texture2D texture = appearance.getTexture(unit);
            if (texture == null) continue;
            Image2D image = texture.getImage();
            if (result.length() > 0) result.append(',');
            result.append(unit).append(':')
                    .append(imageFormat(image.getFormat())).append('@')
                    .append(image.getWidth()).append('x').append(image.getHeight())
                    .append("/partialAlpha=").append(alphaSummary(image))
                    .append("/func=").append(texture.getBlending());
        }
        return result.length() == 0 ? "none" : result.toString();
    }

    private static String imageFormat(int format) {
        switch (format) {
            case Image2D.ALPHA: return "A";
            case Image2D.LUMINANCE: return "L";
            case Image2D.LUMINANCE_ALPHA: return "LA";
            case Image2D.RGB: return "RGB";
            case Image2D.RGBA: return "RGBA";
            default: return Integer.toString(format);
        }
    }

    private static String alphaSummary(Image2D image) {
        int format = image.getFormat();
        if (format == Image2D.RGB || format == Image2D.LUMINANCE) return "false";
        if (image.isMutable()) return "unknown-mutable";
        synchronized (PARTIAL_ALPHA) {
            String cached = PARTIAL_ALPHA.get(image);
            if (cached != null) return cached;
        }
        int[] pixels = image.pixels();
        if (pixels == null) return "unknown";
        boolean partial = false;
        for (int pixel : pixels) {
            if (((pixel >>> 24) & 255) < 255) {
                partial = true;
                break;
            }
        }
        String result = Boolean.toString(partial);
        synchronized (PARTIAL_ALPHA) {
            if (PARTIAL_ALPHA.size() < 128) {
                PARTIAL_ALPHA.put(image, result);
            }
        }
        return result;
    }
}
