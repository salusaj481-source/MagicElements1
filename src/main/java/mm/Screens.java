package mm;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public class Screens {
    static final int[] COLORS = {0xFFFF6A20, 0xFFB08A5A, 0xFF3FB0FF, 0xFFB48CFF, 0xFF55DD88};

    public static class School extends Screen {
        School() {
            super(Text.translatable("screen.magicschools.school"));
        }

        @Override
        protected void init() {
            for (int i = 0; i < 5; i++) {
                final int school = i;
                addDrawableChild(ButtonWidget.builder(Text.translatable("school.magicschools." + Mod.SCHOOLS[i]), b -> {
                    ClientPlayNetworking.send(new Act(0, school));
                    client.setScreen(null);
                }).dimensions(width / 2 - 100, height / 2 - 65 + i * 28, 200, 22).build());
            }
        }

        @Override
        public void render(DrawContext c, int mx, int my, float delta) {
            c.fill(width / 2 - 135, height / 2 - 100, width / 2 + 135, height / 2 + 85, 0xC0180C28);
            super.render(c, mx, my, delta);
            c.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 88, 0xFFFFD870);
            for (int i = 0; i < 5; i++) {
                c.fill(width / 2 - 125, height / 2 - 65 + i * 28, width / 2 - 105, height / 2 - 43 + i * 28, COLORS[i]);
                c.drawItem(new ItemStack(Mod.TOTEMS[i]), width / 2 - 123, height / 2 - 62 + i * 28);
            }
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }

    public static class Wheel extends Screen {
        private final Magic.Data data;

        Wheel(Magic.Data data) {
            super(Text.translatable("screen.magicschools.wheel"));
            this.data = data;
        }

        @Override
        protected void init() {
            int radius = Math.min(width, height) / 2 - 30;
            for (int i = 1; i <= 11; i++) {
                final int level = i;
                double a = -Math.PI / 2 + (i - 1) * Math.PI * 2 / 11;
                int x = width / 2 + (int) (Math.cos(a) * radius * 1.35) - 48;
                int y = height / 2 + (int) (Math.sin(a) * radius) - 10;
                Text name = Text.translatable("spell.magicschools." + Mod.SCHOOLS[data.school()] + "." + i);
                ButtonWidget button = ButtonWidget.builder(Text.literal((data.sel() == i ? "\u25b6 " : "") + i + ". ").append(name), b -> {
                    ClientPlayNetworking.send(new Act(2, level));
                    client.setScreen(null);
                }).dimensions(x, y, 96, 20).build();
                button.active = i <= data.level();
                addDrawableChild(button);
            }
        }

        @Override
        public void render(DrawContext c, int mx, int my, float delta) {
            int radius = Math.min(width, height) / 2 - 30;
            for (int i = 0; i < 90; i++) {
                double a = i * Math.PI / 45 + System.currentTimeMillis() % 100000 / 2000.0;
                int x = width / 2 + (int) (Math.cos(a) * radius * 0.65);
                int y = height / 2 + (int) (Math.sin(a) * radius * 0.65);
                c.fill(x - 1, y - 1, x + 2, y + 2, i % 3 == 0 ? 0xFFFFFFFF : COLORS[data.school()]);
            }
            super.render(c, mx, my, delta);
            c.drawItem(new ItemStack(Mod.TOTEMS[data.school()]), width / 2 - 8, height / 2 - 18);
            c.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 + 4, 0xFFFFD870);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
