package com.ashley.crimeadditions.garage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("crimeadditions_garage")
@PrefixGameTestTemplate(false)
public final class GarageControlTests {
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void stock_macaw_overflows_when_connected_head_writes_are_refused(GameTestHelper h) throws Exception {
        var block = GarageDoorTests.doors().getFirst(); var a = GarageDoorTests.base(7); var b = a.east();
        GarageDoorTests.setup(h, a, block, Direction.NORTH); GarageDoorTests.setup(h, b, block, Direction.NORTH);
        GarageTestHooks.level = h.getLevel(); GarageTestHooks.denied.addAll(List.of(a, b));
        boolean overflow = false;
        try { GarageDoorTests.click(h, a); }
        catch (Throwable error) {
            for (Throwable cause = error; cause != null; cause = cause.getCause())
                if (cause instanceof StackOverflowError) { overflow = true; break; }
            if (!overflow) throw error;
        } finally { GarageTestHooks.clear(); }
        h.assertTrue(overflow, "Negative control must reproduce the original StackOverflowError");
        Path evidence = Path.of("test-results/stock-garage-overflow.txt");
        Files.createDirectories(evidence.getParent());
        Files.writeString(evidence, "REPRODUCED: unpatched Macaw's Doors 1.1.5 toggleDoor overflows when two adjacent garage-door head writes are refused.\n");
        h.succeed();
    }
}
