package com.graphics;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

/**
 * Game: clase principal del Flappy Bird mejorado.
 *
 * Mejoras respecto a la version base:
 *  - Texto real con STB TrueType (FontRenderer)
 *  - Sonido sintetizado (SoundManager)
 *  - Particulas de explosion al morir (ParticleSystem)
 *  - Animacion de muerte del pajaro (gira y cae)
 *  - Fondo nocturno con estrellas, luna y nubes oscuras (Background)
 *  - HUD con puntajes, nivel y ganador en texto legible
 *  - Indicador de silenciar (tecla M)
 *  - Ventana redimensionable que escala todo
 */
public class Game {

    private static final int WIN_W = 900;
    private static final int WIN_H = 700;

    private static final float BIRD1_X    = -0.45f;
    private static final float BIRD2_X    = -0.28f;
//3er pajaro
    private static final float BIRD3_X    = -0.11f;
    private static final float BIRD_START = 0.0f;

    // Dificultad
    private static final float VEL_BASE          = 0.62f;
    private static final float VEL_MAX           = 1.45f;
    private static final float VEL_INC           = 0.07f;
    private static final float SPAWN_BASE         = 1.50f;
    private static final float SPAWN_MIN          = 0.78f;
    private static final float SPAWN_DEC          = 0.08f;
    private static final int   PUNTOS_POR_NIVEL   = 3;
    private static final int   NIVEL_MAX          = 10;

    private long   window;
    private int    winW = WIN_W, winH = WIN_H;

    private Renderer       renderer;
    private FontRenderer   fontRenderer;
    private Background     background;
    private HUD            hud;
    private InputManager   input;
    private SoundManager   sound;
    private ParticleSystem particles;
//3er pajaro
    private Bird bird1, bird2, bird3;
    private final List<Pipe> pipes  = new ArrayList<>();
    private final Random     random = new Random();

    private enum Estado { INICIO, JUGANDO, GAME_OVER }
    private Estado estado = Estado.INICIO;
//3er pajaro
    private int   puntaje1, puntaje2, puntaje3, nivel;
    private float timerSpawn, velTuberias, tiempoSpawn;

    // Flags para emitir particulas solo una vez por muerte
    private boolean particle1Emitted = false;
    private boolean particle2Emitted = false;
//3er pajaro
    private boolean particle3Emitted = false;

    // =========================================================================
    public static void main(String[] args) { new Game().run(); }

    public void run() {
        init();
        resetGame();
        loop();
        cleanup();
    }

    // =========================================================================
    // Inicializacion
    // =========================================================================

    private void init() {
        if (!GLFW.glfwInit()) throw new IllegalStateException("GLFW init fallido");

        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE,   GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);

        window = GLFW.glfwCreateWindow(WIN_W, WIN_H, "Flappy Bird - Edicion Nocturna", 0, 0);
        if (window == 0) throw new RuntimeException("Ventana GLFW fallida");

        // Centrar ventana
        GLFWVidMode vid = GLFW.glfwGetVideoMode(GLFW.glfwGetPrimaryMonitor());
        if (vid != null) {
            GLFW.glfwSetWindowPos(window, (vid.width() - WIN_W) / 2, (vid.height() - WIN_H) / 2);
        }

        GLFW.glfwMakeContextCurrent(window);
        GLFW.glfwSwapInterval(1);
        GLFW.glfwShowWindow(window);
        GL.createCapabilities();

        // Callback de resize
        GLFW.glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
            GL11.glViewport(0, 0, w, h);
            winW = w; winH = h;
            fontRenderer.updateWindowSize(w, h);
            hud.updateWindowSize(w, h);
        });

        // Sonido (no bloquea si falla)
        sound = new SoundManager();

        // Renderer OpenGL
        renderer     = new Renderer();
        renderer.init();
        fontRenderer = new FontRenderer();
        fontRenderer.init(WIN_W, WIN_H);

        background = new Background();
        particles  = new ParticleSystem();
        hud        = new HUD(fontRenderer);
        input      = new InputManager(window);

        bird1 = new Bird(BIRD1_X, 1);
        bird2 = new Bird(BIRD2_X, 2);
//3er pajaro
        bird3 = new Bird(BIRD3_X, 3);
    }

    // =========================================================================
    // Reset
    // =========================================================================

    private void resetGame() {
        bird1.reset(BIRD_START);
        bird2.reset(BIRD_START);
//3er pajaro
        bird3.reset(BIRD_START);
        pipes.clear();
        particles.clear();
        puntaje1  = 0; 
        puntaje2 = 0; 
//3er pajaro
        puntaje3 = 0; 
        nivel = 1;
        timerSpawn = 0f;
        velTuberias = VEL_BASE;
        tiempoSpawn = SPAWN_BASE;
        particle1Emitted = false;
        particle2Emitted = false;
//3er pajaro
        particle3Emitted = false;
        estado = Estado.INICIO;
        actualizarTitulo();
    }

    // =========================================================================
    // Bucle principal
    // =========================================================================

    private void loop() {
        float ultimo = (float) GLFW.glfwGetTime();
        while (!GLFW.glfwWindowShouldClose(window)) {
            float ahora = (float) GLFW.glfwGetTime();
            float dt    = Math.min(ahora - ultimo, 0.033f);
            ultimo = ahora;

            procesarInput();
            actualizar(dt);
            render();

            GLFW.glfwSwapBuffers(window);
            GLFW.glfwPollEvents();
        }
    }

    // =========================================================================
    // Input
    // =========================================================================

    private void procesarInput() {
        if (input.escPressed()) { GLFW.glfwSetWindowShouldClose(window, true); return; }

        // Tecla M: silenciar
        if (input.mutePressed()) {
            sound.toggleMute();
        }

        switch (estado) {
            case INICIO -> {
                if (input.player1Jumped()) { estado = Estado.JUGANDO; bird1.jump(); sound.playJump(); }
                if (input.player2Jumped()) { estado = Estado.JUGANDO; bird2.jump(); sound.playJump(); }
        //3er pajaro
                if (input.player3Jumped()) { estado = Estado.JUGANDO; bird3.jump(); sound.playJump(); }
            }
            case JUGANDO -> {
                if (input.player1Jumped() && bird1.isAlive()) { bird1.jump(); sound.playJump(); }
                if (input.player2Jumped() && bird2.isAlive()) { bird2.jump(); sound.playJump(); }
        //3er pajaro
                if (input.player3Jumped() && bird3.isAlive()) { bird3.jump(); sound.playJump(); }
            }
            case GAME_OVER -> {
        //3er pajaro
                if (input.player1Jumped() || input.player2Jumped() || input.player3Jumped() || input.resetPressed()) {
                    resetGame();
                }
            }
        }
        input.poll();
    }

    // =========================================================================
    // Logica
    // =========================================================================

    //

    private void actualizar(float dt) {
        hud.update(dt);
        background.update(dt);
        particles.update(dt);

        if (estado != Estado.JUGANDO) return;

        // Actualizar pajaros
        if (bird1.isAlive()) bird1.update(dt);
        else if (bird1.isDying()) bird1.update(dt);

        if (bird2.isAlive()) bird2.update(dt);
        else if (bird2.isDying()) bird2.update(dt);
//3er pajaro
        if (bird3.isAlive()) bird3.update(dt);
        else if (bird3.isDying()) bird3.update(dt);

        // Colision con bordes de pantalla
        if (bird1.isAlive() && bird1.fuera()) matarPajaro(bird1, 1);
        if (bird2.isAlive() && bird2.fuera()) matarPajaro(bird2, 2);
//3er pajaro
        if (bird3.isAlive() && bird3.fuera()) matarPajaro(bird3, 3);

        // Spawn tuberias
        timerSpawn += dt;
        if (timerSpawn >= tiempoSpawn) {
            timerSpawn = 0f;
            float gapY = Pipe.GAP_MIN_CENTRO + random.nextFloat() * (Pipe.GAP_MAX_CENTRO - Pipe.GAP_MIN_CENTRO);
            pipes.add(new Pipe(1.25f, gapY));
        }

        if (bird1.isAlive() && puntaje1 >= Bird.LIMIT_PIPES) matarPajaro(bird1, 1);
        if (bird2.isAlive() && puntaje2 >= Bird.LIMIT_PIPES) matarPajaro(bird2, 2);
        if (bird3.isAlive() && puntaje3 >= Bird.LIMIT_PIPES) matarPajaro(bird3, 3);

        // Tuberias
        Iterator<Pipe> it = pipes.iterator();
        while (it.hasNext()) {
            Pipe p = it.next();
            p.x -= velTuberias * dt;

            // Puntuacion
            if (!p.puntuada) {
                boolean b1 = p.x + Pipe.ANCHO * 0.5f < BIRD1_X;
                boolean b2 = p.x + Pipe.ANCHO * 0.5f < BIRD2_X;
    //3er pajaro
                boolean b3 = p.x + Pipe.ANCHO * 0.5f < BIRD3_X;
                if (b1 && b2 && b3) {
                    p.puntuada = true;
                    int prevNivel = nivel;
                    if (bird1.isAlive()) puntaje1++;
                    if (bird2.isAlive()) puntaje2++;
    //3er pajaro
                    if (bird3.isAlive()) puntaje3++;
                    actualizarNivel();
                    if (nivel != prevNivel) sound.playLevelUp();
                    else sound.playPoint();
                    actualizarTitulo();
                }
            }

            // Colisiones con tuberias

            if (bird1.isAlive() && p.colisiona(bird1.getX(), bird1.getY())) 
                matarPajaro(bird1, 1);
            if (bird2.isAlive() && p.colisiona(bird2.getX(), bird2.getY())) 
                matarPajaro(bird2, 2);
    //3er pajaro
            if (bird3.isAlive() && p.colisiona(bird3.getX(), bird3.getY())) 
                matarPajaro(bird3, 3);

            if (p.x + Pipe.ANCHO * 0.5f < -1.3f) it.remove();
        }

        // Game over: ambos muertos y animacion terminada
        boolean b1Done = !bird1.isAlive() && !bird1.isDying();
        boolean b2Done = !bird2.isAlive() && !bird2.isDying();
    //3er pajaro
        boolean b3Done = !bird3.isAlive() && !bird3.isDying();
        if (b1Done && b2Done && b3Done) {
            estado = Estado.GAME_OVER;
            sound.playGameOver();
            actualizarTitulo();
        }
    }

/** Inicia la animacion de muerte y emite particulas. */
    private void matarPajaro(Bird bird, int num) {
        bird.startDeathAnimation();
        sound.playDie();
// Emitir particulas en la posicion actual del pajaro
        if (num == 1 && !particle1Emitted) {
            particles.emit(bird.getX(), bird.getY(), bird.baseR, bird.baseG, bird.baseB, 30);
            particle1Emitted = true;
        } else if (num == 2 && !particle2Emitted) {
            particles.emit(bird.getX(), bird.getY(), bird.baseR, bird.baseG, bird.baseB, 30);
            particle2Emitted = true;
//3er pajaro
        }else if (num == 3 && !particle3Emitted) {
            particles.emit(bird.getX(), bird.getY(), bird.baseR, bird.baseG, bird.baseB, 30);
            particle3Emitted = true;
        }
    }

    // =========================================================================
    // Dificultad
    // =========================================================================

    private void actualizarNivel() {
        int aux = Math.max(puntaje1, puntaje2);
        int mejor = Math.max(aux, puntaje3);
        int nuevoNivel = Math.min(NIVEL_MAX, 1 + mejor / PUNTOS_POR_NIVEL);
        if (nuevoNivel != nivel) {
            nivel = nuevoNivel;
            velTuberias = Math.min(VEL_MAX,   VEL_BASE  + (nivel - 1) * VEL_INC);
            tiempoSpawn = Math.max(SPAWN_MIN, SPAWN_BASE - (nivel - 1) * SPAWN_DEC);
        }
    }

    // =========================================================================
    // Render
    // =========================================================================

    private void render() {
        GL11.glClearColor(0.02f, 0.03f, 0.12f, 1.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);

        renderer.begin();

        // 1. Fondo nocturno
        background.draw(renderer);

        // 2. Tuberias
        for (Pipe p : pipes) p.draw(renderer);

        // 3. Particulas (detras de los pajaros)
        //particles.draw(renderer);
 
        // 4. Pajaros
        bird1.draw(renderer);
        bird2.draw(renderer);
//3er pajaro
        bird3.draw(renderer);

        // 5. HUD de puntaje
        hud.drawPlayerPanel(renderer, -1, puntaje1, bird1.isAlive() || bird1.isDying(),
                            0.98f, 0.85f, 0.20f);
        hud.drawPlayerPanel(renderer,  1, puntaje2, bird2.isAlive() || bird2.isDying(),
                            0.25f, 0.65f, 1.00f);
//3er pajaro
        hud.drawPlayerPanel(renderer, 0, puntaje3, bird3.isAlive() || bird3.isDying(),
                            0.20f, 0.90f, 0.45f);  

        //hud.drawPlayerPanel(renderer,  0, puntaje3, bird3.isAlive() || bird3.isDying(),
                            //0.20f, 0.90f, 0.45f);

        // 6. Barra de nivel
        if (estado != Estado.INICIO) {
            hud.drawLevelBar(renderer, nivel, NIVEL_MAX);
        }

        // 7. Indicador de mute
        hud.drawMuteIndicator(renderer, sound.isMuted());

        // 8. Overlays de estado
        if (estado == Estado.INICIO)     hud.drawStartScreen(renderer);
        else if (estado == Estado.GAME_OVER) hud.drawGameOver(renderer, puntaje1, puntaje2, puntaje3);
    }

    // =========================================================================
    // Titulo
    // =========================================================================

    private void actualizarTitulo() {
        String t = switch (estado) {
            case INICIO    -> "Flappy Bird Nocturno | SPACE=J1  W=J2  M=Mute  ESC=Salir";
            case JUGANDO   -> String.format("Flappy Bird | J1:%d  J2:%d j3:%d | Nivel %d | Vel:%.2f", puntaje1, puntaje2, puntaje3, nivel, velTuberias);
            case GAME_OVER -> String.format("GAME OVER | J1:%d  J2:%d j3:%d | SPACE o R para reiniciar", puntaje1, puntaje2, puntaje3);
        };
        GLFW.glfwSetWindowTitle(window, t);
    }

    // =========================================================================
    // Limpieza
    // =========================================================================

    private void cleanup() {
        fontRenderer.cleanup();
        renderer.cleanup();
        sound.shutdown();
        GLFW.glfwDestroyWindow(window);
        GLFW.glfwTerminate();
    }
}
