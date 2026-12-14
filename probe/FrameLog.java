package nocturne;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 由渲染线程独占的缓冲探针帧，不查询外部进程。
 * Buffered, render-thread-owned probe frames. No external process is consulted.
 */
final class FrameLog implements Closeable {
    private final PrintWriter output;
    private final String session;
    private final StringBuilder row = new StringBuilder(1024);
    private boolean open;

    FrameLog() throws IOException {
        session = System.getenv().getOrDefault("NOCTURNE_SESSION", "local");
        String path = System.getenv().getOrDefault("NOCTURNE_FRAMES", "frames.jsonl");
        output = new PrintWriter(new BufferedWriter(new FileWriter(path), 65536));
        Runtime.getRuntime().addShutdownHook(new Thread(this::close));
    }

    void begin(long world, long frame, int width, int height, float fov, float partial,
            double cx, double cy, double cz, float yaw, float pitch, probe.config.CameraView view) {
        row.setLength(0);
        // 按固定顺序拼接帧字段，保持 JSONL 协议和日志顺序稳定。
        // Append frame fields in a fixed order to keep the JSONL protocol and log ordering stable.
        row.append("{\"protocol\":1,\"session\":\"").append(session)
                .append("\",\"world\":").append(world).append(",\"cameraFrame\":").append(frame)
                .append(",\"drawFrame\":").append(frame).append(",\"wallMillis\":")
                .append(System.currentTimeMillis())
                .append(",\"nanoTime\":").append(System.nanoTime()).append(",\"viewport\":[")
                .append(width).append(',').append(height).append("],\"fov\":").append(fov)
                .append(",\"partial\":").append(partial).append(",\"camera\":[")
                .append(cx).append(',').append(cy).append(',').append(cz).append(',')
                .append(yaw).append(',').append(pitch).append("],\"cameraView\":\"")
                .append(view.name()).append("\",\"targets\":[");
        open = true;
    }

    void target(boolean first, String id, String label, boolean visible,
            double[] measured, double[] reference) {
        if (!first) {
            row.append(',');
        }
        row.append("{\"id\":\"").append(id).append("\",\"label\":\"").append(label)
                .append("\",\"visible\":").append(visible).append(",\"measured\":");
        array(measured);
        row.append(",\"reference\":");
        array(reference);
        row.append('}');
    }

    private void array(double[] values) {
        if (values == null) {
            row.append("null");
            return;
        }
        row.append('[');
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                row.append(',');
            }
            row.append(values[i]);
        }
        row.append(']');
    }

    void commit() {
        if (!open) {
            throw new IllegalStateException("No open frame");
        }
        row.append("]}");
        output.println(row);
        open = false;
    }

    @Override
    public void close() {
        output.flush();
        output.close();
    }
}
