import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Phaser;
import java.util.concurrent.TimeUnit;

class Complex {
    private final BigDecimal real;
    private final BigDecimal imaginary;

    // A common MathContext for all operations
    // Precision can be adjusted (e.g., to 50, 100, or more)
    public static final MathContext MC = new MathContext(Integer.getInteger("precision", 50).intValue(), RoundingMode.HALF_UP);

    public Complex(String realStr, String imaginaryStr) {
        this.real = new BigDecimal(realStr, MC);
        this.imaginary = new BigDecimal(imaginaryStr, MC);
    }

    public Complex(BigDecimal real, BigDecimal imaginary) {
        this.real = real;
        this.imaginary = imaginary;
    }

    public BigDecimal getReal() {
        return real;
    }

    public BigDecimal getImaginary() {
        return imaginary;
    }

    // Method to add another complex number
    public Complex add(Complex other) {
        BigDecimal newReal = this.real.add(other.real, MC);
        BigDecimal newImaginary = this.imaginary.add(other.imaginary, MC);
        return new Complex(newReal, newImaginary);
    }

    // Method to square this complex number
    public Complex square() {
        // (a + bi)^2 = a^2 - b^2 + 2abi
        BigDecimal realSq = this.real.multiply(this.real, MC);
        BigDecimal imagSq = this.imaginary.multiply(this.imaginary, MC);
        BigDecimal newReal = realSq.subtract(imagSq, MC);
        BigDecimal newImaginary = this.real.multiply(this.imaginary, MC).multiply(new BigDecimal("2"), MC);
        return new Complex(newReal, newImaginary);
    }

    // Method to calculate the magnitude squared (for divergence check)
    public BigDecimal magnitudeSquared() {
        // |z|^2 = a^2 + b^2
        BigDecimal realSq = this.real.multiply(this.real, MC);
        BigDecimal imagSq = this.imaginary.multiply(this.imaginary, MC);
        return realSq.add(imagSq, MC);
    }
}

public class AsciiMandel {

    // Max iterations before assuming the point is in the set
    private static final int MAX_ITERATIONS = Integer.getInteger("maxIterations", 2000).intValue();
    // The escape radius threshold (2 squared)
    private static final BigDecimal ESCAPE_RADIUS_SQ = new BigDecimal("4");

    /**
     * Calculates the number of iterations for a given complex number c.
     * @param c The initial complex number (pixel coordinate).
     * @return The number of iterations (color value), or MAX_ITERATIONS if it does not diverge.
     */
    public static int calculatePoint(Complex c) {
        Complex z = new Complex(BigDecimal.ZERO, BigDecimal.ZERO);
        int iterations = 0;

        while (iterations < MAX_ITERATIONS) {
            // z = z^2 + c
            z = z.square().add(c);

            // Check if magnitude squared > 2^2 (4)
            if (z.magnitudeSquared().compareTo(ESCAPE_RADIUS_SQ) > 0) {
                return iterations;
            }
            iterations++;
        }
        return MAX_ITERATIONS;
    }

    static int[] getResolution(boolean automatic) throws Exception {
        // For ASCII Escape Codes see:
        // https://en.wikipedia.org/wiki/ANSI_escape_code and https://gist.github.com/fnky/458719343aabd01cfb17a3a4f7296797
        if (System.console() != null && System.console().isTerminal()) {
            System.out.print("\u001b[s");             // Save cursor position
            System.out.print("\u001b[5000;5000H");    // Move cursor to position 5000,5000
            System.out.print("\u001b[6n");            // Request cursor position (reports as ESC[#;#R)
            System.out.print("\u001b[u");             // Restore cursor position
            System.out.flush();
            Thread.sleep(100);                        // Give the terminal some time to respond
            System.out.print("\u001b[0G");            // Move cursor to column zero
            System.out.flush();
            System.out.print("<Press Return>");       // Overwrite the terminal's output (i.e. ESC[#;#R)
            System.out.flush();
        } else {
            System.out.print("This program only works if System.console() is a terminal");
            return null;
        }
        System.in.readNBytes(1);                      // Skip "ESC"
        if (!(System.in.available() > 3)) {
            // If we only read a newline
            System.out.print("This program only works in terminals which support ANSI Escape Codes");
            return null;
        }
        System.in.readNBytes(1);                      // Skip "["
        char ch = (char)System.in.read();
        int h = 0;
        while (Character.isDigit(ch)) {               // Read the number of lines
            h = 10*h + Character.digit(ch, 10);
            ch = (char)System.in.read();
        }
        ch = (char)System.in.read();                  // Skip ";"
        int w = 0;
        while (Character.isDigit(ch)) {               // Read the number of columns
            w = 10*w + Character.digit(ch, 10);
            ch = (char)System.in.read();
        }
        if (ch != 'R') {                              // Read trailing "R"
            System.out.print("Your terminal doesn't understand the 'ESC[6n' (request cursor position) ANSI Escape Code");
            return null;
        }
        if (!automatic) {
          System.in.read();                             // Consume final newline
        }
        return new int[] { w, h };
    }

    static int[] getResolution(String resolution) throws Exception {
        int[] ret = new int[2];
        ret[0] = Integer.parseInt(resolution.substring(0, resolution.indexOf('x')));
        ret[1] = Integer.parseInt(resolution.substring(resolution.indexOf('x') + 1));
        return ret;
    }

    public static void main(String[] args) throws Exception {
        int iterations = Integer.getInteger("nrOfIterations", 100).intValue();
        boolean systemGC = Boolean.getBoolean("systemGCafterEachIteration");
        boolean automatic = Boolean.getBoolean("automatic");
        boolean noAlternativeScreen = Boolean.getBoolean("noAlternativeScreen");
        int startIteration = Integer.getInteger("startIteration", 0).intValue();
        BigDecimal zoomPointX = new BigDecimal(System.getProperty("zoomPointX", "-0.743643887037158704752191506114774"));
        BigDecimal zoomPointY = new BigDecimal(System.getProperty("zoomPointY", "0.131825904205311970493132056385139"));
        int threads = Integer.getInteger("nrOfThreads", Runtime.getRuntime().availableProcessors()).intValue();

        String res = System.getProperty("resolution");
        int[] resolution = (res == null) ? getResolution(automatic) : getResolution(res);
        if (resolution == null) {
            return;
        }
        int width = resolution[0];
        int height = resolution[1];
        System.out.println("Screen resolution: " + width + "x" + height);

        final int[][][] screen = new int[2][height][width];

        // Use Complex's MathContext
        final MathContext mc = Complex.MC;

        BigDecimal zoomFactor = new BigDecimal(System.getProperty("zoomFactor", "1.2"));
        BigDecimal mandelInitialWidth = new BigDecimal("3");
        BigDecimal mandelWidth = new BigDecimal("3");
        BigDecimal mandelHeight = new BigDecimal("2");
        BigDecimal TWO = new BigDecimal("2");

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        Phaser phaser = new Phaser(height + 1);

        // Define the viewport
        BigDecimal minX = zoomPointX.subtract(mandelWidth.divide(TWO, mc), mc);
        BigDecimal minY = zoomPointY.subtract(mandelHeight.divide(TWO, mc), mc);
        // Calculate the step sizes
        BigDecimal stepX = mandelWidth.divide(new BigDecimal(width), mc);
        BigDecimal stepY = mandelHeight.divide(new BigDecimal(height), mc);

        if (!noAlternativeScreen) {
          System.out.print("\u001b[?1049h");            // Enable the alternative buffer
          System.out.print("\u001b[?25l");              // Hide the cursor
          System.out.flush();
          Runtime.getRuntime().addShutdownHook(new Thread() {
              public void run() {
                System.out.print("\u001b[?1049l");        // Disable the alternative buffer
                System.out.print("\u001b[?25h");          // Show the cursor
                System.out.flush();
              }
            });
        }

        for (int n = 0; n < iterations; n++) {
            final int iter = n;
            for (int i = 0; i < height; i++) {
                final int y = i;
                final BigDecimal _minX = minX;
                final BigDecimal _minY = minY;
                final BigDecimal _stepX = stepX;
                final BigDecimal _stepY = stepY;
                executor.execute( () -> {
                        for (int x = 0; x < width && iter >= startIteration; x++) {
                            BigDecimal realPart = _minX.add(_stepX.multiply(new BigDecimal(x), mc), mc);
                            BigDecimal imaginaryPart = _minY.add(_stepY.multiply(new BigDecimal(y), mc), mc);
                            Complex c = new Complex(realPart, imaginaryPart);
                            screen[0][y][x] = calculatePoint(c);
                        }
                        int p = phaser.arrive();
                    });
            }
            if(phaser.arriveAndAwaitAdvance() > 0) {
                System.out.print("\u001b[0;0H");    // Move cursor to position 0, 0
                System.out.flush();
                for (int y = 0; y < screen[0].length; y++) {
                    for (int x = 0; x < screen[0][y].length; x++) {
                        if (screen[0][y][x] == MAX_ITERATIONS) {
                            System.out.print("\u001b[38;5;0m" + ' ');
                        } else {
                            System.out.print("\u001b[38;5;" + (16 + (screen[0][y][x] % 216)) + "m" + '*');
                        }
                    }
                    if (y < (screen[0].length - 1)) {
                        System.out.println();
                    }
                }
                System.out.print("\u001b[0G");            // Move cursor to the beginning of the line
                System.out.print("\u001b[48;5;0m");       // Set background color to black
                System.out.print("\u001b[38;5;7m");       // Foreground color to white
                System.out.format("iteration=%d, zoom=%f", iter, mandelInitialWidth.divide(mandelWidth, mc).doubleValue());
                System.out.flush();
            }
            if (!automatic) {
              if (System.in.available() > 0) break;
            }
            // Zoom in
            // Update the viewport
            mandelWidth = mandelWidth.divide(zoomFactor, mc);
            mandelHeight = mandelHeight.divide(zoomFactor, mc);
            minX = zoomPointX.subtract(mandelWidth.divide(TWO, mc), mc);
            minY = zoomPointY.subtract(mandelHeight.divide(TWO, mc), mc);
            // Update the step sizes
            stepX = mandelWidth.divide(new BigDecimal(width), mc);
            stepY = mandelHeight.divide(new BigDecimal(height), mc);

            if (systemGC) {
              System.gc();
            }
        }

        executor.shutdown();
        System.out.print("\u001b[0;0H");          // Move cursor to position 0, 0
        System.out.print("\u001b[48;5;0m");       // Set background color to black
        System.out.print("\u001b[38;5;7m");       // Foreground color to white
        System.out.print("<Press Return>");
        System.out.flush();
        if (!automatic) {
          System.in.read();
        }
        if (!noAlternativeScreen) {
          System.out.print("\u001b[?1049l");        // Disable the alternative buffer
          System.out.print("\u001b[?25h");          // Show the cursor
          System.out.flush();
        }
    }
}
