package mm;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

public final class Geo {
    final Matrix4fStack m = new Matrix4fStack(16);
    private final MatrixStack.Entry entry;
    private final VertexConsumer out;
    private final Vector3f t = new Vector3f();

    Geo(MatrixStack.Entry entry, VertexConsumer out) {
        this.entry = entry;
        this.out = out;
    }

    private void v(float x, float y, float z, int color, float u, float w) {
        m.transformPosition(x, y, z, t);
        out.vertex(entry, t.x, t.y, t.z).color(color).texture(u, w).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(entry, 0f, 1f, 0f);
    }

    void quad(int c, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        v(ax, ay, az, c, 0, 0);
        v(bx, by, bz, c, 0, 1);
        v(cx, cy, cz, c, 1, 1);
        v(dx, dy, dz, c, 1, 0);
    }

    void box(float x, float y, float z, float w, float h, float d, int c) {
        float a = x - w / 2, b = x + w / 2, e = y - h / 2, f = y + h / 2, g = z - d / 2, i = z + d / 2;
        int side = shade(c, 0.78f);
        int low = shade(c, 0.55f);
        quad(c, a, f, g, a, f, i, b, f, i, b, f, g);
        quad(low, a, e, g, b, e, g, b, e, i, a, e, i);
        quad(side, a, e, g, a, f, g, b, f, g, b, e, g);
        quad(side, b, e, i, b, f, i, a, f, i, a, e, i);
        quad(low, a, e, i, a, f, i, a, f, g, a, e, g);
        quad(side, b, e, g, b, f, g, b, f, i, b, e, i);
    }

    void cube(float s, int c) {
        box(0, 0, 0, s, s, s, c);
    }

    void ball(float r, int c) {
        int lat = 7, lon = 12;
        for (int i = 0; i < lat; i++) {
            float a = (float) (Math.PI * i / lat), b = (float) (Math.PI * (i + 1) / lat);
            float ya = (float) Math.cos(a) * r, yb = (float) Math.cos(b) * r, ra = (float) Math.sin(a) * r, rb = (float) Math.sin(b) * r;
            for (int j = 0; j < lon; j++) {
                float p = (float) (Math.PI * 2 * j / lon), q = (float) (Math.PI * 2 * (j + 1) / lon);
                int col = shade(c, 1f - i * 0.05f - (j % 2) * 0.08f);
                quad(col, cos(p) * ra, ya, sin(p) * ra, cos(p) * rb, yb, sin(p) * rb, cos(q) * rb, yb, sin(q) * rb, cos(q) * ra, ya, sin(q) * ra);
            }
        }
    }

    void cone(float r, float len, int c) {
        int n = 8;
        for (int i = 0; i < n; i++) {
            float p = (float) (Math.PI * 2 * i / n), q = (float) (Math.PI * 2 * (i + 1) / n);
            quad(shade(c, 1f - (i % 3) * 0.14f), cos(p) * r, sin(p) * r, 0, cos(q) * r, sin(q) * r, 0, 0, 0, len, 0, 0, len);
        }
    }

    void ring(float r, float w, int c) {
        int n = 28;
        for (int i = 0; i < n; i++) {
            float p = (float) (Math.PI * 2 * i / n), q = (float) (Math.PI * 2 * (i + 1) / n);
            int col = i % 4 == 0 ? shade(c, 1.4f) : c;
            quad(col, cos(p) * r, 0, sin(p) * r, cos(p) * (r + w), 0, sin(p) * (r + w), cos(q) * (r + w), 0, sin(q) * (r + w), cos(q) * r, 0, sin(q) * r);
            quad(col, cos(p) * r, -w / 3, sin(p) * r, cos(p) * r, w / 3, sin(p) * r, cos(q) * r, w / 3, sin(q) * r, cos(q) * r, -w / 3, sin(q) * r);
        }
    }

    void bolt(float x0, float y0, float z0, float x1, float y1, float z1, float w, int c, int seed) {
        java.util.Random rnd = new java.util.Random(seed);
        float px = x0, py = y0, pz = z0;
        int n = 7;
        float j = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)) * 0.12f;
        for (int i = 1; i <= n; i++) {
            float f = (float) i / n;
            float k = i == n ? 0 : j;
            float x = x0 + (x1 - x0) * f + (rnd.nextFloat() - 0.5f) * 2 * k;
            float y = y0 + (y1 - y0) * f + (rnd.nextFloat() - 0.5f) * 2 * k;
            float z = z0 + (z1 - z0) * f + (rnd.nextFloat() - 0.5f) * 2 * k;
            quad(c, px - w, py, pz, px + w, py, pz, x + w, y, z, x - w, y, z);
            quad(c, px, py - w, pz, px, py + w, pz, x, y + w, z, x, y - w, z);
            px = x;
            py = y;
            pz = z;
        }
    }

    void push() {
        m.pushMatrix();
    }

    void pop() {
        m.popMatrix();
    }

    static float cos(float a) {
        return (float) Math.cos(a);
    }

    static float sin(float a) {
        return (float) Math.sin(a);
    }

    static int shade(int c, float k) {
        int r = Math.min(255, (int) ((c >> 16 & 255) * k));
        int g = Math.min(255, (int) ((c >> 8 & 255) * k));
        int b = Math.min(255, (int) ((c & 255) * k));
        return c & 0xFF000000 | r << 16 | g << 8 | b;
    }
}
