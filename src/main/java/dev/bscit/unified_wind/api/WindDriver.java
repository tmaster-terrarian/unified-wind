package dev.bscit.unified_wind.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;

public abstract class WindDriver
{
    /// should be the standard method, others simply point to this one
    public abstract WindData windAt(Level level, BlockPos pos, Vector3d subPos);
}
