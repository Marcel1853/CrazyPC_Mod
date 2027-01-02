package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.marcel1853.crazypc.holo.HoloShape;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.List;

/** Leuchtende Flächen eines Hologramms, einmal berechnet und dann jedes Bild nur noch gezeichnet. Einheit: Felder (16 je Seite). */
final class HoloMesh {
    private static final float THIN = 0.09f;
    private static final int EDGE = 0xD8, FILL = 0x50, SEGMENTS = 20, STACKS = 8;

    /** Kanten mit vier Seiten, Kanten für die Ferne aus zwei gekreuzten Flächen, gefüllte Flächen. */
    final Faces edges = new Faces(), farEdges = new Faces(), fills = new Faces();

    /** Viele Flächen in einem Feld: je Ecke x, y, z, je Fläche eine Farbe. */
    static final class Faces {
        private float[] points = new float[256];
        private int[] colors = new int[24];
        private int corners;

        boolean isEmpty() {
            return corners == 0;
        }

        private void quad(int argb, float... p) {
            if ((corners + 4) * 3 > points.length) {
                points = Arrays.copyOf(points, points.length * 2);
                colors = Arrays.copyOf(colors, points.length / 12 + 1);
            }
            System.arraycopy(p, 0, points, corners * 3, 12);
            colors[corners >> 2] = argb;
            corners += 4;
        }

        /** {@code glow} von 0 bis 1 lässt es leicht atmen. */
        void draw(PoseStack.Pose m, VertexConsumer buf, float glow) {
            for (int i = 0; i < corners; i += 4) {
                int c = colors[i >> 2], argb = (int) ((c >>> 24) * glow) << 24 | c & 0xFFFFFF;
                for (int k = i * 3, end = k + 12; k < end; k += 3) buf.addVertex(m, points[k], points[k + 1], points[k + 2]).setColor(argb);
            }
        }
    }

    HoloMesh(List<HoloShape> shapes) {
        for (HoloShape s : shapes) add(s);
    }

    private void add(HoloShape s) {
        switch (s.kind()) {
            case HoloShape.FRAME, HoloShape.BOX -> box(s);
            case HoloShape.RING -> rings(s);
            case HoloShape.BALL -> ball(s);
            case HoloShape.LINE -> bar(s.x(), s.y(), s.z(), s.x() + s.a(), s.y() + s.b(), s.z() + s.c(), s.color());
            default -> {   // Text und Blöcke zeichnet der HoloRenderer
            }
        }
    }

    private void box(HoloShape s) {
        float x0 = s.x() - s.a() / 2, x1 = x0 + s.a(), y0 = s.y() - s.b() / 2, y1 = y0 + s.b(), z0 = s.z() - s.c() / 2, z1 = z0 + s.c();
        if (s.kind() == HoloShape.BOX) cuboid(x0, y0, z0, x1, y1, z1, FILL << 24 | s.color());
        for (int i = 0; i < 4; i++) {
            float y = (i & 1) == 0 ? y0 : y1, z = (i & 2) == 0 ? z0 : z1, x = (i & 1) == 0 ? x0 : x1, yy = (i & 2) == 0 ? y0 : y1;
            bar(x0, y, z, x1, y, z, s.color());
            bar(x, y0, z, x, y1, z, s.color());
            bar(x, yy, z0, x, yy, z1, s.color());
        }
    }

    private void cuboid(float x0, float y0, float z0, float x1, float y1, float z1, int c) {
        fills.quad(c, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        fills.quad(c, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        fills.quad(c, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        fills.quad(c, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        fills.quad(c, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        fills.quad(c, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    /** Dünner Balken zwischen zwei Punkten, von allen Seiten zu sehen. */
    private void bar(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        Vector3f d = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
        if (d.lengthSquared() < 1e-6f) return;
        d.normalize();
        Vector3f u = d.cross(Math.abs(d.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), new Vector3f()).normalize();
        Vector3f v = d.cross(u, new Vector3f()).normalize();
        for (Vector3f w : new Vector3f[]{u, v}) {
            float wx = w.x * THIN, wy = w.y * THIN, wz = w.z * THIN;
            farEdges.quad(EDGE << 24 | rgb, x0 + wx, y0 + wy, z0 + wz, x0 - wx, y0 - wy, z0 - wz, x1 - wx, y1 - wy, z1 - wz, x1 + wx, y1 + wy, z1 + wz);
        }
        float[] ax = {1, -1, -1, 1}, ay = {1, 1, -1, -1};
        for (int i = 0; i < 4; i++) {
            int k = i + 1 & 3;
            float px = (u.x * ax[i] + v.x * ay[i]) * THIN, py = (u.y * ax[i] + v.y * ay[i]) * THIN, pz = (u.z * ax[i] + v.z * ay[i]) * THIN;
            float qx = (u.x * ax[k] + v.x * ay[k]) * THIN, qy = (u.y * ax[k] + v.y * ay[k]) * THIN, qz = (u.z * ax[k] + v.z * ay[k]) * THIN;
            edges.quad(EDGE << 24 | rgb, x0 + px, y0 + py, z0 + pz, x0 + qx, y0 + qy, z0 + qz, x1 + qx, y1 + qy, z1 + qz, x1 + px, y1 + py, z1 + pz);
        }
    }

    /** Kugel nur aus Kanten: drei Ringe. */
    private void rings(HoloShape s) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS, b = Mth.TWO_PI * (i + 1) / SEGMENTS, r = s.a();
            float ca = Mth.cos(a) * r, sa = Mth.sin(a) * r, cb = Mth.cos(b) * r, sb = Mth.sin(b) * r;
            bar(s.x() + ca, s.y(), s.z() + sa, s.x() + cb, s.y(), s.z() + sb, s.color());
            bar(s.x() + ca, s.y() + sa, s.z(), s.x() + cb, s.y() + sb, s.z(), s.color());
            bar(s.x(), s.y() + ca, s.z() + sa, s.x(), s.y() + cb, s.z() + sb, s.color());
        }
    }

    private void ball(HoloShape s) {
        for (int j = 0; j < STACKS; j++) {
            float p = Mth.PI * j / STACKS - Mth.HALF_PI, q = Mth.PI * (j + 1) / STACKS - Mth.HALF_PI, r = s.a();
            float rp = Mth.cos(p) * r, yp = s.y() + Mth.sin(p) * r, rq = Mth.cos(q) * r, yq = s.y() + Mth.sin(q) * r;
            for (int i = 0; i < SEGMENTS; i++) {
                float a = Mth.TWO_PI * i / SEGMENTS, b = Mth.TWO_PI * (i + 1) / SEGMENTS, ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
                fills.quad(((i + j & 1) == 0 ? FILL + 0x28 : FILL) << 24 | s.color(), s.x() + cb * rp, yp, s.z() + sb * rp, s.x() + ca * rp, yp, s.z() + sa * rp,
                        s.x() + ca * rq, yq, s.z() + sa * rq, s.x() + cb * rq, yq, s.z() + sb * rq);
            }
        }
    }
}
