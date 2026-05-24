package com.graphics;

import javax.sound.sampled.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * SoundManager: genera y reproduce sonidos sintetizados con javax.sound.sampled.
 *
 * No requiere archivos de audio externos; todos los sonidos se generan
 * programaticamente como ondas sinusoidales, cuadradas y de ruido blanco.
 *
 * Sonidos disponibles:
 *  - JUMP:    tono corto ascendente (salto del pajaro)
 *  - POINT:   acorde corto agudo (punto anotado)
 *  - DIE:     descenso cromático con ruido (colision/muerte)
 *  - GAMEOVER: secuencia descendente mas larga
 *  - LEVEL_UP: tono ascendente de dos notas (subida de nivel)
 */
public class SoundManager {

    private static final int SAMPLE_RATE = 44100;
    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "sound");
        t.setDaemon(true);
        return t;
    });

    private boolean muted = false;

    public void playJump()     { play(genJump()); }
    public void playPoint()    { play(genPoint()); }
    public void playDie()      { play(genDie()); }
    public void playGameOver() { play(genGameOver()); }
    public void playLevelUp()  { play(genLevelUp()); }

    public void toggleMute()   { muted = !muted; }
    public boolean isMuted()   { return muted; }

    // =========================================================================
    // Reproduccion asincrona
    // =========================================================================

    private void play(byte[] pcm) {
        if (muted || pcm == null) return;
        pool.submit(() -> {
            try {
                AudioFormat fmt = new AudioFormat(SAMPLE_RATE, 8, 1, true, false);
                DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
                if (!AudioSystem.isLineSupported(info)) return;
                SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
                line.open(fmt, 2048);
                line.start();
                line.write(pcm, 0, pcm.length);
                line.drain();
                line.close();
            } catch (Exception ignored) {}
        });
    }

    // =========================================================================
    // Generadores de ondas
    // =========================================================================

    /** Tono corto ascendente: salto */
    private byte[] genJump() {
        int dur = (int)(SAMPLE_RATE * 0.12f);
        byte[] buf = new byte[dur];
        for (int i = 0; i < dur; i++) {
            float t    = (float) i / SAMPLE_RATE;
            float freq = 520f + 280f * ((float) i / dur);
            float env  = (float) Math.exp(-t * 18);
            buf[i] = (byte)(80 * Math.sin(2 * Math.PI * freq * t) * env);
        }
        return buf;
    }

    /** Acorde agudo: punto anotado */
    private byte[] genPoint() {
        int dur = (int)(SAMPLE_RATE * 0.18f);
        byte[] buf = new byte[dur];
        float[] freqs = {880f, 1100f, 1320f};
        for (int i = 0; i < dur; i++) {
            float t   = (float) i / SAMPLE_RATE;
            float env = (float) Math.exp(-t * 12);
            double v  = 0;
            for (float f : freqs) v += Math.sin(2 * Math.PI * f * t);
            buf[i] = (byte)(30 * v * env);
        }
        return buf;
    }

    /** Descenso con ruido: colision */
    private byte[] genDie() {
        int dur = (int)(SAMPLE_RATE * 0.30f);
        byte[] buf = new byte[dur];
        java.util.Random rnd = new java.util.Random();
        for (int i = 0; i < dur; i++) {
            float t    = (float) i / SAMPLE_RATE;
            float freq = 400f - 300f * ((float) i / dur);
            float env  = (float) Math.exp(-t * 6);
            float tone = (float) Math.sin(2 * Math.PI * freq * t);
            float noise = (rnd.nextFloat() * 2 - 1) * 0.4f;
            buf[i] = (byte)(70 * (tone * 0.6f + noise) * env);
        }
        return buf;
    }

    /** Secuencia descendente: game over */
    private byte[] genGameOver() {
        float[] notes  = {523f, 415f, 330f, 262f};
        float[] durs   = {0.15f, 0.15f, 0.15f, 0.35f};
        int total = 0;
        for (float d : durs) total += (int)(SAMPLE_RATE * d);
        byte[] buf = new byte[total];
        int pos = 0;
        for (int n = 0; n < notes.length; n++) {
            int segLen = (int)(SAMPLE_RATE * durs[n]);
            for (int i = 0; i < segLen && pos < buf.length; i++, pos++) {
                float t   = (float) i / SAMPLE_RATE;
                float env = (float) Math.exp(-t * 8);
                buf[pos] = (byte)(75 * Math.sin(2 * Math.PI * notes[n] * t) * env);
            }
        }
        return buf;
    }

    /** Dos notas ascendentes: subida de nivel */
    private byte[] genLevelUp() {
        float[] notes = {660f, 880f};
        float[] durs  = {0.10f, 0.18f};
        int total = 0;
        for (float d : durs) total += (int)(SAMPLE_RATE * d);
        byte[] buf = new byte[total];
        int pos = 0;
        for (int n = 0; n < notes.length; n++) {
            int segLen = (int)(SAMPLE_RATE * durs[n]);
            for (int i = 0; i < segLen && pos < buf.length; i++, pos++) {
                float t   = (float) i / SAMPLE_RATE;
                float env = (float) Math.exp(-t * 10);
                buf[pos] = (byte)(80 * Math.sin(2 * Math.PI * notes[n] * t) * env);
            }
        }
        return buf;
    }

    public void shutdown() {
        pool.shutdownNow();
    }
}
