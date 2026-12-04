package dev.bscit.unified_wind.compat.drivers;

import de.cheaterpaul.fallingleaves.util.Wind;
import dev.bscit.unified_wind.api.WindData;
import dev.bscit.unified_wind.api.WindDriver;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;

public class FallingLeavesDriver extends WindDriver
{
    @Override
    public WindData windAt(Level level, BlockPos pos, Vector3d subPos)
    {
        return new WindData(new Vector3d(Wind.windX, 0, Wind.windZ));
    }
}
