// Isolated Wayland relative-input source for reproducible camera motion.
// 隔离 Wayland 相对输入源，用于可复现的相机运动。
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <wayland-client.h>
#include "wlr-virtual-pointer-unstable-v1-client.h"

static struct wl_seat *seat;
static struct zwlr_virtual_pointer_manager_v1 *manager;

static void registry_global(void *data, struct wl_registry *registry, uint32_t name,
                            const char *interface, uint32_t version) {
    (void)data;
    if (strcmp(interface, wl_seat_interface.name) == 0) {
        seat = wl_registry_bind(registry, name, &wl_seat_interface, 1);
    } else if (strcmp(interface, zwlr_virtual_pointer_manager_v1_interface.name) == 0) {
        manager = wl_registry_bind(registry, name, &zwlr_virtual_pointer_manager_v1_interface, 1);
    }
}

static void registry_remove(void *data, struct wl_registry *registry, uint32_t name) {
    (void)data;
    (void)registry;
    (void)name;
}

static const struct wl_registry_listener registry_listener = {
    .global = registry_global,
    .global_remove = registry_remove,
};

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

    struct wl_display *display = wl_display_connect(NULL);
    if (!display) {
        fprintf(stderr, "cannot connect to the isolated Wayland display\n");
        return 1;
    }
    struct wl_registry *registry = wl_display_get_registry(display);
    wl_registry_add_listener(registry, &registry_listener, NULL);
    wl_display_roundtrip(display);
    if (!seat || !manager) {
        fprintf(stderr, "virtual pointer or seat is unavailable\n");
        return 1;
    }

    struct zwlr_virtual_pointer_v1 *pointer =
            zwlr_virtual_pointer_manager_v1_create_virtual_pointer(manager, seat);
    int event_count = duration / interval;
    int per_sweep = (event_count + sweeps - 1) / sweeps;
    uint32_t start = (uint32_t)(0);
    for (int i = 0; i < event_count; ++i) {
        int sweep = i / per_sweep;
        double direction = sweep % 2 == 0 ? 1.0 : -1.0;
        double dx = direction * amplitude / per_sweep;
        zwlr_virtual_pointer_v1_motion(pointer, start + (uint32_t)(i * interval), dx, 0.0);
        zwlr_virtual_pointer_v1_frame(pointer);
        wl_display_flush(display);
        usleep((useconds_t)interval * 1000);
    }
    zwlr_virtual_pointer_v1_destroy(pointer);
    wl_display_roundtrip(display);
    wl_registry_destroy(registry);
    wl_display_disconnect(display);
    return 0;
}
