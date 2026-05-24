package com.graphics;

import org.lwjgl.opengl.GL11;

/**
 * Bird: pajaro compuesto por figuras geometricas con animacion de muerte.
 *
 * Al morir, el pajaro gira y cae fuera de pantalla antes de desaparecer.
 * El ParticleSystem recibe la señal de explosion desde Game.java.
 */
public class Bird {

    private float x;
    private float y;
    private float velY;
    private boolean alive;

    // Estado de animacion de muerte
    private boolean dying      = false;  // esta en animacion de caida
    private boolean deadDone   = false;  // la animacion termino
    private float   deathAngle = 0f;     // angulo de rotacion (simulado con desplazamiento)
    private float   deathTimer = 0f;

    public static final float ANCHO = 0.10f;
    public static final float ALTO  = 0.10f;

//limite de pipes para morir
    public static final int LIMIT_PIPES = 3;
    private boolean diedByLimit = false;

    private static final float GRAVEDAD           = -1.9f;
    private static final float IMPULSO_SALTO      = 0.85f;
    private static final float VELOCIDAD_MAX_CAIDA = -1.8f;
    private static final float WING_SPEED          = 8.0f;

    private float wingAngle = 0f;

    private final float[] colorCuerpo;
    private final float[] colorPico;
    private final float[] colorAla;
    private final float[] colorCola;

    // Guardamos los colores base para el ParticleSystem
    public final float baseR, baseG, baseB;

    public Bird(float x, int player) {
        this.x = x;
        this.alive = true;

        if (player == 1) {
            colorCuerpo = new float[]{0.98f, 0.85f, 0.20f};
            colorPico   = new float[]{0.95f, 0.50f, 0.10f};
            colorAla    = new float[]{0.98f, 0.70f, 0.10f};
            colorCola   = new float[]{0.90f, 0.65f, 0.10f};
            baseR = 0.98f; baseG = 0.85f; baseB = 0.20f;
        } else if (player == 2) {
            colorCuerpo = new float[]{0.25f, 0.60f, 0.95f};
            colorPico   = new float[]{0.15f, 0.40f, 0.85f};
            colorAla    = new float[]{0.35f, 0.75f, 1.00f};
            colorCola   = new float[]{0.20f, 0.50f, 0.90f};
            baseR = 0.25f; baseG = 0.60f; baseB = 0.95f;
//3er pajaro
        }else if (player == 3) {
            colorCuerpo = new float[]{0.20f, 0.90f, 0.45f};  
            colorPico   = new float[]{0.10f, 0.65f, 0.30f};
            colorAla    = new float[]{0.35f, 1.00f, 0.60f};
            colorCola   = new float[]{0.15f, 0.75f, 0.40f};
            baseR = 0.20f; baseG = 0.90f; baseB = 0.45f;
        } else {
    // fallback para player > 3
            colorCuerpo = colorPico = colorAla = colorCola = new float[]{1f,1f,1f};
            baseR = baseG = baseB = 1f;
        }

    }

    public void update(float dt) {
        if (!alive && !dying) return;

        if (dying) {
            // Animacion de muerte: cae con gravedad aumentada y rota
            velY    += GRAVEDAD * -2.5f * dt;
            y       += velY * dt;
            deathAngle += 6.0f * dt;  // giro visual (simulado con tilt exagerado)
            deathTimer += dt;
            if (y < -1.3f || deathTimer > 1.5f) {
                dying    = false;
                deadDone = true;
            }
            return;
        }

        velY += GRAVEDAD * dt;
        if (velY < VELOCIDAD_MAX_CAIDA) velY = VELOCIDAD_MAX_CAIDA;
        y += velY * dt;
        wingAngle += WING_SPEED * dt;
        if (wingAngle > 2 * Math.PI) wingAngle -= (float)(2 * Math.PI);
    }

    public void jump() {
        if (alive && !dying) velY = IMPULSO_SALTO;
    }

    public boolean isDiedByLimit() { return diedByLimit; }

    /**
     * Inicia la animacion de muerte (caida giratoria).
     * Llamar en lugar de kill() cuando se quiere la animacion completa.
     */
    public void startDeathAnimation() {
        if (!alive) return;
        alive  = false;
        dying  = true;
        velY   = 0.15f;  // pequeño rebote inicial hacia arriba
        deathTimer = 0f;
    }

    public void kill() {
        alive    = false;
        dying    = false;
        deadDone = true;
    }

    public void reset(float startY) {
        diedByLimit = false;
        y          = startY;
        velY       = 0f;
        alive      = true;
        dying      = false;
        deadDone   = false;
        deathAngle = 0f;
        deathTimer = 0f;
        wingAngle  = 0f;
    }


    public boolean fuera() {
        return (y + ALTO * 0.5f >= 1.0f) || (y - ALTO * 0.5f <= -1.0f);
    }

    /** True si el pajaro no debe dibujarse ni colisionar mas */
    public boolean isDeadDone() { return deadDone; }

    public void draw(Renderer ren) {
        if (deadDone) return;

        if (dying) {
            // Durante la animacion de muerte: tilt exagerado y brillo reducido
            float br = 0.6f + 0.4f * (float)(deathTimer % 0.15f < 0.075f ? 1 : 0); // parpadeo
            drawBody(ren, y, -2.0f, br); // velY muy negativo = completamente bocabajo
            return;
        }

        if (!alive) return;
        drawBody(ren, y, velY, 1.0f);
    }

    private void drawBody(Renderer ren, float cy, float velY, float brightness) {
        float tilt = Math.max(-0.06f, Math.min(0.06f, velY * 0.025f));
        float bx = x, by = cy;

        // Cola
        ren.triangle(
            bx - ANCHO * 0.45f, by + ALTO * 0.20f,
            bx - ANCHO * 0.45f, by - ALTO * 0.20f,
            bx - ANCHO * 0.75f, by + tilt * 2f,
            colorCola[0]*brightness, colorCola[1]*brightness, colorCola[2]*brightness);

        // Cuerpo
        ren.circle(bx, by, ANCHO*0.55f, ALTO*0.50f, 20,
            colorCuerpo[0]*brightness, colorCuerpo[1]*brightness, colorCuerpo[2]*brightness);

        // Ala animada
        float wingOffset = (float) Math.sin(wingAngle) * ALTO * 0.18f;
        ren.circle(bx - ANCHO*0.08f, by + wingOffset, ANCHO*0.30f, ALTO*0.14f, 12,
            colorAla[0]*brightness, colorAla[1]*brightness, colorAla[2]*brightness);

        // Brillo del cuerpo (circulo blanco semi-transparente)
        ren.circle(bx - ANCHO*0.10f, by + ALTO*0.15f, ANCHO*0.18f, ALTO*0.12f, 10,
            Math.min(1f, colorCuerpo[0]*brightness + 0.35f),
            Math.min(1f, colorCuerpo[1]*brightness + 0.35f),
            Math.min(1f, colorCuerpo[2]*brightness + 0.35f));

        // Pico
        float pBx = bx + ANCHO*0.50f + tilt;
        ren.triangle(
            pBx, by + ALTO*0.10f,
            pBx, by - ALTO*0.10f,
            pBx + ANCHO*0.28f, by + tilt,
            colorPico[0]*brightness, colorPico[1]*brightness, colorPico[2]*brightness);

        // Ojo blanco
        float eyeX = bx + ANCHO*0.22f, eyeY = by + ALTO*0.20f + tilt*0.5f;
        float eyeR = ANCHO*0.12f;
        ren.circle(eyeX, eyeY, eyeR, eyeR, 12, 1f, 1f, 1f);
        // Pupila
        ren.circle(eyeX + eyeR*0.25f, eyeY, eyeR*0.55f, eyeR*0.55f, 10, 0.05f, 0.05f, 0.05f);
        // Reflejo del ojo
        ren.circle(eyeX + eyeR*0.10f, eyeY + eyeR*0.25f, eyeR*0.22f, eyeR*0.22f, 6, 1f, 1f, 1f);
    }

    public float getX()      { return x; }
    public float getY()      { return y; }
    public float getVelY()   { return velY; }
    public boolean isAlive() { return alive; }
    public boolean isDying() { return dying; }
}
