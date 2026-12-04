package dev.bscit.unified_wind;

import com.mojang.logging.LogUtils;
import dev.bscit.unified_wind.api.DefaultWindDriver;
import dev.bscit.unified_wind.api.WindData;
import dev.bscit.unified_wind.api.WindDriver;
import dev.bscit.unified_wind.api.drivers.*;
import dev.bscit.unified_wind.mixin.client.accessor.ParticleAccessor;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.PartitioningSerializer;
import me.shedaniel.autoconfig.serializer.Toml4jConfigSerializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.joml.Vector3d;
import org.slf4j.Logger;

@Mod(UnifiedWind.MODID)
public class UnifiedWind
{
    public static final String MODID = "unified_wind";
    private static final Logger LOGGER = LogUtils.getLogger();

    private static WindDriver currentDriver;

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public UnifiedWind(IEventBus modEventBus, ModContainer modContainer, Dist dist)
    {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (UnifiedWind) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // Register our mod's config
        AutoConfig.register(
            CommonConfig.class,
            PartitioningSerializer.wrap(Toml4jConfigSerializer::new)
        );
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        var config = CommonConfig.get();
        LOGGER.info(logCompat(config.compat.vanilla, "minecraft", "Vanilla"));
        LOGGER.info(logCompat(config.compat.burnt, "burnt", "Burnt"));
        LOGGER.info(logCompat(config.compat.particleRain, "particlerain", "Particle Rain"));
        LOGGER.info(logCompat(config.compat.sootyChimneys, "sootychimneys", "Sooty Chimneys"));
        LOGGER.info(logCompat(config.compat.simpleClouds, "simpleclouds", "Simple Clouds"));
        LOGGER.info(logCompat(config.compat.fallingLeaves, "fallingleaves", "Falling Leaves"));
        LOGGER.info(logCompat(config.compat.grassierGrass, "grassiergrass", "Grassier Grass"));
        LOGGER.info(logCompat(config.compat.visuality, "visuality", "Visuality"));
        LOGGER.info(logCompat(config.compat.particular, "particular", "Particular"));
        LOGGER.info(logCompat(config.compat.supplementaries, "supplementaries", "Supplementaries"));

        switch(config.compat.driver)
        {
            case INTEGRATED:
                break;
            case GRASSIER_GRASS:
                if(ModList.get().isLoaded("grassiergrass"))
                    currentDriver = new GrassierGrassDriver();
                break;
            case FALLING_LEAVES:
                if(ModList.get().isLoaded("fallingleaves"))
                    currentDriver = new FallingLeavesDriver();
                break;
            case WINDLINK:
                if(ModList.get().isLoaded("windlink"))
                    // windlink is strictly closed source, so we load it via reflection.
                    currentDriver = externalDriver("com.plunderpixels.wind.neoforge.UnifiedWindDriver");
                break;
            default:
                throw new IllegalStateException("Unexpected value: " + config.compat.driver);
        }
        if(currentDriver == null)
            currentDriver = new DefaultWindDriver();
    }

    private static WindDriver externalDriver(String className)
    {
        try
        {
            return (WindDriver)Class.forName(className).getDeclaredConstructor().newInstance();
        }
        catch(Throwable e)
        {
            LOGGER.error("Could not create wind driver from class path \"{}\", falling back to the integrated driver.", className, e);
            return null;
        }
    }

    private static String logCompat(boolean configCondition, String modId, String modName)
    {
        if(ModList.get().isLoaded(modId))
            return configCondition
                ? String.format("Enabling compat for %s (%s) [mod is present and config is enabled]", modName, modId)
                : String.format("Not enabling compat for %s (%s) [mod is present but config is disabled]", modName, modId);
        else
            return String.format("Not enabling compat for %s (%s) [mod is not present]", modName, modId);
    }

    public static WindData getWind(Level level, BlockPos pos, Vector3d subPos)
    {
        return currentDriver.windAt(level, pos, subPos);
    }
    public static WindData getWind(Level level, BlockPos pos)
    {
        return currentDriver.windAt(level, pos, new Vector3d(0.5, 0.5, 0.5));
    }
    public static WindData getWind(Level level, double x, double y, double z)
    {
        return currentDriver.windAt(level, BlockPos.containing(x, y, z), new Vector3d(x - Math.floor(x), y - Math.floor(y), z - Math.floor(z)));
    }

    // client-side ONLY methods: do NOT call these from the server!
    @OnlyIn(Dist.CLIENT)
    public static WindData getWind(BlockPos pos, Vector3d subPos)
    {
        return getWind(Minecraft.getInstance().level, pos, subPos);
    }
    @OnlyIn(Dist.CLIENT)
    public static WindData getWind(BlockPos pos)
    {
        return getWind(Minecraft.getInstance().level, pos);
    }
    @OnlyIn(Dist.CLIENT)
    public static WindData getWind(double x, double y, double z)
    {
        return getWind(Minecraft.getInstance().level, x, y, z);
    }

    public static double getAngle(double x, double z)
    {
        return -Math.atan2(x, z);
    }

    @Deprecated(forRemoval = true, since = "Should be replaced with getWind(level, x, y, z).getPlanarDirection()")
    public static float getWindAngle(double x, double y, double z, Level level)
    {
        return (float)getWind(level, x, y, z).getPlanarDirection();
    }

    // only safely callable on client side
    @Deprecated(forRemoval = true, since = "Should be replaced with getWind(x, y, z).getPlanarDirection()")
    @OnlyIn(Dist.CLIENT)
    public static double getWindAngle(double x, double y, double z)
    {
        return getWindAngle(x, y, z, Minecraft.getInstance().level);
    }

    public static float yLevelWindMultiplier(double y) {
        int transitionStart = 50;
        int transitionDistance = 40;
        return (float)Mth.clamp((y - (double)transitionStart) / (double)transitionDistance, (double)0.0F, (double)1.0F);
    }

    // only safely callable on client side
    @OnlyIn(Dist.CLIENT)
    public static void applyWindToParticle(Particle particle, boolean forced)
    {
        applyWindToParticleWithUnknownType(particle, forced);
    }

    // only safely callable on client side
    @OnlyIn(Dist.CLIENT)
    public static void applyWindToParticleWithUnknownType(Object particle, boolean forced)
    {
        var p = (ParticleAccessor)particle;
        Vector3d wind = UnifiedWind.getWind(p.unifiedWind$getX(), p.unifiedWind$getY(), p.unifiedWind$getZ()).getVelocity().mul(0.05f);
        if(forced)
        {
            p.unifiedWind$setXd(wind.x);
            p.unifiedWind$setZd(wind.z);
        }
        else
        {
            p.unifiedWind$setXd(p.unifiedWind$getXd() + 0.2 * (wind.x - p.unifiedWind$getXd()));
            p.unifiedWind$setZd(p.unifiedWind$getZd() + 0.2 * (wind.z - p.unifiedWind$getZd()));
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            // Some client setup code
            LOGGER.info("HELLO FROM CLIENT SETUP");
        }

        @SubscribeEvent
        public static void onTick(ClientTickEvent.Pre event)
        {
            if(currentDriver instanceof DefaultWindDriver)
                DefaultWindDriver.clientTick(event);
        }

        @SubscribeEvent
        public static void onRender(RenderFrameEvent.Pre event)
        {
            if(currentDriver instanceof DefaultWindDriver)
                DefaultWindDriver.clientRender(event);
        }
    }
}
