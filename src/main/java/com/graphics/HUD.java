package com.graphics;

/**
 * HUD mejorado: usa FontRenderer para texto real y Renderer para decoraciones.
 *
 * Muestra:
 *  - Puntaje de cada jugador con numero real grande
 *  - Nombre del jugador (JUGADOR 1 / JUGADOR 2)
 *  - Barra de nivel con numero real
 *  - Pantalla de inicio con instrucciones de texto
 *  - Pantalla de GAME OVER con puntajes finales en texto
 *  - Indicador de MUTE
 */
public class HUD {

    private float flashTimer = 0f;
    private FontRenderer font;
    private int winW = 900, winH = 700;

    public HUD(FontRenderer font) {
        this.font = font;
    }

    public void updateWindowSize(int w, int h) {
        this.winW = w; this.winH = h;
    }

    public void update(float dt) {
        flashTimer += dt;
        if (flashTimer > 1.0f) flashTimer -= 1.0f;
    }

    // =========================================================================
    // Panel de puntaje durante la partida
    // =========================================================================

    public void drawPlayerPanel(Renderer ren, int side, int score, boolean alive,
                                float cr, float cg, float cb) {
        //float panelCX = side < 0 ? -0.82f : 0.82f;
        float panelCX = side < 0 ? -0.82f : side > 0 ? 0.82f : 0.00f;
        float panelCY = 0.82f;
        float br = alive ? 1.0f : 0.35f;

        // Fondo del panel semiopaco
        // ren.rect(panelCX, panelCY, 0.28f, 0.30f, 0.04f, 0.04f, 0.08f);

        // Franja de color del jugador
        //ren.rect(panelCX, panelCY + 0.108f, 0.24f, 0.034f,
                // cr * br, cg * br, cb * br);

        // Decoracion: mini circulo (simula el pajaro)
       // ren.circle(panelCX + 0.076f, panelCY + 0.108f, 0.016f, 0.016f, 10,
                  // cr * br, cg * br, cb * br);

        // Puntaje en texto grande
        String scoreStr = String.valueOf(score);
        float scoreScale = score >= 100 ? 0.95f : 1.15f;
        float px = winW * (panelCX * 0.5f + 0.5f);
        float py = winH * (1f - (panelCY + 0.025f) * 0.5f - 0.5f);
        font.drawCentered(scoreStr, px, py, scoreScale, cr * br, cg * br, cb * br);

        // Etiqueta "J1" o "J2" pequeña
        //String label = side < 0 ? "J1" : "J2";
        String label = side < 0 ? "J1" : side > 0 ? "J2" : "J3";
        float lpx = winW * (panelCX * 0.5f + 0.5f);
        float lpy = winH * (1f - (panelCY + 0.108f) * 0.5f - 0.5f) - 4;
        font.drawCentered(label, lpx, lpy, 0.45f, cr * br, cg * br, cb * br);

        // X roja si muerto
        if (!alive) {
            ren.rect(panelCX, panelCY + 0.108f, 0.06f, 0.008f, 0.85f, 0.15f, 0.15f);
            ren.rect(panelCX, panelCY + 0.108f, 0.008f, 0.06f, 0.85f, 0.15f, 0.15f);
        }
    }

    // =========================================================================
    // Barra de nivel
    // =========================================================================

    public void drawLevelBar(Renderer ren, int nivel, int maxNivel) {
        float bw = 0.50f, bh = 0.024f, by = 0.945f;

        // Fondo
        ren.rect(0f, by, bw, bh, 0.12f, 0.12f, 0.18f);

        // Relleno
        float fill = Math.min(1.0f, (float) nivel / maxNivel);
        float fw = bw * fill;
        float fx = -bw * 0.5f + fw * 0.5f;
        float r = Math.min(1.0f, fill * 2f);
        float g = Math.min(1.0f, 2f - fill * 2f);
        ren.rect(fx, by, fw, bh, r, g, 0.08f);

        // Marcas
        for (int n = 1; n < maxNivel; n++) {
            float mx = -bw * 0.5f + bw * n / maxNivel;
            ren.rect(mx, by, 0.003f, bh + 0.010f, 0.55f, 0.55f, 0.65f);
        }

        // Cursor triangular
        float cx2 = -bw * 0.5f + bw * fill;
        ren.triangle(cx2 - 0.011f, by + 0.002f,
                     cx2 + 0.011f, by + 0.002f,
                     cx2, by + 0.022f, 1f, 1f, 1f);

        // Texto "NIVEL X" a la derecha
        String lvlText = "NV " + nivel;
        float lpx = winW * (bw * 0.5f * 0.5f + 0.5f) + 30;
        float lpy = winH * (1f - by * 0.5f - 0.5f) + 8;
        font.drawText(lvlText, lpx, lpy, 0.50f, r, g, 0.20f);
    }

    // =========================================================================
    // Pantalla de inicio
    // =========================================================================

    public void drawStartScreen(Renderer ren) {
        // Panel central
        ren.rect(0f, 0.08f, 0.88f, 0.62f, 0.04f, 0.06f, 0.14f);

        // Borde luminoso del panel
        ren.rect(0f, 0.38f, 0.88f, 0.004f, 0.30f, 0.50f, 0.90f);
        ren.rect(0f, -0.22f, 0.88f, 0.004f, 0.30f, 0.50f, 0.90f);

        // Titulo "FLAPPY BIRD" en texto real grande
        float cx = winW * 0.5f;
        font.drawCentered("FLAPPY BIRD", cx, winH * 0.16f, 1.55f, 0.98f, 0.85f, 0.20f);

        // Subtitulo
        font.drawCentered("3 JUGADORES", cx, winH * 0.27f, 0.70f, 0.70f, 0.80f, 1.00f);

        // Separador
        ren.rect(0f, 0.05f, 0.80f, 0.003f, 0.25f, 0.35f, 0.55f);

        // Instrucciones J1
        float j1x = winW * 0.28f;
        font.drawCentered("JUGADOR 1", j1x, winH * 0.42f, 0.62f, 0.98f, 0.85f, 0.20f);
        drawMiniBird(ren, -0.28f, -0.02f, 0.98f, 0.85f, 0.20f);
        font.drawCentered("SPACE para saltar", j1x, winH * 0.52f, 0.48f, 0.75f, 0.75f, 0.75f);

        // Separador vertical
        //ren.rect(0.01f, -0.04f, 0.003f, 0.28f, 0.25f, 0.35f, 0.55f);

        // Instrucciones J2
        float j2x = winW * 0.45f;
        font.drawCentered("JUGADOR 2", j2x, winH * 0.42f, 0.62f, 0.56f, 0.65f, 1.00f);
        drawMiniBird(ren, 0.22f, -0.02f, 0.56f, 0.65f, 1.00f);
        font.drawCentered("W / Flecha arriba", j2x, winH * 0.52f, 0.48f, 0.75f, 0.75f, 0.75f);

        // Separador vertical
        //ren.rect(0.01f, -0.04f, 0.003f, 0.28f, 0.25f, 0.35f, 0.55f);

        // Instrucciones J3
        float j3x = winW * 0.72f;
        font.drawCentered("JUGADOR 3", j3x, winH * 0.42f, 0.62f, 0.25f, 0.45f, 1.80f);
        drawMiniBird(ren, 0.48f, -0.02f, 0.25f, 0.45f, 1.80f);
        font.drawCentered("Q", j3x, winH * 0.52f, 0.48f, 0.75f, 0.75f, 0.75f);
        
        // Separador inferior
        ren.rect(0f, -0.20f, 0.80f, 0.003f, 0.25f, 0.35f, 0.55f);

        // Instruccion parpadeo
        if (flashTimer < 0.55f) {
            font.drawCentered("Presiona SPACE o W o Q para comenzar", cx, winH * 0.73f,
                              0.58f, 0.90f, 0.90f, 0.40f);
        }

        // ESC para salir
        font.drawCentered("ESC = Salir   M = Silenciar", cx, winH * 0.82f,
                          0.42f, 0.50f, 0.50f, 0.60f);
    }

    // =========================================================================
    // Game Over
    // =========================================================================

    public void drawGameOver(Renderer ren, int score1, int score2, int score3) {
        // Fondo oscuro semi-transparente sobre toda la pantalla
        ren.rect(0f, 0f, 2f, 2f, 0.00f, 0.00f, 0.02f);  // casi negro
        // Panel central
        //ren.rect(0f, 0.08f, 0.90f, 0.72f, 0.05f, 0.04f, 0.10f);
        ren.rect(0f, 0.08f, 1.30f, 0.72f, 0.05f, 0.04f, 0.10f);

        // Franja roja superior
        ren.rect(0f, 0.395f, 0.86f, 0.075f, 0.65f, 0.08f, 0.08f);

        float cx = winW * 0.5f;

        // "GAME OVER" en texto real grande
        font.drawCentered("GAME OVER", cx, winH * 0.12f, 1.40f, 1.00f, 0.92f, 0.92f);

        // Separador
        ren.rect(0f, 0.22f, 0.82f, 0.003f, 0.25f, 0.25f, 0.35f);

        // --- Jugador 1 ---
        ren.rect(-0.22f, 0.10f, 0.38f, 0.26f, 0.08f, 0.07f, 0.04f);
        ren.rect(-0.22f, 0.22f, 0.36f, 0.003f, 0.90f, 0.78f, 0.10f);

        float j1x = winW * 0.28f;
        drawMiniBird(ren, -0.35f, 0.175f, 0.98f, 0.85f, 0.20f);
        font.drawCentered("JUGADOR 1", j1x, winH * 0.35f, 0.52f, 0.98f, 0.85f, 0.20f);
        font.drawCentered(String.valueOf(score1), j1x, winH * 0.44f, 1.60f, 0.98f, 0.85f, 0.20f);
        font.drawCentered("pts", j1x, winH * 0.57f, 0.48f, 0.70f, 0.65f, 0.30f);

        // Separador vertical
        ren.rect(0.02f, 0.10f, 0.003f, 0.26f, 0.25f, 0.25f, 0.35f);

        // --- Jugador 2 ---
        ren.rect(0.24f, 0.10f, 0.38f, 0.26f, 0.04f, 0.06f, 0.10f);
        ren.rect(0.24f, 0.22f, 0.36f, 0.003f, 0.15f, 0.55f, 0.90f);

        float j2x = winW * 0.72f;
        drawMiniBird(ren, 0.10f, 0.175f, 0.25f, 0.65f, 1.00f);
        font.drawCentered("JUGADOR 2", j2x, winH * 0.35f, 0.52f, 0.25f, 0.65f, 1.00f);
        font.drawCentered(String.valueOf(score2), j2x, winH * 0.44f, 1.60f, 0.25f, 0.65f, 1.00f);
        font.drawCentered("pts", j2x, winH * 0.57f, 0.48f, 0.20f, 0.45f, 0.75f);

        // Separador vertical J2-J3
        ren.rect(0.40f, 0.10f, 0.003f, 0.26f, 0.25f, 0.25f, 0.35f);

        // --- Jugador 3 ---
        ren.rect(0.56f, 0.10f, 0.38f, 0.26f, 0.04f, 0.10f, 0.06f);
        ren.rect(0.56f, 0.22f, 0.36f, 0.003f, 0.20f, 0.90f, 0.45f);  // verde

        float j3x = winW * 0.86f;
        drawMiniBird(ren, 0.42f, 0.175f, 0.20f, 0.90f, 0.45f);  // mini-pájaro verde
        font.drawCentered("JUGADOR 3", j3x, winH * 0.35f, 0.52f, 0.20f, 0.90f, 0.45f);
        font.drawCentered(String.valueOf(score3), j3x, winH * 0.44f, 1.60f, 0.20f, 0.90f, 0.45f);
        font.drawCentered("pts", j3x, winH * 0.57f, 0.48f, 0.15f, 0.65f, 0.35f);

        // Ganador
        ren.rect(0f, -0.18f, 0.82f, 0.003f, 0.25f, 0.25f, 0.35f);

        int maxScore = Math.max(score1, Math.max(score2, score3));
        String winner;
        float wr, wg, wb;
        if (score1 == maxScore && score1 > score2 && score1 > score3) {
            winner = "GANA JUGADOR 1!";
            wr = 0.98f;
            wg = 0.85f;
            wb = 0.20f; // amarillo
        } else if (score2 == maxScore && score2 > score1 && score2 > score3) {
            winner = "GANA JUGADOR 2!";
            wr = 0.25f;
            wg = 0.65f;
            wb = 1.00f; // azul
        } else if (score3 == maxScore && score3 > score1 && score3 > score2) {
            winner = "GANA JUGADOR 3!";
            wr = 0.20f;
            wg = 0.90f;
            wb = 0.45f; // verde
        } else {
            winner = "EMPATE!";
            wr = 0.70f;
            wg = 0.70f;
            wb = 0.70f;
        }

        font.drawCentered(winner, cx, winH * 0.66f, 0.80f, wr, wg, wb);

        // Boton reiniciar parpadeante
        if (flashTimer < 0.55f) {
            ren.rect(0f, -0.30f, 0.60f, 0.065f, 0.10f, 0.42f, 0.14f);
            font.drawCentered("SPACE / R = Reiniciar", cx, winH * 0.77f,
                              0.55f, 0.65f, 1.00f, 0.65f);
        }
    }

    // =========================================================================
    // Indicador mute
    // =========================================================================

    public void drawMuteIndicator(Renderer ren, boolean muted) {
        float mx = 0.88f, my = -0.88f;
        ren.rect(mx, my, 0.16f, 0.065f, 0.06f, 0.06f, 0.10f);
        String label = muted ? "M: MUTE" : "M: SONIDO";
        float px = winW * (mx * 0.5f + 0.5f);
        float py = winH * (1f - my * 0.5f - 0.5f) - 4;
        float r = muted ? 0.65f : 0.50f;
        float g = muted ? 0.30f : 0.85f;
        float b = muted ? 0.30f : 0.50f;
        font.drawCentered(label, px, py, 0.38f, r, g, b);
    }

    // =========================================================================
    // Helper mini pajaro
    // =========================================================================

    private void drawMiniBird(Renderer ren, float cx, float cy, float r, float g, float b) {
        float s = 0.038f;
        ren.circle(cx, cy, s, s * 0.85f, 10, r, g, b);
        ren.circle(cx - s * 0.08f, cy + s * 0.15f, s * 0.30f, s * 0.15f, 8,
                   Math.min(1f, r + 0.3f), Math.min(1f, g + 0.3f), Math.min(1f, b + 0.3f));
        ren.triangle(cx + s, cy + s * 0.15f, cx + s, cy - s * 0.15f,
                     cx + s * 1.5f, cy, r * 0.8f, g * 0.55f, b * 0.15f);
        ren.circle(cx + s * 0.38f, cy + s * 0.32f, s * 0.20f, s * 0.20f, 8, 1f, 1f, 1f);
        ren.circle(cx + s * 0.46f, cy + s * 0.32f, s * 0.10f, s * 0.10f, 6, 0.05f, 0.05f, 0.05f);
    }
}
