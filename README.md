# Flappy Bird OpenGL — Primer Parcial

## Integrantes
- Estudiante 1

---

## Controles

| Acción        | Jugador 1      | Jugador 2     |
|---------------|----------------|---------------|
| Saltar        | `SPACE`        | `W` o `↑`    |
| Iniciar partida | `SPACE`      | `W`           |
| Reiniciar     | `SPACE` / `R`  | `W` / `R`     |
| Salir         | `ESC`          | `ESC`         |

---

## Compilación y ejecución

### Requisitos
- Java 17+
- Maven 3.6+

### Compilar
```bash
mvn compile
```

### Ejecutar
**macOS (Intel o Apple Silicon):**
```bash
mvn exec:exec -DmainClass=com.graphics.Game
```

**Windows / Linux:**
```bash
mvn exec:java "-Dexec.mainClass=com.graphics.Game"
```

> En Windows/Linux no se necesita `-XstartOnFirstThread`. Si hay error de JVM arg, ejecutar directamente con:
> ```bash
> mvn package -DskipTests
> java -cp target/flappy-bird-parcial-1.0-SNAPSHOT.jar:$(mvn dependency:build-classpath -q -DforceStdout) com.graphics.Game
> ```

---

## Cambios realizados respecto a la versión base

### 2.1 Pájaro compuesto por figuras geométricas (`Bird.java`)
- **Cuerpo**: elipse aproximada con `TRIANGLE_FAN` (20 segmentos).
- **Pico**: triángulo apuntando a la derecha; se inclina según la velocidad vertical.
- **Ala**: elipse que oscila con `sin(wingAngle)` a 8 rad/s (aleteo continuo).
- **Cola**: triángulo apuntando hacia atrás del cuerpo.
- **Ojo**: círculo blanco + círculo negro (pupila) desplazada ligeramente hacia adelante.
- La inclinación del cuerpo es proporcional a `velY`, dando sensación de física real.
- Esquema de colores diferente por jugador (amarillo = J1, azul = J2).

### 2.2 Modo de dos jugadores (`Game.java`, `Bird.java`, `InputManager.java`)
- `Bird1` en X = −0.45, `Bird2` en X = −0.30; cada uno con posición, velocidad y estado independientes.
- `InputManager` detecta flancos de subida para SPACE (J1) y W/↑ (J2).
- Las tuberías son compartidas; el puntaje se acumula individualmente.
- La partida continúa mientras al menos un pájaro esté vivo.
- Paneles laterales de HUD muestran el puntaje de cada jugador con barras de color.

### 2.3 Incremento progresivo de la velocidad (`Game.java`)
- **Niveles 1–10**: cada 3 puntos (del jugador líder) se sube un nivel.
- `velTuberias` sube de 0.62 hasta 1.40 NDC/s (incremento de 0.06/nivel).
- `tiempoSpawn` baja de 1.50s hasta 0.80s (decremento de 0.07s/nivel).
- El nivel actual y velocidad se reflejan en el título de la ventana.
- La barra de nivel en el HUD muestra visualmente la progresión (verde → rojo).

### 2.4 Mejora de la interfaz (`Background.java`, `HUD.java`)
- **Fondo con degradado**: dos franjas de cielo azul (degradado).
- **Montañas**: dos capas de triángulos (lejanas gris-azuladas, cercanas verdes).
- **Nubes**: grupos de elipses blancas con efecto parallax (se mueven más lento que las tuberías).
- **Suelo**: franja marrón con línea verde de césped.
- **Tuberías con capiteles**: los bordes superior/inferior de cada tubería tienen un reborde más ancho.
- **Pantalla de inicio**: panel con mini-pájaros e instrucciones gráficas.
- **Pantalla de game over**: muestra los puntajes de ambos jugadores con barras de color.
- **HUD de puntaje**: cuadraditos apilados por jugador (1 cuadrado = 1 punto).

---

## Estructura del proyecto

```
src/main/java/com/graphics/
├── Game.java          # Bucle principal, estados, orquestación
├── Bird.java          # Física y render del pájaro compuesto
├── Pipe.java          # Modelo, colisión y render de tuberías
├── Background.java    # Fondo (cielo, montañas, nubes, suelo)
├── HUD.java           # Paneles de puntaje, inicio, game over
├── InputManager.java  # Lectura de teclado con detección de flanco
└── Renderer.java      # Pipeline OpenGL: shaders, quad, polígonos, círculos
```
