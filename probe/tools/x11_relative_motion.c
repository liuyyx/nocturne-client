// Isolated X11 relative-input source for LWJGL camera tests.
// 隔离 X11 相对输入源，用于 LWJGL 相机测试。
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>
#include <X11/Xlib.h>
#include <X11/extensions/XTest.h>

int main(int argc, char **argv) {
    if (argc != 5) {
        fprintf(stderr, "usage: %s duration_ms sweeps amplitude_px interval_ms\n", argv[0]);
        return 2;
    }
    int duration = atoi(argv[1]);
    int sweeps = atoi(argv[2]);
    double amplitude = strtod(argv[3], NULL);
    int interval = atoi(argv[4]);
    if (duration <= 0 || sweeps <= 0 || amplitude <= 0 || interval <= 0) {
        return 2;
    }

    Display *display = XOpenDisplay(NULL);
    if (!display) {
        fprintf(stderr, "cannot connect to the isolated X11 display\n");
        return 1;
    }
    int event_count = duration / interval;
    int per_sweep = (event_count + sweeps - 1) / sweeps;
    for (int i = 0; i < event_count; ++i) {
        int sweep = i / per_sweep;
        double direction = sweep % 2 == 0 ? 1.0 : -1.0;
        int dx = (int)round(direction * amplitude / per_sweep);
        XTestFakeRelativeMotionEvent(display, dx, 0, 0);
        XFlush(display);
        usleep((useconds_t)interval * 1000);
    }
    XCloseDisplay(display);
    return 0;
}
