package com.graphics;

import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Renderer: gestiona el pipeline OpenGL 3.3 core profile.
 *
 * Mantiene un único quad base unitario (±0.5) en un VAO/VBO
 * y expone métodos para dibujar rectángulos, triángulos y abanicos
 * usando uniforms de offset, escala y color.
 *
 * También ofrece un VAO/VBO dinámico para polígonos arbitrarios
 * (círculos, triángulos de pico, colas, etc.).
 */
public class Renderer {

    // --- Uniforms del shader ---
    private int programa;
    private int uOffset; //posicion
    private int uScale; //tamano
    private int uColor;
    private int uUseRaw; // 1 = usar posición cruda sin transformar (para polígonos custom)

    // VAO/VBO del quad base reutilizable
    private int quadVao;
    private int quadVbo;

    // VAO/VBO dinámico para formas arbitrarias
    private int dynVao;
    private int dynVbo;

    /**
     * Inicializa shaders y geometría base.
     * Debe llamarse después de que GL.createCapabilities() haya sido invocado.
     */
    public void init() {
        compilarShaders();
        crearQuadBase();
        crearVaoDinamico();
    }

    // -------------------------------------------------------------------------
    // Shaders
    // -------------------------------------------------------------------------

    private void compilarShaders() {
        // El vertex shader soporta dos modos:
        //   uUseRaw == 0 → transforma el quad base con escala+offset (rectángulos)
        //   uUseRaw == 1 → usa la posición del VBO tal cual (polígonos custom en NDC)
        String vertSrc = """
            #version 330 core
            layout (location = 0) in vec3 aPos;
            uniform vec2  uOffset;
            uniform vec2  uScale;
            uniform int   uUseRaw;
            void main() {
                vec2 pos;
                if (uUseRaw == 1) {
                    pos = aPos.xy;
                } else {
                    pos = aPos.xy * uScale + uOffset;
                }
                gl_Position = vec4(pos, 0.0, 1.0);
            }
            """;

        String fragSrc = """
            #version 330 core
            uniform vec3 uColor;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(uColor, 1.0);
            }     
            """;

        int vs = compilarShader(GL20.GL_VERTEX_SHADER,   vertSrc, "Vertex");
        int fs = compilarShader(GL20.GL_FRAGMENT_SHADER, fragSrc, "Fragment");

        programa = GL20.glCreateProgram();
        GL20.glAttachShader(programa, vs);
        GL20.glAttachShader(programa, fs);
        GL20.glLinkProgram(programa);

        if (GL20.glGetProgrami(programa, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new RuntimeException("Link error: " + GL20.glGetProgramInfoLog(programa));
        }

        uOffset  = GL20.glGetUniformLocation(programa, "uOffset");
        uScale   = GL20.glGetUniformLocation(programa, "uScale");
        uColor   = GL20.glGetUniformLocation(programa, "uColor");
        uUseRaw  = GL20.glGetUniformLocation(programa, "uUseRaw");

        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
    }

    private int compilarShader(int tipo, String src, String nombre) {
        int shader = GL20.glCreateShader(tipo);
        GL20.glShaderSource(shader, src);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new RuntimeException(nombre + " shader error: " + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }

    // -------------------------------------------------------------------------
    // Geometría base
    // -------------------------------------------------------------------------

    /** Quad unitario centrado en origen, 2 triángulos. */
    private void crearQuadBase() {
        float[] v = {
            -0.5f, -0.5f, 0f,
             0.5f, -0.5f, 0f,
             0.5f,  0.5f, 0f,
            -0.5f, -0.5f, 0f,
             0.5f,  0.5f, 0f,
            -0.5f,  0.5f, 0f
        };
        quadVao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(quadVao);
        quadVbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
        FloatBuffer buf = BufferUtils.createFloatBuffer(v.length);
        buf.put(v).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buf, GL15.GL_STATIC_DRAW);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 12, 0);
        GL20.glEnableVertexAttribArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
    }

    /** VAO dinámico con espacio para hasta 128 vértices (polígonos custom). */
    private void crearVaoDinamico() {
        dynVao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(dynVao);
        dynVbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, dynVbo);
        // Reservar espacio sin datos aún
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, 128 * 3 * Float.BYTES, GL15.GL_DYNAMIC_DRAW);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 12, 0);
        GL20.glEnableVertexAttribArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
    }

    // -------------------------------------------------------------------------
    // API de dibujo
    // -------------------------------------------------------------------------

    /** Activa el programa shader. Llamar antes de una secuencia de draw. */
    public void begin() {
        GL20.glUseProgram(programa);
    }

    /**
     * Dibuja un rectángulo usando el quad base con escala y offset.
     *
     * @param cx  centro X en NDC
     * @param cy  centro Y en NDC
     * @param w   ancho
     * @param h   alto
     * @param r,g,b color RGB [0,1]
     */
    public void rect(float cx, float cy, float w, float h, float r, float g, float b) {
        GL20.glUniform1i(uUseRaw, 0);
        GL20.glUniform2f(uOffset, cx, cy);
        GL20.glUniform2f(uScale,  w, h);
        GL20.glUniform3f(uColor,  r, g, b);
        GL30.glBindVertexArray(quadVao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    /**
     * Dibuja un polígono arbitrario desde un array de vértices NDC.
     * Los vértices deben estar en formato {x, y, 0,  x, y, 0, ...} (GL_TRIANGLES o GL_TRIANGLE_FAN).
     *
     * @param verts   array plano XYZ (z=0)
     * @param count   número de vértices
     * @param mode    GL_TRIANGLES, GL_TRIANGLE_FAN, GL_LINE_LOOP, etc.
     */
    public void poly(float[] verts, int count, int mode, float r, float g, float b) {
        GL20.glUniform1i(uUseRaw, 1);
        GL20.glUniform3f(uColor, r, g, b);

        FloatBuffer buf = BufferUtils.createFloatBuffer(verts.length);
        buf.put(verts, 0, count * 3).flip();

        GL30.glBindVertexArray(dynVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, dynVbo);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, buf);

        GL11.glDrawArrays(mode, 0, count);

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
    }

    /**
     * Dibuja un círculo aproximado con un TRIANGLE_FAN.
     *
     * @param cx, cy  centro NDC
     * @param rx, ry  radio en X e Y (para elipses)
     * @param segments número de segmentos (≥8)
     */
    public void circle(float cx, float cy, float rx, float ry, int segments,
                       float r, float g, float b) {
        // +1 por el vértice central, +1 para cerrar el fan
        float[] v = new float[(segments + 2) * 3];
        int i = 0;
        // Vértice central
        v[i++] = cx; v[i++] = cy; v[i++] = 0;
        for (int s = 0; s <= segments; s++) {
            double angle = 2.0 * Math.PI * s / segments;
            v[i++] = cx + (float)(Math.cos(angle) * rx);
            v[i++] = cy + (float)(Math.sin(angle) * ry);
            v[i++] = 0;
        }
        poly(v, segments + 2, GL11.GL_TRIANGLE_FAN, r, g, b);
    }

    /**
     * Dibuja un triángulo con tres vértices explícitos en NDC.
     */
    public void triangle(float x1, float y1, float x2, float y2, float x3, float y3,
                         float r, float g, float b) {
        float[] v = { x1, y1, 0, x2, y2, 0, x3, y3, 0 };
        poly(v, 3, GL11.GL_TRIANGLES, r, g, b);
    }

    // -------------------------------------------------------------------------
    // Limpieza
    // -------------------------------------------------------------------------

    public void cleanup() {
        GL30.glDeleteVertexArrays(quadVao);
        GL15.glDeleteBuffers(quadVbo);
        GL30.glDeleteVertexArrays(dynVao);
        GL15.glDeleteBuffers(dynVbo);
        GL20.glDeleteProgram(programa);
    }
}
