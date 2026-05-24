package com.graphics;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * ParticleSystem: gestiona particulas de explosion al morir un pajaro.
 *
 * Cada particula tiene:
 *  - Posicion (x, y)
 *  - Velocidad (vx, vy)
 *  - Vida restante (life) y vida total (maxLife)
 *  - Tamano
 *  - Color base (del pajaro que murio)
 *
 * Las particulas se desvanecen conforme su vida disminuye y caen
 * con una pequeña gravedad propia.
 */
public class ParticleSystem {

    private static class Particle {
        float x, y, vx, vy, life, maxLife, size;
        float r, g, b;

        Particle(float x, float y, float vx, float vy, float life,
                 float size, float r, float g, float b) {
            this.x = x; this.y = y;
            this.vx = vx; this.vy = vy;
            this.life = life; this.maxLife = life;
            this.size = size;
            this.r = r; this.g = g; this.b = b;
        }
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random();

    private static final float GRAVITY = -0.8f;

    /**
     * Emite una explosion de particulas en la posicion dada.
     *
     * @param cx, cy  centro de la explosion
     * @param r,g,b   color base del pajaro
     * @param count   cantidad de particulas
     */
    public void emit(float cx, float cy, float r, float g, float b, int count) {
        for (int i = 0; i < count; i++) {
            float angle = (float)(random.nextFloat() * 2 * Math.PI);
            float speed = 0.3f + random.nextFloat() * 0.8f;
            float vx    = (float) Math.cos(angle) * speed;
            float vy    = (float) Math.sin(angle) * speed;
            float life  = 0.5f + random.nextFloat() * 0.6f;
            float size  = 0.008f + random.nextFloat() * 0.018f;

            // Variacion de color: mezclar con blanco/naranja
            float cr = Math.min(1f, r + random.nextFloat() * 0.3f);
            float cg = Math.min(1f, g * (0.5f + random.nextFloat() * 0.5f));
            float cb = Math.min(1f, b * random.nextFloat());

            particles.add(new Particle(cx, cy, vx, vy, life, size, cr, cg, cb));
        }
    }

    /**
     * Actualiza la fisica de todas las particulas y elimina las muertas.
     */
    public void update(float dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.vy += GRAVITY * dt;
            p.x  += p.vx * dt;
            p.y  += p.vy * dt;
            p.life -= dt;
            if (p.life <= 0f) it.remove();
        }
    }

    /**
     * Dibuja todas las particulas vivas.
     * El alpha se simula reduciendo el brillo segun la vida restante.
     */
    public void draw(Renderer ren) {
        for (Particle p : particles) {
            float ratio = p.life / p.maxLife;   // 1.0 = recien nacida, 0.0 = muerta
            float bright = ratio * ratio;        // cuadratico: se desvanece rapido al final
            float sz = p.size * ratio;
            ren.circle(p.x, p.y, sz, sz, 6,
                       p.r * bright, p.g * bright, p.b * bright);
        }
    }

    public boolean hasParticles() {
        return !particles.isEmpty();
    }

    public void clear() {
        particles.clear();
    }
}
