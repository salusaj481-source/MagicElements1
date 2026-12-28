package mm;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;

public class CreatureModel extends EntityModel<CreatureRenderer.State> {
    static final EntityModelLayer[] LAYERS = new EntityModelLayer[6];
    static {
        for (int i = 0; i < 6; i++) LAYERS[i] = new EntityModelLayer(Mod.id("creature" + i), "main");
    }
    static final String[] GEAR = {"helmet", "sword", "bow", "staff", "shield", "cape", "ribs", "bulk"};
    private final int kind;

    CreatureModel(ModelPart root, int kind) {
        super(root);
        this.kind = kind;
    }

    static ModelPartData part(ModelPartData parent, String name, float px, float py, float pz, float[]... boxes) {
        ModelPartBuilder b = ModelPartBuilder.create();
        for (float[] c : boxes) b.uv(0, 0).cuboid(c[0], c[1], c[2], c[3], c[4], c[5]);
        return parent.addChild(name, b, ModelTransform.origin(px, py, pz));
    }

    static ModelPartData tilted(ModelPartData parent, String name, float px, float py, float pz, float rx, float ry, float rz, float[]... boxes) {
        ModelPartBuilder b = ModelPartBuilder.create();
        for (float[] c : boxes) b.uv(0, 0).cuboid(c[0], c[1], c[2], c[3], c[4], c[5]);
        return parent.addChild(name, b, ModelTransform.of(px, py, pz, rx, ry, rz));
    }

    static float[] c(float x, float y, float z, float w, float h, float d) {
        return new float[]{x, y, z, w, h, d};
    }

    static TexturedModelData build(int kind) {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        ModelPartData body = part(root, "body", 0, 0, 0);
        if (kind == 0) {
            part(body, "torso", 0, 0, 0, c(-11, -5, -6, 22, 12, 12), c(-8, 7, -5, 16, 5, 10), c(-9, -3, -8, 7, 7, 2), c(2, -3, -8, 7, 7, 2), c(-6, 12, -5, 12, 3, 10));
            ModelPartData head = part(root, "head", 0, -5, -2, c(-5, -8, -5, 10, 8, 10), c(-4, -3, -6, 8, 3, 1));
            for (int s = -1; s <= 1; s += 2) {
                ModelPartData horn = tilted(head, "horn" + s, s * 5, -6, 0, 0, 0, s * 0.9f, c(-2, -8, -2, 4, 8, 4));
                tilted(horn, "tip", 0, -8, 0, -0.5f, 0, -s * 0.7f, c(-1, -7, -1, 3, 7, 3));
            }
            part(root, "armL", 12, -2, 0, c(0, -4, -5, 9, 9, 10), c(1, 5, -3, 7, 8, 7), c(0, 13, -4, 9, 8, 9));
            part(root, "armR", -12, -2, 0, c(-9, -4, -5, 9, 9, 10), c(-8, 5, -3, 7, 8, 7), c(-9, 13, -4, 9, 8, 9));
            part(root, "legL", 5, 14, 0, c(-3, 0, -4, 8, 10, 8), c(-4, 7, -6, 10, 3, 11));
            part(root, "legR", -5, 14, 0, c(-5, 0, -4, 8, 10, 8), c(-6, 7, -6, 10, 3, 11));
            for (int s = -1; s <= 1; s += 2) {
                ModelPartData wing = part(root, s > 0 ? "wingL" : "wingR", s * 6, -2, 7, c(s > 0 ? 0 : -18, -10, 0, 18, 3, 2), c(s > 0 ? 15 : -18, -16, 0, 3, 6, 2));
                for (int i = 0; i < 5; i++) part(wing, "f" + i, s * (2 + i * 4), -7, 0.5f, c(-1.5f, 0, 0, 3, 18 - i * 2, 1));
            }
        } else if (kind == 1) {
            part(body, "torso", 0, 0, 0, c(-15, -8, -7, 30, 15, 14), c(-10, 7, -6, 20, 7, 12), c(-4, -4, -9, 8, 8, 2), c(-11, -5, -8, 4, 2, 1), c(7, -5, -8, 4, 2, 1), c(-11, 1, -8, 2, 5, 1), c(9, 1, -8, 2, 5, 1), c(-9, -12, -2, 7, 4, 8), c(3, -11, -1, 8, 3, 7));
            part(root, "head", 0, -8, -4, c(-5, -7, -5, 10, 8, 9), c(-6, -5, -6, 12, 2, 2), c(-4, 0, -6, 8, 3, 3));
            for (int s = -1; s <= 1; s += 2) {
                ModelPartData arm = part(root, s > 0 ? "armL" : "armR", s * 16, -4, 0,
                    c(s > 0 ? -2 : -11, -9, -8, 13, 10, 16), c(s > 0 ? 1 : -9, 1, -4, 8, 11, 8), c(s > 0 ? -1 : -13, 12, -7, 14, 12, 14));
                for (int i = 0; i < 3; i++) part(arm, "spike" + i, s * (1 + i * 3), -9, -4 + i * 4, c(-1.5f, -5 - i % 2 * 2, -1.5f, 3, 7, 3), c(-1, 26, -6, 2, 4, 2));
                part(root, s > 0 ? "legL" : "legR", s * 7, 14, 0, c(-4, 0, -4, 9, 10, 9), c(-5, 6, -6, 11, 4, 12));
            }
            part(root, "wingL", 0, 0, 0);
            part(root, "wingR", 0, 0, 0);
        } else if (kind == 2) {
            part(body, "torso", 0, 4, 0, c(-9, -8, -10, 18, 14, 22), c(-7, -6, 12, 14, 10, 10), c(-5, -4, 22, 10, 7, 9), c(-3, -3, 31, 6, 5, 8), c(-1, -12, -4, 2, 5, 14), c(-10, -1, -8, 20, 4, 14));
            part(body, "fluke", 0, 4, 39, c(-10, -1, 0, 20, 2, 7), c(-1, -7, 0, 2, 14, 6));
            ModelPartData head = part(root, "head", 0, 0, -10, c(-7, -6, -12, 14, 10, 12), c(-6, 4, -11, 12, 3, 10), c(-8, -2, -9, 1, 3, 3), c(7, -2, -9, 1, 3, 3));
            for (int i = 0; i < 7; i++) part(head, "crown" + i, -6 + i * 2, -6, -4 - (i == 3 ? 2 : 0), c(-1, -(4 + 3 * (3 - Math.abs(3 - i))), -1, 2, 4 + 3 * (3 - Math.abs(3 - i)), 2));
            part(root, "armL", 9, 6, -4, c(0, -1, -3, 14, 2, 8), c(12, -1, 0, 8, 1, 6));
            part(root, "armR", -9, 6, -4, c(-14, -1, -3, 14, 2, 8), c(-20, -1, 0, 8, 1, 6));
            part(root, "legL", 0, 0, 0);
            part(root, "legR", 0, 0, 0);
            part(root, "wingL", 6, 0, 8, c(0, -1, 0, 9, 1, 8));
            part(root, "wingR", -6, 0, 8, c(-9, -1, 0, 9, 1, 8));
        } else if (kind == 3) {
            part(body, "torso", 0, 0, 0, c(-8, -6, -4, 16, 9, 8), c(-5, 3, -3, 10, 7, 6), c(-6, 10, -4, 12, 2, 8), c(-2, -4, -5, 4, 7, 1), c(-9, -7, -5, 6, 3, 10), c(3, -7, -5, 6, 3, 10));
            part(root, "head", 0, -6, 0, c(-4, -8, -4, 8, 8, 8), c(-5, -9, -5, 10, 3, 10), c(-1, -14, -3, 2, 6, 8), c(-6, -7, -1, 2, 6, 2), c(4, -7, -1, 2, 6, 2));
            for (int s = -1; s <= 1; s += 2) {
                part(root, s > 0 ? "armL" : "armR", s * 9, -4, 0,
                    c(s > 0 ? -1 : -7, -4, -4, 8, 6, 8), c(s > 0 ? 1 : -5, 2, -2, 4, 7, 4), c(s > 0 ? 0 : -6, 9, -3, 6, 7, 6),
                    c(s > 0 ? 2 : -4, 13, -10, 2, 2, 7), c(s > 0 ? 2.5f : -3.5f, 13, -30, 1, 3, 20), c(s > 0 ? 0 : -6, 12, -11, 6, 4, 2));
                part(root, s > 0 ? "legL" : "legR", s * 3.5f, 12, 0, c(-2.5f, 0, -2.5f, 5, 7, 5), c(-2, 7, -2, 4, 5, 4), c(-3, 9, -4, 6, 3, 7));
            }
            part(root, "wingL", 4, -5, 5, c(0, -8, 0, 2, 12, 1));
            part(root, "wingR", -4, -5, 5, c(-2, -8, 0, 2, 12, 1));
        } else if (kind == 4) {
            part(body, "torso", 0, 0, 0, c(-4, -10, -2, 8, 12, 4), c(-1, 2, -1, 2, 8, 2), c(-6, -11, -3, 12, 3, 6), c(-4, 10, -2, 8, 2, 4));
            for (int i = 0; i < 4; i++) part(body, "rib" + i, 0, -6 + i * 2.5f, 0, c(-5, 0, -3, 10, 1, 6));
            for (int i = 0; i < 9; i++) {
                float a = i * 0.698f;
                tilted(body, "rag" + i, Geo.sin(a) * 5, 2, Geo.cos(a) * 3, Geo.cos(a) * 0.12f, a, 0, c(-2, 0, 0, 4, 14 + i % 3 * 4, 0.6f));
                tilted(body, "rag2" + i, Geo.sin(a) * 6, -9, Geo.cos(a) * 3.5f, Geo.cos(a) * 0.25f, a, 0, c(-2, 0, 0, 4, 9 + i % 2 * 4, 0.6f));
            }
            part(root, "head", 0, -11, 0, c(-3.5f, -9, -3.5f, 7, 7, 7), c(-2.5f, -2, -3.5f, 5, 2, 4), c(-5, -10, -1, 10, 2, 5), c(-4, -13, 0, 1, 4, 1), c(-0.5f, -15, 0, 1, 6, 1), c(3, -13, 0, 1, 4, 1));
            part(root, "armL", 6, -9, 0, c(0, -1, -1, 2, 13, 2), c(0, 12, -1, 2, 12, 2), c(-1, 23, -2, 4, 3, 3));
            part(root, "armR", -6, -9, 0, c(-2, -1, -1, 2, 13, 2), c(-2, 12, -1, 2, 12, 2), c(-3, 23, -2, 4, 3, 3), c(-2, -8, -3, 2, 40, 2), c(-4, -13, -5, 6, 6, 6), c(-6, -12, -3, 2, 7, 2), c(2, -12, -3, 2, 7, 2));
            part(root, "legL", 2.5f, 10, 0, c(-1, 0, -1, 2, 14, 2), c(-1.5f, 13, -3, 3, 1, 5));
            part(root, "legR", -2.5f, 10, 0, c(-1, 0, -1, 2, 14, 2), c(-1.5f, 13, -3, 3, 1, 5));
            part(root, "wingL", 0, 0, 0);
            part(root, "wingR", 0, 0, 0);
        } else {
            part(body, "torso", 0, 0, 0, c(-4, 0, -2, 8, 12, 4));
            part(body, "ribs", 0, 0, 0, c(-4.5f, 2, -2.5f, 9, 1, 5), c(-4.5f, 5, -2.5f, 9, 1, 5), c(-4.5f, 8, -2.5f, 9, 1, 5));
            part(body, "cape", 0, 0, 2.5f, c(-5, 0, 0, 10, 20, 1));
            part(body, "bulk", 0, 0, 0, c(-10, -2, -5, 20, 10, 10), c(-13, -5, -4, 8, 7, 8), c(5, -5, -4, 8, 7, 8), c(-2, 2, -6, 4, 4, 1));
            ModelPartData head = part(root, "head", 0, 0, 0, c(-4, -8, -4, 8, 8, 8));
            part(head, "helmet", 0, 0, 0, c(-4.5f, -9, -4.5f, 9, 4, 9), c(-0.5f, -12, -4, 1, 3, 8), c(-4.5f, -5, -4.5f, 2, 5, 3), c(2.5f, -5, -4.5f, 2, 5, 3));
            ModelPartData armL = part(root, "armL", 5, 2, 0, c(-1, -2, -2, 4, 12, 4));
            part(armL, "shield", 3, 6, 0, c(0, -7, -5, 2, 14, 10), c(2, -2, -2, 1, 4, 4));
            ModelPartData armR = part(root, "armR", -5, 2, 0, c(-3, -2, -2, 4, 12, 4));
            part(armR, "sword", -1, 9, 0, c(-0.5f, -1, -16, 1, 2, 14), c(-2.5f, -1, -3, 5, 2, 1), c(-0.5f, -0.5f, -2, 1, 1, 4));
            part(armR, "bow", -1, 9, -2, c(-0.5f, -9, 0, 1, 18, 1), c(-0.5f, -10, 1, 1, 2, 2), c(-0.5f, 8, 1, 1, 2, 2));
            part(armR, "staff", -1, 9, -1, c(-0.5f, -16, -0.5f, 1, 26, 1), c(-2, -20, -2, 4, 4, 4));
            part(root, "legL", 2, 12, 0, c(-2, 0, -2, 4, 12, 4));
            part(root, "legR", -2, 12, 0, c(-2, 0, -2, 4, 12, 4));
            part(root, "wingL", 0, 0, 0);
            part(root, "wingR", 0, 0, 0);
        }
        ModelPartData orbit = part(root, "orbit", 0, kind == 5 ? 4 : -2, 0);
        if (kind == 2 || kind == 4) {
            for (int i = 0; i < 6; i++) {
                float a = i * 1.047f;
                float d = kind == 2 ? 24 : 16;
                if (kind == 4) part(orbit, "o" + i, Geo.sin(a) * d, -6, Geo.cos(a) * d, c(-3, -3, -3, 6, 5, 6), c(-2, 2, -3, 4, 2, 4));
                else tilted(orbit, "o" + i, Geo.sin(a) * d, i % 2 * 6, Geo.cos(a) * d, 0.6f, a, 0.6f, c(-2, -4, -2, 4, 8, 4));
            }
        }
        return TexturedModelData.of(data, 128, 128);
    }

    @Override
    public void setAngles(CreatureRenderer.State s) {
        super.setAngles(s);
        ModelPart head = root.getChild("head");
        head.yaw = s.relativeHeadYaw * 0.017453f;
        head.pitch = s.pitch * 0.017453f;
        float walk = s.limbSwingAnimationProgress * 0.66f;
        float amp = Math.min(1f, s.limbSwingAmplitude);
        float idle = Geo.sin(s.age * 0.08f);
        ModelPart armL = root.getChild("armL");
        ModelPart armR = root.getChild("armR");
        root.getChild("legL").pitch = Geo.cos(walk) * 1.1f * amp;
        root.getChild("legR").pitch = -Geo.cos(walk) * 1.1f * amp;
        if (kind == 2) {
            armL.roll = Geo.sin(s.age * 0.12f) * 0.4f;
            armR.roll = -armL.roll;
            root.getChild("body").getChild("fluke").pitch = Geo.sin(s.age * 0.15f) * 0.45f;
        } else {
            float raise = s.casting > 0 ? -2.4f * Geo.sin(s.casting / 20f * 3.1416f) : 0;
            armL.pitch = -Geo.cos(walk) * amp + raise + idle * 0.05f;
            armR.pitch = Geo.cos(walk) * amp + raise - idle * 0.05f;
            armL.roll = -0.08f - idle * 0.05f;
            armR.roll = 0.08f + idle * 0.05f;
        }
        root.getChild("wingL").yaw = -0.3f + Geo.sin(s.age * 0.12f) * 0.4f;
        root.getChild("wingR").yaw = 0.3f - Geo.sin(s.age * 0.12f) * 0.4f;
        ModelPart orbit = root.getChild("orbit");
        orbit.yaw = s.age * 0.06f;
        orbit.originY += idle * 3;
        if (kind == 5) {
            int v = s.variant;
            ModelPart body = root.getChild("body");
            root.getChild("head").getChild("helmet").visible = v == 3 || v == 5 || v == 7;
            armR.getChild("sword").visible = v == 0 || v == 2 || v == 3 || v == 5;
            armR.getChild("bow").visible = v == 1;
            armR.getChild("staff").visible = v == 4;
            armL.getChild("shield").visible = v == 3 || v == 5;
            body.getChild("cape").visible = v == 4 || v == 5 || v == 6;
            body.getChild("ribs").visible = v != 2 && v != 6;
            body.getChild("bulk").visible = v == 7;
            root.getChild("legL").visible = v != 6;
            root.getChild("legR").visible = v != 6;
            if (v == 2) armL.pitch = armR.pitch = -1.45f + idle * 0.1f;
        }
    }
}
