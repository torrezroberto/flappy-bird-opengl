package com.graphics;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.*;
import org.lwjgl.stb.STBTTBakedChar;
import org.lwjgl.stb.STBTTAlignedQuad;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;


//FontRenderer: renderiza texto real usando STB TrueType + OpenGL.
 
//Carga una fuente TTF desde los recursos del classpath, genera un
//atlas de bitmap (texture atlas) con los glifos y dibuja cada
//caracter como un quad texturizado.
 
//Usa su propio shader separado del Renderer principal, con soporte
// de alpha para los bordes suaves de los glifos.
 
//Fuente incluida: fuente del sistema (se busca automaticamente).
//Si no encuentra una fuente TTF, usa un fallback de 7 segmentos
//heredado del Renderer.
 
public class FontRenderer {

    // Configuracion del atlas
    private static final int ATLAS_W    = 512;
    private static final int ATLAS_H    = 512;
    private static final int FIRST_CHAR = 32;   // espacio
    private static final int NUM_CHARS  = 96;   // ASCII imprimible
    private static final float FONT_HEIGHT = 48f; // pixeles en el atlas

    private int atlasTexture = -1;
    private STBTTBakedChar.Buffer charData;
    private int programa;
    private int uProjColor;

    // VAO/VBO dinamico para los quads de texto
    private int vao, vbo;

    private boolean ready = false;

    // Dimensiones de la ventana actuales (necesarias para proyeccion pixel->NDC)
    private int winW = 900, winH = 700;

    // Shaders de texto (con textura + alpha)
    private static final String VERT_SRC = """
        #version 330 core
        layout(location=0) in vec4 vertex; // xy=pos, zw=uv
        out vec2 uv;
        uniform vec4 uProj; // x=scaleX, y=scaleY, z=offX, w=offY
        void main(){
            float nx = vertex.x * uProj.x + uProj.z;
            float ny = vertex.y * uProj.y + uProj.w;
            gl_Position = vec4(nx, ny, 0.0, 1.0);
            uv = vertex.zw;
        }
        """;

    private static final String FRAG_SRC = """
        #version 330 core
        in vec2 uv;
        out vec4 fragColor;
        uniform sampler2D uTex;
        uniform vec3 uColor;
        void main(){
            float alpha = texture(uTex, uv).r;
            fragColor = vec4(uColor, alpha);
        }
        """;

    // =========================================================================
    // Inicializacion
    // =========================================================================

    /**
     * Inicializa el FontRenderer. Llama despues de GL.createCapabilities().
     * @param winW ancho inicial de la ventana en pixeles
     * @param winH alto inicial de la ventana en pixeles
     */
    public void init(int winW, int winH) {
        this.winW = winW;
        this.winH = winH;

        ByteBuffer fontData = loadFontData();
        if (fontData == null) {
            System.err.println("[FontRenderer] No se encontro fuente TTF. Texto no disponible.");
            return;
        }

        compilarShaders();
        crearAtlas(fontData);
        crearVAO();

        // Habilitar blending para alpha de los glifos
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        ready = true;
    }

    public void updateWindowSize(int w, int h) {
        this.winW = w; this.winH = h;
    }

    // =========================================================================
    // Carga de fuente
    // =========================================================================

    /**
     * Busca una fuente TTF en el classpath o en rutas del sistema.
     * Orden de busqueda:
     *  1. /fonts/flappy.ttf en el classpath (si se incluye una fuente custom)
     *  2. Arial en Windows (C:/Windows/Fonts/arial.ttf)
     *  3. DejaVuSans en Linux (/usr/share/fonts/..)
     *  4. Helvetica en macOS
     */
    private ByteBuffer loadFontData() {
        // 1. Classpath
        String[] classpathFonts = {"/fonts/flappy.ttf", "/fonts/arial.ttf", "/fonts/font.ttf"};
        for (String path : classpathFonts) {
            ByteBuffer data = loadFromClasspath(path);
            if (data != null) return data;
        }

        // 2. Fuentes del sistema operativo
        String os = System.getProperty("os.name", "").toLowerCase();
        String[] sysFonts;
        if (os.contains("win")) {
            sysFonts = new String[]{
                "C:/Windows/Fonts/arial.ttf",
                "C:/Windows/Fonts/calibri.ttf",
                "C:/Windows/Fonts/segoeui.ttf",
                "C:/Windows/Fonts/verdana.ttf",
                "C:/Windows/Fonts/tahoma.ttf"
            };
        } else if (os.contains("mac")) {
            sysFonts = new String[]{
                "/System/Library/Fonts/Helvetica.ttc",
                "/System/Library/Fonts/Arial.ttf",
                "/Library/Fonts/Arial.ttf"
            };
        } else {
            sysFonts = new String[]{
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                "/usr/share/fonts/TTF/DejaVuSans.ttf",
                "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
            };
        }

        for (String path : sysFonts) {
            ByteBuffer data = loadFromFile(path);
            if (data != null) {
                System.out.println("[FontRenderer] Usando fuente: " + path);
                return data;
            }
        }

        return null;
    }

    private ByteBuffer loadFromClasspath(String path) {
        try (InputStream is = FontRenderer.class.getResourceAsStream(path)) {
            if (is == null) return null;
            byte[] bytes = is.readAllBytes();
            ByteBuffer buf = BufferUtils.createByteBuffer(bytes.length);
            buf.put(bytes).flip();
            return buf;
        } catch (IOException e) { return null; }
    }

    private ByteBuffer loadFromFile(String path) {
        try {
            java.nio.file.Path p = java.nio.file.Path.of(path);
            if (!java.nio.file.Files.exists(p)) return null;
            byte[] bytes = java.nio.file.Files.readAllBytes(p);
            ByteBuffer buf = BufferUtils.createByteBuffer(bytes.length);
            buf.put(bytes).flip();
            return buf;
        } catch (Exception e) { return null; }
    }

    // =========================================================================
    // Shaders y VAO
    // =========================================================================

    private void compilarShaders() {
        int vs = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(vs, VERT_SRC);
        GL20.glCompileShader(vs);

        int fs = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
        GL20.glShaderSource(fs, FRAG_SRC);
        GL20.glCompileShader(fs);

        programa = GL20.glCreateProgram();
        GL20.glAttachShader(programa, vs);
        GL20.glAttachShader(programa, fs);
        GL20.glLinkProgram(programa);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);

        uProjColor = GL20.glGetUniformLocation(programa, "uProj");
    }

    private void crearAtlas(ByteBuffer fontData) {
        charData = STBTTBakedChar.malloc(NUM_CHARS);
        ByteBuffer bitmap = BufferUtils.createByteBuffer(ATLAS_W * ATLAS_H);
        STBTruetype.stbtt_BakeFontBitmap(fontData, FONT_HEIGHT, bitmap,
                                          ATLAS_W, ATLAS_H, FIRST_CHAR, charData);

        atlasTexture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlasTexture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RED,
                          ATLAS_W, ATLAS_H, 0, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, bitmap);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    private void crearVAO() {
        vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        vbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        // Cada caracter = 2 triangulos = 6 vertices * 4 floats (x,y,u,v)
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, 256 * 6 * 4 * Float.BYTES, GL15.GL_DYNAMIC_DRAW);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, 4 * Float.BYTES, 0);
        GL20.glEnableVertexAttribArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
    }

    // =========================================================================
    // API de texto
    // =========================================================================

    /**
     * Dibuja texto en coordenadas de PANTALLA (pixeles, origen arriba-izquierda).
     *
     * @param text  texto a dibujar
     * @param px    posicion X en pixeles desde la izquierda
     * @param py    posicion Y en pixeles desde arriba
     * @param scale factor de escala (1.0 = tamaño normal)
     * @param r,g,b color del texto [0,1]
     */
    public void drawText(String text, float px, float py,
                         float scale, float r, float g, float b) {
        if (!ready || text == null || text.isEmpty()) return;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        GL20.glUseProgram(programa);

        // Proyeccion pixel -> NDC
        // NDC_x = px * (2/winW) - 1
        // NDC_y = 1 - py * (2/winH)   (Y invertida: pixel 0 = arriba = NDC +1)
        float scaleX =  2.0f / winW * scale * (FONT_HEIGHT / 48f);
        float scaleY = -2.0f / winH * scale * (FONT_HEIGHT / 48f);
        float offX   = -1.0f + px * 2.0f / winW;
        float offY   =  1.0f - py * 2.0f / winH;
        GL20.glUniform4f(uProjColor, scaleX, scaleY, offX, offY);

        // Color
        int uCol = GL20.glGetUniformLocation(programa, "uColor");
        GL20.glUniform3f(uCol, r, g, b);

        // Textura
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlasTexture);

        // Construir geometria de los quads
        float[] verts = new float[text.length() * 6 * 4];
        int vi = 0;
        float cx = 0, cy = 0;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer xb = stack.floats(cx);
            FloatBuffer yb = stack.floats(cy);
            STBTTAlignedQuad q = STBTTAlignedQuad.malloc(stack);

            for (int i = 0; i < text.length(); i++) {
                int c = text.charAt(i);
                if (c < FIRST_CHAR || c >= FIRST_CHAR + NUM_CHARS) {
                    xb.put(0, xb.get(0) + FONT_HEIGHT * 0.5f);
                    continue;
                }
                STBTruetype.stbtt_GetBakedQuad(charData, ATLAS_W, ATLAS_H,
                                               c - FIRST_CHAR, xb, yb, q, true);
                float x0 = q.x0(), y0 = q.y0(), x1 = q.x1(), y1 = q.y1();
                float u0 = q.s0(), v0 = q.t0(), u1 = q.s1(), v1 = q.t1();

                // Triangulo 1
                vi = addVert(verts, vi, x0, y0, u0, v0);
                vi = addVert(verts, vi, x1, y0, u1, v0);
                vi = addVert(verts, vi, x1, y1, u1, v1);
                // Triangulo 2
                vi = addVert(verts, vi, x0, y0, u0, v0);
                vi = addVert(verts, vi, x1, y1, u1, v1);
                vi = addVert(verts, vi, x0, y1, u0, v1);
            }
        }

        int numVerts = vi / 4;
        FloatBuffer buf = BufferUtils.createFloatBuffer(vi);
        buf.put(verts, 0, vi).flip();

        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, buf);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, numVerts);
        GL30.glBindVertexArray(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    private int addVert(float[] v, int i, float x, float y, float u, float w) {
        v[i++] = x; v[i++] = y; v[i++] = u; v[i++] = w;
        return i;
    }

    /**
     * Mide el ancho en pixeles de un texto (para centrarlo).
     */
    public float measureWidth(String text, float scale) {
        if (!ready || charData == null) return text.length() * 20f * scale;
        float w = 0;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer xb = stack.floats(0);
            FloatBuffer yb = stack.floats(0);
            STBTTAlignedQuad q = STBTTAlignedQuad.malloc(stack);
            for (int i = 0; i < text.length(); i++) {
                int c = text.charAt(i);
                if (c < FIRST_CHAR || c >= FIRST_CHAR + NUM_CHARS) { w += FONT_HEIGHT * 0.5f * scale; continue; }
                STBTruetype.stbtt_GetBakedQuad(charData, ATLAS_W, ATLAS_H, c - FIRST_CHAR, xb, yb, q, true);
            }
            w = xb.get(0) * scale;
        }
        return w;
    }

    /**
     * Dibuja texto centrado horizontalmente en la posicion dada.
     */
    public void drawCentered(String text, float centerPx, float py,
                             float scale, float r, float g, float b) {
        float w = measureWidth(text, scale);
        drawText(text, centerPx - w * 0.5f, py, scale, r, g, b);
    }

    public boolean isReady() { return ready; }

    // =========================================================================
    // Limpieza
    // =========================================================================

    public void cleanup() {
        if (charData != null) charData.free();
        if (atlasTexture != -1) GL11.glDeleteTextures(atlasTexture);
        if (vao != 0) GL30.glDeleteVertexArrays(vao);
        if (vbo != 0) GL15.glDeleteBuffers(vbo);
        if (programa != 0) GL20.glDeleteProgram(programa);
    }
}
