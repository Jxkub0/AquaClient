/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aqua.n55.character.sdf.Shape;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class GlbCharacter implements CharacterDesign {
    private static final long MAX_FILE = 268435456L;
    private static final int MAX_TEXTURE = 2048;
    private static final float HEIGHT = 32.0F;
    private static final int TRIANGLES = 4;
    private final Path file;
    private final String name;
    private volatile String note;

    public GlbCharacter(Path file, String name) {
        this.file = file;
        this.name = name;
    }

    @Override
    public String name() {
        return this.name;
    }

    @Override
    public boolean usesDetail() {
        return false;
    }

    public String note() {
        return this.note;
    }

    @Override
    public CharacterModel bake(CharacterDesign.Detail detail) throws IOException {
        if (Files.size(this.file) > 268435456L) {
            throw new IOException("the file is larger than 256 MB");
        }

        GlbCharacter.Gltf gltf = GlbCharacter.Gltf.read(Files.readAllBytes(this.file));
        return new GlbCharacter.Builder(gltf).build();
    }

    static BodyPart classify(String raw, float x) {
        String n = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (n.isEmpty()) {
            return null;
        } else if (has(n, "armature", "spine", "chest", "pelvis", "hips", "root", "torso", "belly", "waist", "body")) {
            return BodyPart.BODY;
        } else {
            Boolean left = leftSide(raw);
            boolean isLeft = left != null ? left : x > 0.0F;
            if (has(n, "shoulder", "clavicle", "collar", "arm", "elbow", "hand", "wrist", "finger", "thumb", "index", "middle", "ring", "pinky", "palm")) {
                return isLeft ? BodyPart.LEFT_ARM : BodyPart.RIGHT_ARM;
            } else if (has(n, "thigh", "upleg", "leg", "knee", "calf", "shin", "foot", "toe", "ankle", "heel")) {
                return isLeft ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
            } else {
                return has(n, "head", "neck", "jaw", "eye", "hair", "ear", "skull", "face", "brow", "tongue", "teeth", "nose", "mouth", "cheek", "lip")
                    ? BodyPart.HEAD
                    : null;
            }
        }
    }

    private static Boolean leftSide(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("left")) {
            return true;
        }

        if (lower.contains("right")) {
            return false;
        }

        String[] var2 = lower.split("[^a-z]+");
        int var3 = var2.length;
        int var4 = 0;

        while (var4 < var3) {
            String token = var2[var4];
            if (!token.equals("l") && !token.equals("lf") && !token.equals("lft")) {
                if (!token.equals("r") && !token.equals("rt") && !token.equals("rgt")) {
                    var4++;
                    continue;
                }

                return false;
            }

            return true;
        }

        if (raw.length() > 1 && Character.isUpperCase(raw.charAt(1))) {
            if (raw.charAt(0) == 'L') {
                return true;
            }

            if (raw.charAt(0) == 'R') {
                return false;
            }
        }

        return null;
    }

    private static boolean has(String name, String... words) {
        for (String word : words) {
            if (name.contains(word)) {
                return true;
            }
        }

        return false;
    }

    private static void addScaled(Matrix4f into, Matrix4f m, float w) {
        into.m00(into.m00() + m.m00() * w)
            .m01(into.m01() + m.m01() * w)
            .m02(into.m02() + m.m02() * w)
            .m03(into.m03() + m.m03() * w)
            .m10(into.m10() + m.m10() * w)
            .m11(into.m11() + m.m11() * w)
            .m12(into.m12() + m.m12() * w)
            .m13(into.m13() + m.m13() * w)
            .m20(into.m20() + m.m20() * w)
            .m21(into.m21() + m.m21() * w)
            .m22(into.m22() + m.m22() * w)
            .m23(into.m23() + m.m23() * w)
            .m30(into.m30() + m.m30() * w)
            .m31(into.m31() + m.m31() * w)
            .m32(into.m32() + m.m32() * w)
            .m33(into.m33() + m.m33() * w);
    }

    private static int argb(float r, float g, float b, float a) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24
            | Math.round(Math.max(0.0F, Math.min(1.0F, r)) * 255.0F) << 16
            | Math.round(Math.max(0.0F, Math.min(1.0F, g)) * 255.0F) << 8
            | Math.round(Math.max(0.0F, Math.min(1.0F, b)) * 255.0F);
    }

    private static int multiply(int a, int b) {
        int r = (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255;
        int g = (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255;
        int bl = (a & 0xFF) * (b & 0xFF) / 255;
        return a & 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private final class Builder {
        private final GlbCharacter.Gltf gltf;
        private final int nodeCount;
        private final Matrix4f[] world;
        private final int[] parent;
        private final List<List<Integer>> children = new ArrayList<>();
        private final String[] names;
        private final BodyPart[] partOf;
        private final boolean[] named;
        private final Map<Integer, CharacterTexture> textures = new HashMap<>();
        private final Map<BodyPart, Map<CharacterTexture, GlbCharacter.Soup>> soups = new EnumMap<>(BodyPart.class);
        private float minX = Float.MAX_VALUE;
        private float minY = Float.MAX_VALUE;
        private float minZ = Float.MAX_VALUE;
        private float maxX = -Float.MAX_VALUE;
        private float maxY = -Float.MAX_VALUE;
        private float maxZ = -Float.MAX_VALUE;

        Builder(GlbCharacter.Gltf gltf) {
            this.gltf = gltf;
            JsonArray nodes = gltf.array("nodes");
            this.nodeCount = nodes.size();
            this.world = new Matrix4f[this.nodeCount];
            this.parent = new int[this.nodeCount];
            this.names = new String[this.nodeCount];
            this.partOf = new BodyPart[this.nodeCount];
            this.named = new boolean[this.nodeCount];
            Arrays.fill(this.parent, -1);

            for (int i = 0; i < this.nodeCount; i++) {
                this.children.add(new ArrayList<>());
                JsonObject node = nodes.get(i).getAsJsonObject();
                this.names[i] = node.has("name") ? node.get("name").getAsString() : "";
            }

            for (int i = 0; i < this.nodeCount; i++) {
                JsonObject node = nodes.get(i).getAsJsonObject();
                if (node.has("children")) {
                    for (JsonElement child : node.getAsJsonArray("children")) {
                        this.parent[child.getAsInt()] = i;
                        this.children.get(i).add(child.getAsInt());
                    }
                }
            }

            for (int i = 0; i < this.nodeCount; i++) {
                if (this.parent[i] < 0) {
                    this.place(i, new Matrix4f());
                }
            }
        }

        private void place(int node, Matrix4f parentWorld) {
            this.world[node] = new Matrix4f(parentWorld).mul(this.local(this.gltf.array("nodes").get(node).getAsJsonObject()));

            for (int child : this.children.get(node)) {
                this.place(child, this.world[node]);
            }
        }

        private Matrix4f local(JsonObject node) {
            if (!node.has("matrix")) {
                Matrix4f m = new Matrix4f();
                if (node.has("translation")) {
                    JsonArray t = node.getAsJsonArray("translation");
                    m.translate(t.get(0).getAsFloat(), t.get(1).getAsFloat(), t.get(2).getAsFloat());
                }

                if (node.has("rotation")) {
                    JsonArray r = node.getAsJsonArray("rotation");
                    m.rotate(new Quaternionf(r.get(0).getAsFloat(), r.get(1).getAsFloat(), r.get(2).getAsFloat(), r.get(3).getAsFloat()));
                }

                if (node.has("scale")) {
                    JsonArray s = node.getAsJsonArray("scale");
                    m.scale(s.get(0).getAsFloat(), s.get(1).getAsFloat(), s.get(2).getAsFloat());
                }

                return m;
            } else {
                float[] m = new float[16];
                JsonArray a = node.getAsJsonArray("matrix");

                for (int i = 0; i < 16; i++) {
                    m[i] = a.get(i).getAsFloat();
                }

                return new Matrix4f().set(m);
            }
        }

        CharacterModel build() throws IOException {
            this.classifyNodes();
            this.hangArms();
            JsonArray nodes = this.gltf.array("nodes");

            for (int i = 0; i < this.nodeCount; i++) {
                JsonObject node = nodes.get(i).getAsJsonObject();
                if (node.has("mesh")) {
                    this.addMesh(i, node);
                }
            }

            if (this.minX > this.maxX) {
                throw new IOException("the file has no triangles");
            }

            GlbCharacter.this.note = this.describeMissing();
            return this.finish();
        }

        private void classifyNodes() {
            for (int i = 0; i < this.nodeCount; i++) {
                BodyPart part = GlbCharacter.classify(this.names[i], this.world[i].getTranslation(new Vector3f()).x);
                if (part != null) {
                    this.partOf[i] = part;
                    this.named[i] = true;
                }
            }

            for (int i = 0; i < this.nodeCount; i++) {
                if (this.partOf[i] == null) {
                    int p = this.parent[i];

                    while (p >= 0 && this.partOf[p] == null) {
                        p = this.parent[p];
                    }

                    this.partOf[i] = p >= 0 ? this.partOf[p] : BodyPart.BODY;
                }
            }
        }

        private void hangArms() {
            for (BodyPart side : new BodyPart[]{BodyPart.RIGHT_ARM, BodyPart.LEFT_ARM}) {
                int upper = this.upperArm(side);
                if (upper >= 0 && !this.children.get(upper).isEmpty()) {
                    int next = -1;

                    for (int c : this.children.get(upper)) {
                        if (this.partOf[c] == side) {
                            next = c;
                        }
                    }

                    if (next >= 0) {
                        Vector3f shoulder = this.world[upper].getTranslation(new Vector3f());
                        Vector3f along = this.world[next].getTranslation(new Vector3f()).sub(shoulder);
                        if (!(along.lengthSquared() < 1.0E-8F)) {
                            float out = side == BodyPart.LEFT_ARM ? 0.12F : -0.12F;
                            Quaternionf turn = new Quaternionf().rotationTo(along.normalize(), new Vector3f(out, -1.0F, 0.0F).normalize());
                            Matrix4f about = new Matrix4f().translate(shoulder).rotate(turn).translate(-shoulder.x, -shoulder.y, -shoulder.z);
                            this.turnSubtree(upper, about);
                        }
                    }
                }
            }
        }

        private void turnSubtree(int node, Matrix4f about) {
            this.world[node] = new Matrix4f(about).mul(this.world[node]);

            for (int child : this.children.get(node)) {
                this.turnSubtree(child, about);
            }
        }

        private int upperArm(BodyPart side) {
            for (int i = 0; i < this.nodeCount; i++) {
                if (this.partOf[i] == side && this.named[i] && (this.parent[i] < 0 || this.partOf[this.parent[i]] != side)) {
                    String n = this.names[i].toLowerCase(Locale.ROOT);
                    if (n.contains("shoulder") || n.contains("clavicle") || n.contains("collar")) {
                        for (int c : this.children.get(i)) {
                            if (this.partOf[c] == side) {
                                return c;
                            }
                        }
                    }

                    return i;
                }
            }

            return -1;
        }

        private int topBone(BodyPart part) {
            if (part != BodyPart.RIGHT_ARM && part != BodyPart.LEFT_ARM) {
                for (int i = 0; i < this.nodeCount; i++) {
                    if (this.partOf[i] == part && this.named[i] && (this.parent[i] < 0 || this.partOf[this.parent[i]] != part)) {
                        return i;
                    }
                }

                return -1;
            } else {
                return this.upperArm(part);
            }
        }

        private void addMesh(int nodeIndex, JsonObject node) throws IOException {
            JsonObject mesh = this.gltf.array("meshes").get(node.get("mesh").getAsInt()).getAsJsonObject();
            int[] joints = null;
            Matrix4f[] jointMatrices = null;
            if (node.has("skin")) {
                JsonObject skin = this.gltf.array("skins").get(node.get("skin").getAsInt()).getAsJsonObject();
                JsonArray list = skin.getAsJsonArray("joints");
                joints = new int[list.size()];
                jointMatrices = new Matrix4f[list.size()];
                float[] inverse = skin.has("inverseBindMatrices") ? this.gltf.floats(skin.get("inverseBindMatrices").getAsInt()) : null;

                for (int j = 0; j < joints.length; j++) {
                    joints[j] = list.get(j).getAsInt();
                    Matrix4f bind = new Matrix4f();
                    if (inverse != null) {
                        bind.set(Arrays.copyOfRange(inverse, j * 16, j * 16 + 16));
                    }

                    jointMatrices[j] = new Matrix4f(this.world[joints[j]]).mul(bind);
                }
            }

            for (JsonElement p : mesh.getAsJsonArray("primitives")) {
                JsonObject prim = p.getAsJsonObject();
                if (!prim.has("mode") || prim.get("mode").getAsInt() == 4) {
                    this.addPrimitive(nodeIndex, prim, joints, jointMatrices);
                }
            }
        }

        private void addPrimitive(int nodeIndex, JsonObject prim, int[] joints, Matrix4f[] jointMatrices) throws IOException {
            JsonObject attrs = prim.getAsJsonObject("attributes");
            if (attrs.has("POSITION")) {
                float[] pos = this.gltf.floats(attrs.get("POSITION").getAsInt());
                int count = pos.length / 3;
                float[] normal = attrs.has("NORMAL") ? this.gltf.floats(attrs.get("NORMAL").getAsInt()) : null;
                float[] uv = attrs.has("TEXCOORD_0") ? this.gltf.floats(attrs.get("TEXCOORD_0").getAsInt()) : null;
                float[] color = null;
                int colorComps = 0;
                if (attrs.has("COLOR_0")) {
                    color = this.gltf.floats(attrs.get("COLOR_0").getAsInt());
                    colorComps = color.length / count;
                }

                boolean skinned = joints != null && attrs.has("JOINTS_0") && attrs.has("WEIGHTS_0");
                int[] jointIds = skinned ? this.gltf.ints(attrs.get("JOINTS_0").getAsInt()) : null;
                float[] weights = skinned ? this.gltf.floats(attrs.get("WEIGHTS_0").getAsInt()) : null;
                int[] indices = prim.has("indices") ? this.gltf.ints(prim.get("indices").getAsInt()) : null;
                int baseColor = -1;
                CharacterTexture texture = CharacterTexture.WHITE;
                boolean glow = false;
                if (prim.has("material")) {
                    JsonObject material = this.gltf.array("materials").get(prim.get("material").getAsInt()).getAsJsonObject();
                    if (material.has("pbrMetallicRoughness")) {
                        JsonObject pbr = material.getAsJsonObject("pbrMetallicRoughness");
                        if (pbr.has("baseColorFactor")) {
                            JsonArray f = pbr.getAsJsonArray("baseColorFactor");
                            baseColor = GlbCharacter.argb(f.get(0).getAsFloat(), f.get(1).getAsFloat(), f.get(2).getAsFloat(), 1.0F);
                        }

                        if (pbr.has("baseColorTexture") && uv != null) {
                            texture = this.texture(pbr.getAsJsonObject("baseColorTexture").get("index").getAsInt());
                        }
                    }

                    if (material.has("emissiveFactor")) {
                        JsonArray e = material.getAsJsonArray("emissiveFactor");
                        glow = e.get(0).getAsFloat() + e.get(1).getAsFloat() + e.get(2).getAsFloat() > 1.5F;
                    }
                }

                float[] placed = new float[count * 3];
                float[] normals = new float[count * 3];
                BodyPart[] vertexPart = new BodyPart[count];
                Vector4f v = new Vector4f();
                Vector3f n = new Vector3f();
                Matrix4f m = new Matrix4f();
                Matrix3f nm = new Matrix3f();

                for (int i = 0; i < count; i++) {
                    if (!skinned) {
                        m.set(this.world[nodeIndex]);
                        vertexPart[i] = this.partOf[nodeIndex];
                    } else {
                        m.zero();
                        float best = -1.0F;
                        int bestJoint = 0;

                        for (int k = 0; k < 4; k++) {
                            float w = weights[i * 4 + k];
                            if (!(w <= 0.0F)) {
                                int joint = Math.min(jointIds[i * 4 + k], joints.length - 1);
                                GlbCharacter.addScaled(m, jointMatrices[joint], w);
                                if (w > best) {
                                    best = w;
                                    bestJoint = joint;
                                }
                            }
                        }

                        if (best < 0.0F) {
                            m.set(this.world[nodeIndex]);
                        }

                        vertexPart[i] = this.partOf[joints[bestJoint]];
                    }

                    v.set(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2], 1.0F).mul(m);
                    placed[i * 3] = v.x;
                    placed[i * 3 + 1] = v.y;
                    placed[i * 3 + 2] = v.z;
                    this.minX = Math.min(this.minX, v.x);
                    this.minY = Math.min(this.minY, v.y);
                    this.minZ = Math.min(this.minZ, v.z);
                    this.maxX = Math.max(this.maxX, v.x);
                    this.maxY = Math.max(this.maxY, v.y);
                    this.maxZ = Math.max(this.maxZ, v.z);
                    if (normal != null) {
                        m.normal(nm);
                        n.set(normal[i * 3], normal[i * 3 + 1], normal[i * 3 + 2]).mul(nm).normalize();
                        normals[i * 3] = n.x;
                        normals[i * 3 + 1] = n.y;
                        normals[i * 3 + 2] = n.z;
                    } else {
                        normals[i * 3 + 1] = 1.0F;
                    }
                }

                int triangles = (indices != null ? indices.length : count) / 3;

                for (int t = 0; t < triangles; t++) {
                    int a = indices != null ? indices[t * 3] : t * 3;
                    int b = indices != null ? indices[t * 3 + 1] : t * 3 + 1;
                    int c = indices != null ? indices[t * 3 + 2] : t * 3 + 2;
                    BodyPart part = vertexPart[b] == vertexPart[c] ? vertexPart[b] : vertexPart[a];
                    GlbCharacter.Soup soup = this.soups.computeIfAbsent(part, k -> new HashMap<>()).computeIfAbsent(texture, k -> new GlbCharacter.Soup());

                    for (int corner : new int[]{a, b, c, c}) {
                        int col = baseColor;
                        if (color != null) {
                            float r = color[corner * colorComps];
                            float g = color[corner * colorComps + 1];
                            float bl = color[corner * colorComps + 2];
                            col = GlbCharacter.multiply(col, GlbCharacter.argb(r, g, bl, 1.0F));
                        }

                        if (glow) {
                            col = Shape.glow(col);
                        }

                        soup.add(placed, normals, corner, uv, col);
                    }
                }
            }
        }

        private CharacterTexture texture(int index) throws IOException {
            CharacterTexture cached = this.textures.get(index);
            if (cached != null) {
                return cached;
            }

            JsonObject tex = this.gltf.array("textures").get(index).getAsJsonObject();
            if (!tex.has("source")) {
                return CharacterTexture.WHITE;
            }

            JsonObject image = this.gltf.array("images").get(tex.get("source").getAsInt()).getAsJsonObject();
            if (!image.has("bufferView")) {
                return CharacterTexture.WHITE;
            }

            BufferedImage picture = ImageIO.read(new ByteArrayInputStream(this.gltf.bufferView(image.get("bufferView").getAsInt())));
            if (picture == null) {
                return CharacterTexture.WHITE;
            }

            int w = picture.getWidth();
            int h = picture.getHeight();
            int step = 1;

            while (w / step > 2048 || h / step > 2048) {
                step *= 2;
            }

            int tw = w / step;
            int th = h / step;
            int[] argb = new int[tw * th];

            for (int y = 0; y < th; y++) {
                for (int x = 0; x < tw; x++) {
                    argb[y * tw + x] = picture.getRGB(x * step, y * step);
                }
            }

            CharacterTexture result = new CharacterTexture(tw, th, argb);
            this.textures.put(index, result);
            return result;
        }

        private CharacterModel finish() {
            float scale = 32.0F / Math.max(1.0E-4F, this.maxY - this.minY);
            float centerX = (this.minX + this.maxX) / 2.0F;
            float centerZ = (this.minZ + this.maxZ) / 2.0F;
            Map<BodyPart, CharacterModel.Piece> pieces = new EnumMap<>(BodyPart.class);

            for (Entry<BodyPart, Map<CharacterTexture, GlbCharacter.Soup>> entry : this.soups.entrySet()) {
                BodyPart part = entry.getKey();
                float px = part.pivotX;
                float py = part.pivotY;
                float pz = part.pivotZ;
                int bone = part == BodyPart.BODY ? -1 : this.topBone(part);
                if (bone >= 0) {
                    Vector3f at = this.world[bone].getTranslation(new Vector3f());
                    px = (at.x - centerX) * scale;
                    py = 24.0F - (at.y - this.minY) * scale;
                    pz = -(at.z - centerZ) * scale;
                }

                List<CharacterModel.Group> groups = new ArrayList<>();

                for (Entry<CharacterTexture, GlbCharacter.Soup> group : entry.getValue().entrySet()) {
                    groups.add(group.getValue().toGroup(group.getKey(), scale, centerX, this.minY, centerZ, px, py, pz));
                }

                pieces.put(part, new CharacterModel.Piece(px, py, pz, groups));
            }

            return new CharacterModel(GlbCharacter.this.name, pieces);
        }

        private String describeMissing() {
            Set<BodyPart> found = EnumSet.noneOf(BodyPart.class);

            for (int i = 0; i < this.nodeCount; i++) {
                if (this.named[i]) {
                    found.add(this.partOf[i]);
                }
            }

            if (!found.isEmpty() && !found.equals(EnumSet.of(BodyPart.BODY))) {
                List<String> missing = new ArrayList<>();

                for (BodyPart part : BodyPart.values()) {
                    if (part != BodyPart.BODY && !found.contains(part)) {
                        missing.add(part.name().toLowerCase(Locale.ROOT).replace('_', ' '));
                    }
                }

                return missing.isEmpty() ? null : "no bones found for its " + String.join(", ", missing) + ", so those stay still";
            } else {
                return "it has no skeleton Aqua recognises, so it moves as one piece";
            }
        }
    }

    private record Gltf(JsonObject json, ByteBuffer bin) {
        static GlbCharacter.Gltf read(byte[] bytes) throws IOException {
            ByteBuffer buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            if (bytes.length >= 20 && buf.getInt(0) == 1179937895) {
                if (buf.getInt(4) != 2) {
                    throw new IOException("only glTF 2.0 is supported");
                }

                JsonObject json = null;
                ByteBuffer bin = null;
                int at = 12;

                while (at + 8 <= bytes.length) {
                    int length = buf.getInt(at);
                    int type = buf.getInt(at + 4);
                    if (type == 1313821514) {
                        json = JsonParser.parseString(new String(bytes, at + 8, length, StandardCharsets.UTF_8)).getAsJsonObject();
                    } else if (type == 5130562) {
                        bin = ByteBuffer.wrap(bytes, at + 8, length).slice().order(ByteOrder.LITTLE_ENDIAN);
                    }

                    at += 8 + length;
                }

                if (json == null) {
                    throw new IOException("the file has no glTF data");
                } else {
                    return new GlbCharacter.Gltf(json, bin);
                }
            } else {
                throw new IOException("not a .glb file");
            }
        }

        JsonArray array(String key) {
            return this.json.has(key) ? this.json.getAsJsonArray(key) : new JsonArray();
        }

        float[] floats(int accessor) {
            JsonObject acc = this.array("accessors").get(accessor).getAsJsonObject();
            int count = acc.get("count").getAsInt();
            int comps = components(acc.get("type").getAsString());
            int type = acc.get("componentType").getAsInt();
            boolean normalized = acc.has("normalized") && acc.get("normalized").getAsBoolean();
            float[] out = new float[count * comps];
            if (acc.has("bufferView") && this.bin != null) {
                JsonObject view = this.array("bufferViews").get(acc.get("bufferView").getAsInt()).getAsJsonObject();
                int base = view.has("byteOffset") ? view.get("byteOffset").getAsInt() : 0;
                base += acc.has("byteOffset") ? acc.get("byteOffset").getAsInt() : 0;
                int size = componentSize(type);
                int stride = view.has("byteStride") ? view.get("byteStride").getAsInt() : size * comps;

                for (int i = 0; i < count; i++) {
                    for (int c = 0; c < comps; c++) {
                        int p = base + i * stride + c * size;

                        float v = switch (type) {
                            case 5120 -> normalized ? Math.max(this.bin.get(p) / 127.0F, -1.0F) : this.bin.get(p);
                            case 5121 -> normalized ? (this.bin.get(p) & 0xFF) / 255.0F : this.bin.get(p) & 0xFF;
                            case 5122 -> normalized ? Math.max(this.bin.getShort(p) / 32767.0F, -1.0F) : this.bin.getShort(p);
                            case 5123 -> normalized ? (this.bin.getShort(p) & 65535) / 65535.0F : this.bin.getShort(p) & 65535;
                            default -> this.bin.getFloat(p);
                            case 5125 -> (float)(this.bin.getInt(p) & 4294967295L);
                        };
                        out[i * comps + c] = v;
                    }
                }

                return out;
            } else {
                return out;
            }
        }

        int[] ints(int accessor) {
            float[] f = this.floats(accessor);
            int[] out = new int[f.length];

            for (int i = 0; i < f.length; i++) {
                out[i] = (int)f[i];
            }

            return out;
        }

        byte[] bufferView(int index) {
            JsonObject view = this.array("bufferViews").get(index).getAsJsonObject();
            int offset = view.has("byteOffset") ? view.get("byteOffset").getAsInt() : 0;
            byte[] out = new byte[view.get("byteLength").getAsInt()];
            this.bin.get(offset, out);
            return out;
        }

        private static int components(String type) {
            return switch (type) {
                case "SCALAR" -> 1;
                case "VEC2" -> 2;
                case "VEC3" -> 3;
                case "VEC4", "MAT2" -> 4;
                case "MAT3" -> 9;
                default -> 16;
            };
        }

        private static int componentSize(int type) {
            return switch (type) {
                case 5120, 5121 -> 1;
                case 5122, 5123 -> 2;
                default -> 4;
            };
        }
    }

    private static final class Soup {
        private float[] pos = new float[768];
        private float[] normal = new float[768];
        private float[] uv = new float[512];
        private int[] color = new int[256];
        private int size;

        void add(float[] placed, float[] normals, int i, float[] uvs, int col) {
            if (this.size == this.color.length) {
                int grow = this.color.length * 2;
                this.pos = Arrays.copyOf(this.pos, grow * 3);
                this.normal = Arrays.copyOf(this.normal, grow * 3);
                this.uv = Arrays.copyOf(this.uv, grow * 2);
                this.color = Arrays.copyOf(this.color, grow);
            }

            System.arraycopy(placed, i * 3, this.pos, this.size * 3, 3);
            System.arraycopy(normals, i * 3, this.normal, this.size * 3, 3);
            this.uv[this.size * 2] = uvs != null ? uvs[i * 2] : 0.5F;
            this.uv[this.size * 2 + 1] = uvs != null ? uvs[i * 2 + 1] : 0.5F;
            this.color[this.size] = col;
            this.size++;
        }

        CharacterModel.Group toGroup(CharacterTexture texture, float scale, float cx, float minY, float cz, float px, float py, float pz) {
            float[] p = new float[this.size * 3];
            float[] n = new float[this.size * 3];

            for (int i = 0; i < this.size; i++) {
                p[i * 3] = (this.pos[i * 3] - cx) * scale - px;
                p[i * 3 + 1] = 24.0F - (this.pos[i * 3 + 1] - minY) * scale - py;
                p[i * 3 + 2] = -(this.pos[i * 3 + 2] - cz) * scale - pz;
                n[i * 3] = this.normal[i * 3];
                n[i * 3 + 1] = -this.normal[i * 3 + 1];
                n[i * 3 + 2] = -this.normal[i * 3 + 2];
            }

            return new CharacterModel.Group(texture, p, n, Arrays.copyOf(this.uv, this.size * 2), Arrays.copyOf(this.color, this.size), this.size);
        }
    }
}
