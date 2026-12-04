package dev.bscit.unified_wind.compat.drivers;

import com.leonardoinc22.shortgrass.config.GrassConfig;
import dev.bscit.unified_wind.api.WindData;
import dev.bscit.unified_wind.api.WindDriver;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;

public class GrassierGrassDriver extends WindDriver
{
    @Override
    public WindData windAt(Level level, BlockPos pos, Vector3d subPos)
    {
        var dir = Math.toRadians(GrassConfig.windDirectionDegrees);
        return new WindData(new Vector3d(Math.cos(-dir), 0, -Math.sin(-dir)).mul(GrassConfig.effectiveWindSpeed() * (1.0 / (5 * 15))));
    }
}
