package mm;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class SpellRenderer extends EntityRenderer<SpellEntity, SpellRenderer.State> {
    public static class State extends EntityRenderState {
        int school, level, blast;
        float yaw, pitch;
    }

    public SpellRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(SpellEntity e, State s, float delta) {
        super.updateRenderState(e, s, delta);
        s.school = e.school();
        s.level = e.level();
        s.blast = e.blast();
        s.yaw = e.getYaw();
        s.pitch = e.getPitch();
    }

    @Override
    public void render(State s, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        Identifier texture = Mod.id("textures/entity/energy_" + Mod.SCHOOLS[s.school] + ".png");
        int school = s.school, level = s.level, blast = s.blast;
        float age = s.age, yaw = s.yaw, pitch = s.pitch;
        queue.submitCustom(matrices, RenderLayers.entityTranslucentEmissive(texture), (entry, consumer) -> {
            Geo g = new Geo(entry, consumer);
            float r = Magic.size(level) * 1.35f;
            if (blast > 0) {
                float f = blast / 14f;
                int alpha = (int) (230 * Math.max(0, 1 - f)) << 24;
                int[] base = {0xFF8020, 0xC0A070, 0x60C8FF, 0xC0A0FF, 0x60FF90};
                g.ball(r * (0.6f + f * 1.5f), alpha / 2 & 0xFF000000 | 0xFFFFFF);
                g.box(0, level * 0.9f, 0, r * (1 - f), level * 1.8f, r * (1 - f), alpha | base[school]);
                g.box(0, level * 0.9f, 0, r * 0.4f * (1 - f), level * 2.2f, r * 0.4f * (1 - f), alpha | 0xFFFFFF);
                for (int i = 0; i < 2 + level / 3; i++) {
                    g.ring((0.5f + level * 0.65f) * f * (1 - i * 0.22f), 0.15f + level * 0.07f, alpha | base[school]);
                    g.m.rotateX(0.5f);
                }
                return;
            }
            g.m.rotateY((float) -Math.toRadians(yaw));
            g.m.rotateX((float) Math.toRadians(pitch));
            float pulse = 1f + 0.1f * Geo.sin(age * 0.6f);
            if (school == 0) fire(g, level, r * pulse, age);
            else if (school == 1) earth(g, level, r, age);
            else if (school == 2) water(g, level, r * pulse, age);
            else if (school == 3) storm(g, level, r, age);
            else skull(g, r * 0.7f, age);
        });
        super.render(s, matrices, queue, camera);
    }

    static void orbit(Geo g, int n, float dist, float size, int color, float age) {
        for (int i = 0; i < n; i++) {
            g.push();
            g.m.rotateY(age * 0.15f + i * 6.283f / n).translate(dist, Geo.sin(age * 0.2f + i) * dist * 0.35f, 0).rotateXYZ(age * 0.2f, i, age * 0.1f);
            g.cube(size, color);
            g.pop();
        }
    }

    static void rings(Geo g, int n, float r, int color, float age) {
        for (int i = 0; i < n; i++) {
            g.push();
            g.m.rotateXYZ(age * (0.09f + i * 0.04f) + i * 1.3f, age * 0.07f, i * 0.9f);
            g.ring(r * (1.25f + i * 0.2f), r * 0.1f, color);
            g.pop();
        }
    }

    static void tail(Geo g, float r, float len, int color) {
        g.push();
        g.m.rotateY(3.1416f);
        g.cone(r, len, color);
        g.pop();
    }

    static void rock(Geo g, float r, int color, float age, int lumps) {
        g.push();
        g.m.rotateXYZ(age * 0.12f, age * 0.07f, 0);
        g.cube(r * 1.35f, color);
        java.util.Random rnd = new java.util.Random(lumps);
        for (int i = 0; i < lumps; i++) {
            g.push();
            g.m.translate((rnd.nextFloat() - 0.5f) * r * 1.6f, (rnd.nextFloat() - 0.5f) * r * 1.6f, (rnd.nextFloat() - 0.5f) * r * 1.6f).rotateXYZ(i, i * 2, i * 3);
            g.cube(r * (0.45f + rnd.nextFloat() * 0.45f), Geo.shade(color, 0.75f + rnd.nextFloat() * 0.5f));
            g.pop();
        }
        g.pop();
    }

    static void skull(Geo g, float r, float age) {
        g.box(0, r * 0.2f, 0, r * 1.6f, r * 1.3f, r * 1.5f, 0xFFE8E4D0);
        g.box(0, -r * 0.65f, r * 0.15f, r, r * 0.45f, r * 1.1f, 0xFFC8C4B0);
        g.box(-r * 0.38f, r * 0.2f, r * 0.77f, r * 0.42f, r * 0.42f, r * 0.08f, 0xFF40FF80);
        g.box(r * 0.38f, r * 0.2f, r * 0.77f, r * 0.42f, r * 0.42f, r * 0.08f, 0xFF40FF80);
        tail(g, r * 0.7f, r * 4, 0x8030C060);
    }

    static void fire(Geo g, int l, float r, float t) {
        int core = 0xFFFFF0A0, mid = 0xE0FF8A18, outer = 0x80FF3000, plasma = 0xC0FF50A0;
        switch (l) {
            case 1 -> {
                g.m.rotateZ(t * 0.4f);
                g.cube(r, core);
                g.m.rotateZ(0.785f);
                g.cube(r * 1.2f, outer);
                tail(g, r * 0.4f, r * 4, mid);
            }
            case 2 -> {
                g.ball(r * 0.6f, core);
                g.m.rotateY(t * 0.3f);
                g.ball(r, outer);
                orbit(g, 3, r * 1.3f, r * 0.3f, mid, t);
            }
            case 3 -> {
                g.ball(r * 0.65f, core);
                g.ball(r, outer);
                orbit(g, 7, r * 1.4f, r * 0.28f, mid, t);
                tail(g, r * 0.8f, r * 4, outer);
            }
            case 4 -> {
                g.ball(r * 0.7f, core);
                g.ball(r, plasma);
                rings(g, 2, r, mid, t);
            }
            case 5 -> {
                g.ball(r * 0.6f, 0xFFFFFFFF);
                g.ball(r, plasma);
                rings(g, 3, r, core, t);
                orbit(g, 6, r * 1.9f, r * 0.2f, mid, t);
            }
            case 6 -> {
                g.m.rotateZ(t * 0.35f);
                for (int i = 0; i < 3; i++) {
                    g.push();
                    g.m.rotateZ(i * 2.094f).translate(r * 0.55f, 0, 0);
                    g.cone(r * 0.25f, r * 2.6f, core);
                    tail(g, r * 0.18f, r * 3, mid);
                    g.pop();
                }
                rings(g, 1, r * 0.6f, outer, t);
            }
            case 7 -> {
                g.box(0, r * 0.15f, 0, r * 1.2f, r * 0.8f, r * 1.3f, mid);
                g.box(0, r * 0.15f, r * 1.05f, r * 0.8f, r * 0.45f, r * 0.9f, mid);
                g.box(0, -r * 0.45f - Geo.sin(t * 0.4f) * r * 0.12f, r * 0.75f, r * 0.7f, r * 0.2f, r * 1.3f, outer);
                for (int side = -1; side <= 1; side += 2) {
                    g.box(side * r * 0.4f, r * 0.4f, r * 0.66f, r * 0.2f, r * 0.2f, r * 0.1f, 0xFFFFFFFF);
                    g.push();
                    g.m.translate(side * r * 0.45f, r * 0.5f, -r * 0.3f).rotateY(3.1416f - side * 0.3f).rotateX(-0.4f);
                    g.cone(r * 0.22f, r * 1.8f, core);
                    g.pop();
                    for (int i = 0; i < 4; i++) g.box(side * r * 0.25f, -r * 0.12f, r * (0.7f + i * 0.22f), r * 0.08f, r * 0.22f, r * 0.08f, core);
                }
                for (int i = 1; i <= 7; i++) g.box(Geo.sin(t * 0.3f - i) * r * 0.4f, 0, -r * (0.5f + i * 0.45f), r * (1 - i * 0.11f), r * (0.8f - i * 0.08f), r * 0.5f, i % 2 == 0 ? mid : outer);
            }
            case 8 -> {
                rock(g, r * 0.6f, 0xFF602010, t, 6);
                g.ball(r, outer);
                tail(g, r * 1.05f, r * 5, outer);
                tail(g, r * 0.6f, r * 6.5f, core);
                orbit(g, 8, r * 1.4f, r * 0.2f, mid, t);
            }
            case 9 -> {
                rock(g, r * 0.65f, 0xFF501808, t, 12);
                g.ball(r, outer);
                for (int i = 0; i < 5; i++) {
                    g.push();
                    g.m.rotateZ(i * 1.256f + t * 0.2f).translate(r * 0.6f, 0, 0);
                    tail(g, r * 0.45f, r * (4 + i % 2 * 2), i % 2 == 0 ? mid : core);
                    g.pop();
                }
                rings(g, 2, r, core, t);
            }
            default -> {
                rock(g, r * 0.8f, 0xFF381008, t * 0.4f, 34);
                g.ball(r * 1.1f, 0x60FF5000);
                g.ball(r * 1.35f, 0x30FF2000);
                rings(g, 3, r, mid, t * 0.6f);
                orbit(g, 14, r * 1.9f, r * 0.25f, 0xFF702008, t * 0.5f);
                for (int i = 0; i < 8; i++) {
                    g.push();
                    g.m.rotateZ(i * 0.785f + t * 0.1f).translate(r * 0.7f, 0, 0);
                    tail(g, r * 0.4f, r * (3.5f + Geo.sin(t * 0.5f + i)), i % 2 == 0 ? mid : core);
                    g.pop();
                }
            }
        }
    }

    static void earth(Geo g, int l, float r, float t) {
        int stone = 0xFF8C8C88, dirt = 0xFF7A5636, dark = 0xFF2A1640, moss = 0xFF5C7C3C, rune = 0xFFFFB040;
        switch (l) {
            case 1 -> {
                g.m.rotateXYZ(t * 0.5f, t * 0.3f, 0);
                g.box(0, 0, 0, r, r * 0.7f, r * 1.2f, stone);
            }
            case 2 -> {
                g.m.rotateZ(t * 0.5f);
                g.cone(r * 0.55f, r * 2.5f, stone);
                g.cube(r * 0.7f, dirt);
            }
            case 3 -> {
                g.m.rotateZ(t * 0.5f);
                g.cone(r * 0.55f, r * 2.8f, stone);
                for (int i = 0; i < 4; i++) {
                    g.push();
                    g.m.rotateZ(i * 1.571f).translate(r * 0.5f, 0, -r * 0.3f);
                    g.cone(r * 0.2f, r * 1.4f, dirt);
                    g.pop();
                }
            }
            case 4 -> {
                rock(g, r, dirt, t, 8);
                orbit(g, 4, r * 1.6f, r * 0.3f, stone, t);
            }
            case 5 -> {
                rock(g, r, dirt, t, 14);
                rock(g, r * 0.8f, stone, -t, 6);
                orbit(g, 8, r * 1.7f, r * 0.3f, moss, t);
                rings(g, 1, r, 0x80A08060, t);
            }
            case 6 -> {
                g.m.rotateZ(t * 0.15f);
                g.box(0, 0, 0, r * 0.8f, r * 0.8f, r * 2.4f, dark);
                g.box(0, 0, 0, r * 0.9f, r * 0.12f, r * 2f, 0xFFB050FF);
                g.cone(r * 0.55f, r * 2f, dark);
                orbit(g, 6, r * 1.3f, r * 0.3f, dark, t);
            }
            case 7 -> {
                g.m.rotateZ(t * 0.15f);
                g.box(0, 0, 0, r, r, r * 2.4f, dark);
                for (int i = 0; i < 4; i++) g.box(0, 0, -r + i * r * 0.65f, r * 1.12f, r * 1.12f, r * 0.12f, 0xFFB050FF);
                for (int i = 0; i < 6; i++) {
                    g.push();
                    g.m.rotateZ(i * 1.047f).translate(r * 1.2f, 0, Geo.sin(t * 0.2f + i) * r * 0.5f);
                    g.cone(r * 0.2f, r * 1.3f, dark);
                    g.pop();
                }
                rings(g, 2, r, 0x90B050FF, t);
            }
            case 8 -> {
                rock(g, r * 0.8f, stone, t, 18);
                orbit(g, 9, r * 1.3f, r * 0.22f, dirt, t);
                tail(g, r * 0.7f, r * 3, 0x60807060);
            }
            case 9 -> {
                rock(g, r * 0.8f, stone, t, 20);
                rock(g, r * 0.7f, dirt, -t * 1.3f, 10);
                orbit(g, 12, r * 1.5f, r * 0.25f, moss, t);
                rings(g, 1, r * 0.9f, rune, t);
            }
            default -> {
                rock(g, r * 0.95f, 0xFF66605A, t * 0.3f, 48);
                rock(g, r * 0.7f, dirt, -t * 0.3f, 20);
                g.push();
                g.m.rotateXYZ(t * 0.036f, t * 0.021f, 0);
                for (int i = 0; i < 3; i++) g.box(0, 0, 0, i == 0 ? r * 1.45f : r * 0.12f, i == 1 ? r * 1.45f : r * 0.12f, i == 2 ? r * 1.45f : r * 0.12f, rune);
                g.pop();
                orbit(g, 16, r * 1.8f, r * 0.3f, stone, t * 0.5f);
                rings(g, 2, r, 0x80FFB040, t * 0.4f);
                tail(g, r, r * 4, 0x50A08060);
            }
        }
    }

    static void water(Geo g, int l, float r, float t) {
        int water = 0xB03090FF, light = 0xC080D8FF, ice = 0xE0D0F8FF, foam = 0xF0FFFFFF;
        switch (l) {
            case 1 -> {
                g.ball(r, water);
                tail(g, r * 0.9f, r * 2.4f, water);
                g.m.translate(-r * 0.3f, r * 0.3f, r * 0.7f);
                g.cube(r * 0.25f, foam);
            }
            case 2 -> {
                for (int i = -5; i <= 5; i++) g.box(i * r * 0.3f, 0, -Math.abs(i) * r * 0.18f, r * 0.32f, r * 0.14f, r * (1f - Math.abs(i) * 0.12f), Math.abs(i) > 3 ? foam : water);
            }
            case 3 -> {
                g.m.rotateZ(Geo.sin(t * 0.2f) * 0.3f);
                for (int k = 0; k < 2; k++) for (int i = -6; i <= 6; i++) g.box(i * r * 0.28f, (k - 0.5f) * r * 0.5f, -i * i * r * 0.035f, r * 0.3f, r * 0.12f, r * (0.9f - Math.abs(i) * 0.09f), k == 0 ? water : light);
                orbit(g, 5, r * 1.4f, r * 0.18f, foam, t);
            }
            case 4, 5 -> {
                g.m.rotateZ(t * 0.5f);
                g.ball(r * 0.5f, light);
                for (int k = 0; k < l - 2; k++) for (int i = 0; i < 12; i++) {
                    g.push();
                    g.m.rotateZ(k * 6.283f / (l - 2) + i * 0.45f).translate(r * (0.3f + i * 0.09f), 0, -i * r * 0.22f);
                    g.cube(r * (0.42f - i * 0.022f), i % 3 == 0 ? foam : water);
                    g.pop();
                }
                if (l == 5) rings(g, 2, r * 0.8f, light, t);
            }
            case 6 -> {
                g.cone(r * 0.35f, r * 2.8f, ice);
                tail(g, r * 0.35f, r * 1.2f, light);
                orbit(g, 4, r * 0.7f, r * 0.15f, foam, t);
            }
            case 7 -> {
                g.ball(r * 0.4f, light);
                for (int i = -3; i <= 3; i++) {
                    g.push();
                    g.m.rotateY(i * 0.3f).translate(0, -Math.abs(i) * r * 0.1f, r * 0.3f);
                    g.cone(r * 0.22f, r * (2.6f - Math.abs(i) * 0.3f), ice);
                    g.pop();
                }
                rings(g, 2, r * 0.7f, light, t);
            }
            case 8, 9 -> {
                int n = l == 8 ? 10 : 16;
                for (int i = 0; i < n; i++) {
                    g.push();
                    g.m.translate(Geo.sin(t * 0.35f - i * 0.6f) * r * 0.7f, Geo.cos(t * 0.35f - i * 0.6f) * r * 0.35f, -i * r * 0.55f);
                    g.ball(r * (0.65f - i * 0.03f), i % 2 == 0 ? water : light);
                    if (i % 2 == 0) g.box(0, r * 0.65f, 0, r * 0.1f, r * 0.45f, r * 0.3f, foam);
                    g.pop();
                }
                g.box(0, 0, r * 0.75f, r * 0.85f, r * 0.55f, r * 0.9f, light);
                for (int side = -1; side <= 1; side += 2) {
                    g.box(side * r * 0.3f, r * 0.2f, r * 1.2f, r * 0.14f, r * 0.14f, r * 0.14f, foam);
                    g.push();
                    g.m.translate(side * r * 0.4f, r * 0.35f, r * 0.4f).rotateY(3.1416f - side * 0.4f).rotateX(-0.45f);
                    g.cone(r * 0.14f, r * (l == 9 ? 1.6f : 1f), ice);
                    g.pop();
                }
                if (l == 9) rings(g, 2, r, ice, t);
            }
            default -> {
                g.m.rotateX(-1.5708f);
                for (int i = -5; i <= 8; i++) {
                    g.push();
                    g.m.translate(0, 0, 0);
                    g.m.rotateX(1.5708f);
                    g.m.translate(Geo.sin(t * 0.2f + i) * r * 0.1f, i * r * 0.22f, 0).rotateY(t * (0.3f - i * 0.01f) + i);
                    float wide = r * (0.55f + (i + 5) * 0.085f);
                    g.ring(wide, r * 0.22f, i % 3 == 0 ? foam : i % 2 == 0 ? water : light);
                    orbit(g, 3, wide, r * 0.2f, ice, t + i * 3);
                    g.pop();
                }
            }
        }
    }

    static void storm(Geo g, int l, float r, float t) {
        int white = 0xFFFFFFFF, blue = 0xE080C0FF, violet = 0xC0A060FF, cloud = 0x90404060;
        int seed = (int) (t * 1.5f);
        switch (l) {
            case 1 -> g.bolt(0, 0, -r * 3, 0, 0, r * 2, r * 0.12f, blue, seed);
            case 2 -> {
                g.ball(r * 0.55f, white);
                g.ball(r, violet);
                for (int i = 0; i < 5; i++) g.bolt(0, 0, 0, Geo.sin(i * 2.4f + seed) * r * 2, Geo.cos(i * 1.7f + seed) * r * 2, Geo.sin(i * 3.1f) * r * 2, r * 0.07f, blue, seed + i);
            }
            case 3 -> {
                g.ball(r * 0.6f, white);
                g.ball(r, violet);
                rings(g, 2, r, blue, t * 2);
                for (int i = 0; i < 9; i++) g.bolt(0, 0, 0, Geo.sin(i * 2.4f + seed) * r * 2.4f, Geo.cos(i * 1.7f + seed) * r * 2.4f, Geo.sin(i * 3.1f + seed) * r * 2.4f, r * 0.06f, blue, seed + i);
            }
            case 4, 5 -> {
                g.bolt(0, 0, -r * 3, 0, 0, r * 2, r * 0.16f, white, seed);
                g.bolt(0, 0, -r * 3, 0, 0, r * 2, r * 0.3f, violet, seed);
                g.cone(r * 0.35f, r * 3f, blue);
                if (l == 5) {
                    for (int i = -1; i <= 1; i += 2) g.bolt(i * r * 0.9f, 0, r, 0, 0, -r, r * 0.09f, blue, seed + i);
                    rings(g, 2, r * 0.6f, blue, t * 2);
                }
            }
            case 6, 7 -> {
                for (int k = 0; k < 3; k++) {
                    float a = k * 2.094f + t * 0.25f;
                    g.bolt(Geo.cos(a) * r, Geo.sin(a) * r, -r * 2, Geo.cos(a + 2) * r * 0.4f, Geo.sin(a + 2) * r * 0.4f, r * 2, r * 0.1f, k == 0 ? white : blue, seed + k);
                }
                g.ball(r * 0.4f, white);
                for (int i = 0; i < (l == 7 ? 4 : 2); i++) {
                    g.push();
                    g.m.translate(0, 0, -i * r * 0.6f).rotateX(1.5708f).rotateY(t * 0.4f + i);
                    g.ring(r * (0.9f + i * 0.2f), r * 0.14f, violet);
                    orbit(g, 4, r * (1f + i * 0.2f), r * 0.18f, cloud, t);
                    g.pop();
                }
            }
            case 8, 9 -> {
                for (int i = -4; i <= 4; i++) {
                    g.push();
                    g.m.translate(0, i * r * 0.28f, 0).rotateY(t * 0.5f + i);
                    float wide = r * (0.45f + (i + 4) * 0.1f);
                    g.ring(wide, r * 0.14f, i % 2 == 0 ? violet : blue);
                    g.bolt(wide, 0, 0, -wide * 0.4f, r * 0.25f, wide, r * 0.05f, white, seed + i);
                    if (l == 9) orbit(g, 2, wide * 1.2f, r * 0.18f, white, t);
                    g.pop();
                }
                g.bolt(0, -r * 1.3f, 0, 0, r * 1.3f, 0, r * 0.14f, white, seed);
            }
            default -> {
                float h = 34;
                g.m.rotateX(-1.5708f);
                for (int i = 0; i < 5; i++) g.bolt((i - 2) * 0.5f, -h, (i % 2) - 0.5f, 0, 1, 0, 0.18f + (i == 2 ? 0.35f : 0), i == 2 ? white : violet, seed + i);
                g.ball(r * 0.6f, blue);
                rings(g, 3, r * 0.8f, white, t * 2);
                for (int i = 1; i < 6; i++) {
                    g.push();
                    g.m.translate(0, -i * 3f, 0).rotateY(t * 0.3f + i);
                    g.ring(r * (1 - i * 0.1f), 0.25f, i % 2 == 0 ? blue : violet);
                    g.pop();
                }
                g.m.translate(0, -12, 0);
                orbit(g, 14, r * 1.6f, r * 0.7f, cloud, t * 0.4f);
            }
        }
    }
}
