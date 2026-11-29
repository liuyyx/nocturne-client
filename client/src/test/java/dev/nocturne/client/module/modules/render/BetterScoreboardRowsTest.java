package dev.nocturne.client.module.modules.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nocturne.client.game.GameBridge;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class BetterScoreboardRowsTest {
    @Test void emptyRowsReleaseVanillaSuppression() {
        BetterScoreboardModule module = new BetterScoreboardModule();
        module.replaceRows(Arrays.asList(
                new GameBridge.ScoreboardRow("Player", Integer.valueOf(7), 0xFFFFFFFF)));
        assertTrue(module.suppressVanilla());

        module.replaceRows(Collections.<GameBridge.ScoreboardRow>emptyList());
        assertFalse(module.suppressVanilla(), "计分板消失后必须恢复原版侧边栏");
        assertFalse(module.suppressVanilla());
    }

    @Test void missingBridgeRowsReleaseVanillaSuppression() {
        BetterScoreboardModule module = new BetterScoreboardModule();
        module.replaceRows(Arrays.asList(
                new GameBridge.ScoreboardRow("Player", Integer.valueOf(7), 0xFFFFFFFF)));
        module.replaceRows(null);
        assertFalse(module.suppressVanilla());
    }
}
