package mm;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.particle.FlameParticle;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ModClient implements ClientModInitializer {
    private int joined;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Mod.id("main"));
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magicschools.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
        KeyBinding cast = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magicschools.cast", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        for (int i = 0; i < 6; i++) {
            final int kind = i;
            EntityModelLayerRegistry.registerModelLayer(CreatureModel.LAYERS[i], () -> CreatureModel.build(kind));
        }
        for (int i = 0; i < 5; i++) {
            final int school = i;
            EntityRendererRegistry.register(Mod.BOSSES[i], ctx -> new CreatureRenderer<>(ctx, school));
            ParticleFactoryRegistry.getInstance().register(Mod.SPARKS[i], FlameParticle.Factory::new);
        }
        EntityRendererRegistry.register(Mod.MINION, ctx -> new CreatureRenderer<>(ctx, 5));
        EntityRendererRegistry.register(Mod.SPELL, SpellRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) {
                joined = 0;
                return;
            }
            joined++;
            Magic.Data d = mc.player.getAttached(Magic.DATA);
            if (d != null && d.school() < 0 && joined > 40 && mc.currentScreen == null) mc.setScreen(new Screens.School());
            while (menu.wasPressed()) if (d != null && d.school() >= 0) mc.setScreen(new Screens.Wheel(d));
            while (cast.wasPressed()) if (d != null && d.school() >= 0) ClientPlayNetworking.send(new Act(1, 0));
        });
        HudElementRegistry.addLast(Mod.id("hud"), (c, counter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            Magic.Data d = mc.player.getAttached(Magic.DATA);
            if (d == null || d.school() < 0) return;
            int[] colors = {0xFFFF6A20, 0xFFB08A5A, 0xFF3FB0FF, 0xFFB48CFF, 0xFF55DD88};
            int y = 8;
            c.fill(6, y - 2, 150, y + 38, 0x90101018);
            c.drawItem(new ItemStack(Mod.TOTEMS[d.school()]), 10, y + 2);
            c.drawTextWithShadow(mc.textRenderer, Text.translatable("hud.magicschools.level", d.level(), d.sel()), 32, y + 2, 0xFFFFFFFF);
            c.fill(32, y + 14, 142, y + 22, 0xFF202030);
            c.fill(32, y + 14, 32 + 110 * d.mana() / Magic.maxMana(d.level()), y + 22, colors[d.school()]);
            c.drawTextWithShadow(mc.textRenderer, d.mana() + "/" + Magic.maxMana(d.level()), 34, y + 14, 0xFFFFFFFF);
            c.fill(32, y + 27, 142, y + 30, 0xFF202030);
            c.fill(32, y + 27, 32 + (d.level() >= 10 ? 110 : 110 * d.xp() / Magic.need(d.level())), y + 30, 0xFF80FF40);
        });
    }
}
