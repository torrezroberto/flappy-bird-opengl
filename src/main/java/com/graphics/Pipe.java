package com.graphics;

public class Pipe {

    public static final float ANCHO     = 0.18f;
    public static final float GAP_ALTO  = 0.44f;
    public static final float GAP_MIN_CENTRO = -0.38f;
    public static final float GAP_MAX_CENTRO =  0.38f;

    public float   x;
    public float   gapCentroY;
    public boolean puntuada;

    public Pipe(float x, float gapCentroY) {
        this.x = x; this.gapCentroY = gapCentroY; this.puntuada = false;
    }

    public boolean colisiona(float birdX, float birdY) {
        float bL = birdX - Bird.ANCHO * 0.48f, bR = birdX + Bird.ANCHO * 0.48f;
        float bB = birdY - Bird.ALTO  * 0.48f, bT = birdY + Bird.ALTO  * 0.48f;
        float pL = x - ANCHO * 0.5f,           pR = x + ANCHO * 0.5f;
        if (bR <= pL || bL >= pR) return false;
        float gT = gapCentroY + GAP_ALTO * 0.5f;
        float gB = gapCentroY - GAP_ALTO * 0.5f;
        return bT > gT || bB < gB;
    }

    public void draw(Renderer ren) {
        float gapTop    = gapCentroY + GAP_ALTO * 0.5f;
        float gapBottom = gapCentroY - GAP_ALTO * 0.5f;

        // Tuberia superior
        float hSup = 1.0f - gapTop;
        if (hSup > 0f) {
            float cySup = gapTop + hSup * 0.5f;
            // Cuerpo principal verde oscuro (noche)
            ren.rect(x, cySup, ANCHO, hSup, 0.10f, 0.48f, 0.15f);
            // Reflejo lateral izquierdo
            ren.rect(x - ANCHO * 0.36f, cySup, ANCHO * 0.12f, hSup, 0.15f, 0.60f, 0.20f);
            // Sombra lateral derecha
            ren.rect(x + ANCHO * 0.40f, cySup, ANCHO * 0.08f, hSup, 0.06f, 0.30f, 0.09f);
            // Capitel (borde del gap)
            ren.rect(x, gapTop - 0.012f, ANCHO * 1.18f, 0.044f, 0.08f, 0.40f, 0.12f);
            // Brillo del capitel
            ren.rect(x - ANCHO * 0.40f, gapTop - 0.012f, ANCHO * 0.20f, 0.044f, 0.14f, 0.55f, 0.18f);
        }

        // Tuberia inferior
        float hInf = gapBottom + 1.0f;
        if (hInf > 0f) {
            float cyInf = -1.0f + hInf * 0.5f;
            ren.rect(x, cyInf, ANCHO, hInf, 0.10f, 0.48f, 0.15f);
            ren.rect(x - ANCHO * 0.36f, cyInf, ANCHO * 0.12f, hInf, 0.15f, 0.60f, 0.20f);
            ren.rect(x + ANCHO * 0.40f, cyInf, ANCHO * 0.08f, hInf, 0.06f, 0.30f, 0.09f);
            ren.rect(x, gapBottom + 0.012f, ANCHO * 1.18f, 0.044f, 0.08f, 0.40f, 0.12f);
            ren.rect(x - ANCHO * 0.40f, gapBottom + 0.012f, ANCHO * 0.20f, 0.044f, 0.14f, 0.55f, 0.18f);
        }
    }
}
