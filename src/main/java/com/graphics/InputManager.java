package com.graphics;

import org.lwjgl.glfw.GLFW;

public class InputManager {

    private final long window;
    private boolean prevSpace, prevW, prevUp, prevR, prevM, prevQ;

    public InputManager(long window) { this.window = window; }

    public void poll() {
        prevSpace = isDown(GLFW.GLFW_KEY_SPACE);
        prevW     = isDown(GLFW.GLFW_KEY_W);
        prevUp    = isDown(GLFW.GLFW_KEY_UP);
        prevR     = isDown(GLFW.GLFW_KEY_R);
        prevM     = isDown(GLFW.GLFW_KEY_M);
//3er pajaro
        prevQ     = isDown(GLFW.GLFW_KEY_Q);
    }

    public boolean escPressed()    { return isDown(GLFW.GLFW_KEY_ESCAPE); }
    public boolean player1Jumped() { return isDown(GLFW.GLFW_KEY_SPACE) && !prevSpace; }
    public boolean player2Jumped() {
        return (isDown(GLFW.GLFW_KEY_W) && !prevW) || (isDown(GLFW.GLFW_KEY_UP) && !prevUp);
    }
//3er pajaro
    public boolean player3Jumped() {
        return (isDown(GLFW.GLFW_KEY_Q) && !prevQ);
    }
    public boolean resetPressed()  { return isDown(GLFW.GLFW_KEY_R) && !prevR; }
    public boolean mutePressed()   { return isDown(GLFW.GLFW_KEY_M) && !prevM; }

    private boolean isDown(int key) { return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS; }
}
