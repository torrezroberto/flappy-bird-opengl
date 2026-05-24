package com.graphics;

/**
 * Background: fondo nocturno animado.
 *
 * Capas (de atras hacia adelante):
 *  1. Cielo nocturno (azul muy oscuro)
 *  2. Luna llena (circulo amarillo palido con craters)
 *  3. Estrellas parpadeantes (puntos blancos de tamano variable)
 *  4. Montanas lejanas (siluetas azul oscuro)
 *  5. Montanas cercanas (siluetas negras)
 *  6. Nubes nocturnas (elipses gris oscuro con parallax)
 *  7. Suelo (franja oscura con cesped tenue)
 */
public class Background {

    // Nubes nocturnas
    private final float[] cloudX  = {-0.8f, -0.1f, 0.5f, 1.1f};
    private final float[] cloudY  = { 0.65f,  0.55f, 0.72f, 0.48f};
    private final float[] cloudSz = { 0.14f,  0.10f, 0.16f, 0.11f};
    private static final float CLOUD_SPEED = 0.05f;

    // Estrellas
    private final float[] starX, starY, starPhase, starSize;
    private static final int NUM_STARS = 60;

    // Luna
    private static final float LUNA_X = 0.65f;
    private static final float LUNA_Y = 0.75f;
    private static final float LUNA_R = 0.09f;

    public Background() {
        starX     = new float[NUM_STARS];
        starY     = new float[NUM_STARS];
        starPhase = new float[NUM_STARS];
        starSize  = new float[NUM_STARS];
        java.util.Random rnd = new java.util.Random(42);
        for (int i = 0; i < NUM_STARS; i++) {
            starX[i]     = -1.0f + rnd.nextFloat() * 2.0f;
            starY[i]     = 0.10f + rnd.nextFloat() * 0.85f;
            starPhase[i] = rnd.nextFloat() * (float)(2 * Math.PI);
            starSize[i]  = 0.006f + rnd.nextFloat() * 0.010f;
        }
    }

    public void update(float dt) {
        for (int i = 0; i < cloudX.length; i++) {
            cloudX[i] -= CLOUD_SPEED * dt;
            if (cloudX[i] < -1.4f) cloudX[i] = 1.4f;
        }
        // Actualizar fase de parpadeo de estrellas
        for (int i = 0; i < NUM_STARS; i++) {
            starPhase[i] += dt * (0.8f + i % 3 * 0.4f);
        }
    }

    public void draw(Renderer ren) {
        dibujarCielo(ren);
        dibujarLuna(ren);
        dibujarEstrellas(ren);
        dibujarMontanasLejanas(ren);
        dibujarMontanasCercanas(ren);
        dibujarNubes(ren);
        dibujarSuelo(ren);
    }

    private void dibujarCielo(Renderer ren) {
        // Cielo superior: azul marino muy oscuro
        ren.rect(0f,  0.5f, 2f, 1.0f, 0.02f, 0.03f, 0.12f);
        // Horizonte: ligeramente mas claro
        ren.rect(0f, -0.2f, 2f, 0.6f, 0.04f, 0.05f, 0.18f);
    }

    private void dibujarLuna(Renderer ren) {
        // Halo suave alrededor de la luna
        ren.circle(LUNA_X, LUNA_Y, LUNA_R * 1.35f, LUNA_R * 1.35f, 20,
                   0.18f, 0.20f, 0.35f);
        // Luna principal (blanco amarillento)
        ren.circle(LUNA_X, LUNA_Y, LUNA_R, LUNA_R, 20,
                   0.92f, 0.90f, 0.72f);
        // Craters (circulos mas oscuros sobre la luna)
        ren.circle(LUNA_X - 0.03f, LUNA_Y + 0.02f, 0.018f, 0.018f, 10,
                   0.78f, 0.76f, 0.58f);
        ren.circle(LUNA_X + 0.04f, LUNA_Y - 0.03f, 0.012f, 0.012f, 10,
                   0.78f, 0.76f, 0.58f);
        ren.circle(LUNA_X + 0.01f, LUNA_Y + 0.04f, 0.009f, 0.009f, 8,
                   0.78f, 0.76f, 0.58f);
    }

    private void dibujarEstrellas(Renderer ren) {
        for (int i = 0; i < NUM_STARS; i++) {
            // Parpadeo: brillo oscila con seno
            float bright = 0.55f + 0.45f * (float) Math.sin(starPhase[i]);
            float sz = starSize[i] * (0.7f + 0.3f * bright);
            ren.circle(starX[i], starY[i], sz, sz, 6,
                       bright, bright, bright * 0.9f + 0.1f);
        }
    }

    private void dibujarMontanasLejanas(Renderer ren) {
        // Siluetas azul oscuro (lejanas)
        float r = 0.08f, g = 0.10f, b = 0.22f;
        montania(ren, -0.75f, -0.52f, 0.55f, 0.58f, r, g, b);
        montania(ren, -0.10f, -0.52f, 0.60f, 0.65f, r, g, b);
        montania(ren,  0.55f, -0.52f, 0.50f, 0.57f, r, g, b);
        montania(ren,  1.05f, -0.52f, 0.42f, 0.52f, r, g, b);
    }

    private void dibujarMontanasCercanas(Renderer ren) {
        // Siluetas casi negras (cercanas)
        float r = 0.04f, g = 0.05f, b = 0.08f;
        montania(ren, -0.65f, -0.58f, 0.42f, 0.44f, r, g, b);
        montania(ren,  0.15f, -0.58f, 0.52f, 0.50f, r, g, b);
        montania(ren,  0.80f, -0.58f, 0.40f, 0.42f, r, g, b);
    }

    private void montania(Renderer ren, float cx, float baseY,
                          float halfW, float height,
                          float r, float g, float b) {
        ren.triangle(cx - halfW, baseY, cx + halfW, baseY,
                     cx, baseY + height, r, g, b);
    }

    private void dibujarNubes(Renderer ren) {
        for (int i = 0; i < cloudX.length; i++) {
            float cx = cloudX[i], cy = cloudY[i], s = cloudSz[i];
            // Nubes grises oscuras (noche)
            ren.circle(cx,          cy,          s * 1.0f, s * 0.50f, 12, 0.18f, 0.20f, 0.30f);
            ren.circle(cx + s*0.7f, cy + s*0.1f, s * 0.65f, s * 0.40f, 10, 0.18f, 0.20f, 0.30f);
            ren.circle(cx - s*0.6f, cy + s*0.1f, s * 0.60f, s * 0.38f, 10, 0.18f, 0.20f, 0.30f);
        }
    }

    private void dibujarSuelo(Renderer ren) {
        // Tierra oscura
        ren.rect(0f, -0.95f, 2f, 0.10f, 0.06f, 0.08f, 0.06f);
        // Cesped nocturno (verde muy oscuro)
        ren.rect(0f, -0.90f, 2f, 0.018f, 0.08f, 0.18f, 0.08f);
    }
}
