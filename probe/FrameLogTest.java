package nocturne;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FrameLogTest {
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("frame-log-test-");
        Path disabledPath = dir.resolve("disabled.jsonl");
        FrameLog disabled = new FrameLog(false, disabledPath.toString());
        disabled.begin(1, 1, 320, 180, 70f, 0.5f, 0, 0, 0, 0f, 0f,
                probe.config.CameraView.FIRST_PERSON);
        disabled.target(true, "id", "Label", true, new double[] {1, 2, 3, 4},
                new double[] {1, 2, 3, 4});
        disabled.commit();
        disabled.close();
        if (Files.exists(disabledPath)) {
            throw new AssertionError("disabled FrameLog created a file");
        }

        Path enabledPath = dir.resolve("enabled.jsonl");
        FrameLog enabled = new FrameLog(true, enabledPath.toString());
        enabled.begin(2, 3, 320, 180, 70f, 0.25f, 1, 2, 3, 10f, 20f,
                probe.config.CameraView.FIRST_PERSON);
        enabled.target(true, "id-1", "Label", true, new double[] {1, 2, 3, 4},
                new double[] {4, 3, 2, 1});
        enabled.target(false, "id-2", "Hidden", false, null, new double[] {5, 6, 7, 8});
        enabled.commit();
        enabled.close();
        List<String> lines = Files.readAllLines(enabledPath, StandardCharsets.UTF_8);
        if (lines.size() != 1) {
            throw new AssertionError("expected one frame line, got " + lines.size());
        }
        String row = lines.get(0);
        if (!row.contains("\"protocol\":1") || !row.contains("\"cameraFrame\":3")
                || !row.contains("\"targets\":[") || !row.contains("\"id\":\"id-2\"")) {
            throw new AssertionError("unexpected frame row: " + row);
        }
        Files.deleteIfExists(enabledPath);
        Files.deleteIfExists(dir);
        System.out.println("FrameLogTest passed");
    }
}
