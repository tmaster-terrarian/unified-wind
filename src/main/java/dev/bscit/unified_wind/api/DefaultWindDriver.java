package dev.bscit.unified_wind.api;

import dev.bscit.unified_wind.CommonConfig;
import dev.bscit.unified_wind.SimpleCloudsBridge;
import dev.bscit.unified_wind.UnifiedWind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.joml.SimplexNoise;
import org.joml.Vector3d;
import org.joml.Vector3f;

public class DefaultWindDriver extends WindDriver
{
    private static final boolean SIMPLECLOUDS_ENABLED = ModList.get().isLoaded("simpleclouds");

    private static float clientStrength;
    private static float clientVariance;
    private static float clientVarianceInterp;
    private static float clientStrengthInterp;
    private static float clientVarianceOld;
    private static float clientStrengthOld;

    public static boolean isWindy(BlockPos pos, Vector3d subPos, Level level)
    {
        if(level == null)
            return false;

        var dimension = level.dimension().location().toString();
        if(!CommonConfig.get().wind.windyDimensions.contains(dimension))
            return false;

        if(level.dimensionType().hasSkyLight() && level.getBrightness(LightLayer.SKY, pos) == 0)
            return false;

        var fluid = level.getFluidState(pos);
        return fluid.isEmpty() || CommonConfig.get().wind.allowUnderwater;
    }

    // based on particle rain
    // particle rain's wind is very very cool
    @Override
    public WindData windAt(Level level, BlockPos pos, Vector3d subPos)
    {
        if(level == null)
            return new WindData();
        level.getProfiler().push("uw:getWind");
        if (!isWindy(pos, subPos, level))
        {
            level.getProfiler().pop();
            return new WindData();
        }

        double x = pos.getX() + subPos.x,
               y = pos.getY() + subPos.y,
               z = pos.getZ() + subPos.z;

        var hPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
        // annoying and laggy fix :/
        if(level.getBlockState(hPos).getBlock() instanceof PowderSnowBlock)
            hPos = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos);
        hPos = new BlockPos(hPos.getX(), Math.max(pos.getY(), hPos.getY()), hPos.getZ());

        float skyExposureMultiplier = level.dimensionType().hasSkyLight()
            ? level.getBrightness(LightLayer.SKY, pos) / 15f
            : 1;

        CommonConfig config = CommonConfig.get();
        float frequency = config.wind.base.gustFrequency;
        float shift = (float)level.getGameTime() * config.wind.base.modulationSpeed;
        float variance = config.wind.base.strengthVariance;
        float strength = config.wind.base.strength;
        float directionVariance = config.wind.base.directionVariance;
        if(level.isRainingAt(hPos))
        {
            float mix = (level.getRainLevel(1) - 0.2f) * 1.25f;
            float mixStorm = 0;
            if(level.isThundering() || SIMPLECLOUDS_ENABLED)
            {
                mixStorm = (level.getThunderLevel(1) - 0.9f) * 10;
                if(SIMPLECLOUDS_ENABLED)
                    mixStorm = SimpleCloudsBridge.getRainLevel(x, y, z, level);
                frequency = config.wind.storm.gustFrequency;
                shift = (float)level.getGameTime() * config.wind.storm.modulationSpeed;
                variance = Mth.lerp(Mth.lerp(config.wind.base.strengthVariance, config.wind.rain.strengthVariance, Math.clamp(mix, 0, 1)), config.wind.storm.strengthVariance, Math.clamp(mixStorm, 0, 1));
                strength = Mth.lerp(Mth.lerp(config.wind.base.strength, config.wind.rain.strength, Math.clamp(mix, 0, 1)), config.wind.storm.strength, Math.clamp(mixStorm, 0, 1));
                directionVariance = config.wind.storm.directionVariance;
            }
            else
            {
                frequency = config.wind.rain.gustFrequency;
                shift = (float)level.getGameTime() * config.wind.rain.modulationSpeed;
                variance = Mth.lerp(config.wind.base.strengthVariance, config.wind.rain.strengthVariance, Math.clamp(mix, 0, 1));
                strength = Mth.lerp(config.wind.base.strength, config.wind.rain.strength, Math.clamp(mix, 0, 1));
                directionVariance = config.wind.rain.directionVariance;
            }
        }
        if(level.isClientSide())
        {
            // interpolate between newly calculated value and global client value by distance to prevent weird issues
            var camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            var targetPos = new Vec3(x, y, z);
            var interp = (float)(Math.min(targetPos.subtract(camPos).length(), 32) / 32);
            variance = Mth.lerp(clientVariance, variance, interp);
            strength = Mth.lerp(clientStrength, strength, interp);
        }
        float multiplier = config.wind.yLevelAdjustment ? UnifiedWind.yLevelWindMultiplier(y) : 0.0F;
        float dir = (float)(Math.PI * 4 * SimplexNoise.noise(
            (float)x * directionVariance,
            0,
            (float)z * directionVariance,
            level.getGameTime() * 0.0001f)
        );

        Vector3d vector = new Vector3d(
            Mth.cos(dir) * ((Mth.sin((float)(x * (double)frequency + (double)shift)) * variance + variance + strength) * multiplier + 0.001F),
            0.0F,
            Mth.sin(dir) * ((Mth.sin((float)(z * (double)frequency + (double)shift)) * variance + variance + strength) * multiplier + 0.001F)
        ).mul(skyExposureMultiplier);

        level.getProfiler().pop();
        return new WindData(vector);
    }

    public static void clientTick(ClientTickEvent.Pre event)
    {
        ClientLevel level = Minecraft.getInstance().level;
        if(level == null)
            return;

        var posD = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var pos = BlockPos.containing(posD);
        var hPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
        // annoying and laggy fix :/
        if(level.getBlockState(hPos).getBlock() instanceof PowderSnowBlock)
            hPos = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos);
        hPos = new BlockPos(hPos.getX(), Math.max(pos.getY(), hPos.getY()), hPos.getZ());

        CommonConfig config = CommonConfig.get();
        float variance = config.wind.base.strengthVariance;
        float strength = config.wind.base.strength;
        if(level.isRainingAt(hPos))
        {
            float mix = (level.getRainLevel(1) - 0.2f) * 1.25f;
            float mixStorm = 0;
            if(level.isThundering() || SIMPLECLOUDS_ENABLED)
            {
                mixStorm = (level.getThunderLevel(1) - 0.9f) * 10;
                if(SIMPLECLOUDS_ENABLED)
                    mixStorm = SimpleCloudsBridge.getRainLevel(posD.x, posD.y, posD.z, level);
                variance = Mth.lerp(Mth.lerp(config.wind.base.strengthVariance, config.wind.rain.strengthVariance, Math.clamp(mix, 0, 1)), config.wind.storm.strengthVariance, Math.clamp(mixStorm, 0, 1));
                strength = Mth.lerp(Mth.lerp(config.wind.base.strength, config.wind.rain.strength, Math.clamp(mix, 0, 1)), config.wind.storm.strength, Math.clamp(mixStorm, 0, 1));
            }
            else
            {
                variance = Mth.lerp(config.wind.base.strengthVariance, config.wind.rain.strengthVariance, Math.clamp(mix, 0, 1));
                strength = Mth.lerp(config.wind.base.strength, config.wind.rain.strength, Math.clamp(mix, 0, 1));
            }
        }

        clientVarianceOld = clientVarianceInterp;
        clientStrengthOld = clientStrengthInterp;
        clientVarianceInterp = expDecay(clientVarianceInterp, variance, 0.4f, 1/20f);
        clientStrengthInterp = expDecay(clientStrengthInterp, strength, 0.4f, 1/20f);
    }

    public static void clientRender(RenderFrameEvent.Pre event)
    {
        clientVariance = Mth.lerp(clientVarianceOld, clientVarianceInterp, event.getPartialTick().getRealtimeDeltaTicks());
        clientStrength = Mth.lerp(clientStrengthOld, clientStrengthInterp, event.getPartialTick().getRealtimeDeltaTicks());
    }

    private static float expDecay(float a, float b, float decay, float dt)
    {
        return (float)(b+(a-b)*Math.pow(Math.E, -decay*dt));
    }
}
