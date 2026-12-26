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
    private final StringBuilder row;
    private boolean frameOpen;

    // 正式产品默认 no-op；仅显式诊断环境或 fixture 模式启用。
    // Production is a no-op by default; enable only for explicit diagnostics or fixture mode.
    FrameLog() throws IOException {
        this(framesEnv() != null, null);
    }

    static FrameLog open(boolean fixture) throws IOException {
        return new FrameLog(fixture || framesEnv() != null, null);
    }

    // 测试用路径注入；生产代码走 open(boolean) 或默认构造。
    // Path injection for tests; production uses open(boolean) or the default constructor.
    FrameLog(boolean enabled, String path) throws IOException {
        if (!enabled) {
            output = null;
            session = null;
            row = null;
            return;
        }
        String configured = System.getenv("NOCTURNE_SESSION");
        session = configured == null ? "local" : configured;
        String target = path;
        if (target == null || target.isEmpty()) {
            target = framesEnv();
            if (target == null || target.isEmpty()) {
                target = "frames.jsonl";
            }
        }
        output = new PrintWriter(new BufferedWriter(new FileWriter(target), 65536));
        row = new StringBuilder(1024);
        Runtime.getRuntime().addShutdownHook(new Thread(this::close));
    }

    private static String framesEnv() {
        return System.getenv("NOCTURNE_FRAMES");
    }

    void begin(long world, long frame, int width, int height, float fov, float partial,
            double cx, double cy, double cz, float yaw, float pitch, probe.config.CameraView view) {
        if (output == null) {
            return;
        }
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
        frameOpen = true;
    }

    void target(boolean first, String id, String label, boolean visible,
            double[] measured, double[] reference) {
        if (output == null) {
            return;
        }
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
        if (output == null) {
            return;
        }
        if (!frameOpen) {
            throw new IllegalStateException("No open frame");
        }
        row.append("]}");
        output.println(row);
        frameOpen = false;
    }

    @Override
    public void close() {
        if (output == null) {
            return;
        }
        output.flush();
        output.close();
    }
}
