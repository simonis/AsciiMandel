# AsciiMandel

A simple, pure Java implementation of the [Mandelbrot Set](https://en.wikipedia.org/wiki/Mandelbrot_set) using Java's [BigDecimal](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/BigDecimal.html) class and Ascii Graphics (i.e [Ansi escape codes](https://en.wikipedia.org/wiki/ANSI_escape_code)).

![](./pics/AsciiMandel.png)

This implementation is neither optimized for speed nor for spectacular graphics. I mainly wrote it to stress the GC in a simple and predictible way. I've only tested it on Linux where it should work in most of the supported terminals. On other systems, the output depends on the support of Ansi escape codes in your terminal. E.g. color output should be supported in most terminals which pretend to support Ansi escape codes while the automatic detection of the terminal resolution and the alternative screen are more advanced features which might not be supported by all terminals. But they can be switched off by supplying the terminal resolution manually with `-Dresolution=<columns>x<rows>` and by switching off the alternative screen with `-DnoAlternativeScreen=true` (see below). All the configuration options are implemented as Java system properties which can be set with `-D<property>=<value>`:

| Property | Description |
|----------|-------------|
| `precision` | The precision for the [MathContext](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/MathContext.html) that is used for the computation (defaults to 50). |
| `maxIterations` | Maximum number of iterations before assuming the a point is in the Mandelbrot set (defaults to 2000). |
| `zoomFactor` | The zoom factor for each consecutive image (defaults to `1.2`). |
| `zoomPointX` | The horizontal center of the image (defaults to `-0.743643887037158704752191506114774`). |
| `zoomPointY` | The vertical center of the image (defaults to `0.131825904205311970493132056385139`). |
| `nrOfIterations` | Number of images to compute and paint. Each new image is a zoomed-in version of the previous image with zoom factor `zoomFactor` (defaults to 100). |
| `startIteration` | The start iteration at which to start computing and rendering images (defaults to `0`). E.g. starting at `startIteration` 10 means to start at a zoom factor of `zoomFactor`<sup>`10`</sup>. Must be smaller than `nrOfIterations`, i.e. `nrOfIterations` is zero based and always starts at zoom-factor 1. `startIteration` denotes from which iteration number to *actually* start computing and painting the Mandelbrot set. E.g. `-DnrOfIterations=100` and `-DstartIteration=90` means to start at zoom factor `1` and zoom in `100` times but only compute and paint the last 10 images of the series. |
| `threads` | Number of threads to use for the comuputation, i.e. the parallelization factor (defaults to `Runtime.getRuntime().availableProcessors()`). |
| `noAlternativeScreen` | Controls the usage of an [alternative screen](https://jameshfisher.com/2017/12/04/how-less-works/), which is not supported by all terminals (defaults to `false`, i.e. by default an alternative screen will be used). |
| `resolution` | The number of columns and rows in the terminal in the format `<columns>x<rows>` (dafaults to auto-detection which is not supported in all terminals). Notice that automatic resoultion detection requires to press `<Return>` in the terminal (see `automatic` option below). |
| `automatic` | Defaults to `false` which means you have to press `<Return>` once at the start for automatic resolution detection, and once at the end to switch back from the alternative screen to the default screen. It is also possible to interrupt the program between iterations at any time by pressing `<Return>`. In order to run unattend, i.e. for bechnmarking, you can set `-Dautomatic=true` while manually specifying a resolution with `-Dresolution=<columns>x<rows>`. | 
| `systemGC` | Execute an implicit `System.gc()` after each iteration (defaults to `false`). |

The default zoom point (`-0.743643887037158704752191506114774`, `0.131825904205311970493132056385139`) is in the so called [Seahorse Valley](https://www.mrob.com/pub/muency/seahorsevalley.html).
