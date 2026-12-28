package mm;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

public class CreatureRenderer<T extends MobEntity> extends MobEntityRenderer<T, CreatureRenderer.State, CreatureModel> {
    public static class State extends LivingEntityRenderState {
        int variant, theme = 4, casting;
        float size = 1;
    }

    private final int kind;

    public CreatureRenderer(EntityRendererFactory.Context context, int kind) {
        super(context, new CreatureModel(context.getPart(CreatureModel.LAYERS[kind]), kind), kind == 5 ? 0.5f : 1.2f);
        this.kind = kind;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(T e, State s, float delta) {
        super.updateRenderState(e, s, delta);
        s.size = e.getScale();
        if (e instanceof MinionEntity m) {
            s.variant = m.variant();
            s.theme = m.theme();
        }
        if (e instanceof BossEntity b) s.casting = b.casting();
    }

    @Override
    public Identifier getTexture(State s) {
        return Mod.id("textures/entity/" + (kind < 5 ? Mod.BOSS_NAMES[kind] : "minion_" + Mod.SCHOOLS[s.theme]) + ".png");
    }

    @Override
    public void render(State s, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        super.render(s, matrices, queue, camera);
        if (kind == 5 && s.variant != 6 && s.variant != 7 && s.variant != 4) return;
        int school = kind < 5 ? kind : s.theme;
        float age = s.age, size = s.size, body = s.bodyYaw;
        boolean boss = kind < 5;
        queue.submitCustom(matrices, RenderLayers.entityTranslucentEmissive(Mod.id("textures/entity/energy_" + Mod.SCHOOLS[school] + ".png")), (entry, consumer) -> {
            Geo g = new Geo(entry, consumer);
            g.m.rotateY((float) Math.toRadians(-body));
            int[] glow = {0xFFFF7010, 0xFFFFC050, 0xFF80E0FF, 0xFFC090FF, 0xFF50FF90};
            int color = glow[school];
            float[] chest = {1.3f, 1.55f, 1.2f, 1.6f, 1.75f};
            float pulse = 1 + 0.18f * Geo.sin(age * 0.2f);
            if (!boss) {
                g.m.translate(0, 2.3f * size, 0);
                g.ring(0.25f * size, 0.05f * size, color);
                return;
            }
            float[] front = {0.55f, 0.6f, 0.68f, 0.33f, 0.18f};
            g.push();
            g.m.translate(0, chest[school] * size, front[school] * size).rotateXYZ(age * 0.04f, age * 0.06f, 0);
            g.ball(0.11f * size * pulse, 0xFFFFFFFF);
            g.ball(0.18f * size * pulse, color & 0x80FFFFFF);
            g.pop();
            for (int side = -1; side <= 1; side += 2) {
                float[] eyeY = {1.78f, 1.95f, 1.6f, 2.1f, 2.5f};
                float[] eyeZ = {0.46f, 0.6f, 1.38f, 0.33f, 0.24f};
                g.push();
                g.m.translate(side * 0.11f * size, eyeY[school] * size, eyeZ[school] * size);
                g.cube(0.07f * size, color);
                g.pop();
            }
            for (int i = 0; i < (school == 3 ? 3 : 1); i++) {
                g.push();
                g.m.translate(0, (0.15f + i * 0.75f) * size, 0).rotateY(age * 0.05f * (i + 1)).rotateX(school == 3 ? 0.25f * Geo.sin(age * 0.08f + i) : 0);
                g.ring((0.8f + i * 0.1f) * size, 0.06f * size, color & 0xB0FFFFFF);
                g.pop();
            }
            if (school == 3) for (int side = -1; side <= 1; side += 2) {
                g.bolt(side * 0.65f * size, 0.8f * size, 0.4f * size, side * 0.7f * size, 0.8f * size, 2f * size, 0.04f * size, color, (int) age + side);
                g.bolt(side * 0.65f * size, 0.8f * size, 0.4f * size, side * 0.7f * size, 0.8f * size, 2f * size, 0.02f * size, 0xFFFFFFFF, (int) age + side);
            }
        });
    }
}
