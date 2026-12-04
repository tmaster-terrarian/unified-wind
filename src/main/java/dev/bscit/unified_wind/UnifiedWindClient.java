package dev.bscit.unified_wind;

import dev.bscit.unified_wind.api.DefaultWindDriver;
import me.shedaniel.autoconfig.AutoConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = UnifiedWind.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = UnifiedWind.MODID, value = Dist.CLIENT)
public class UnifiedWindClient
{
    public UnifiedWindClient(IEventBus modEventBus, ModContainer container)
    {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) ->
            AutoConfig.getConfigScreen(CommonConfig.class, parent).get()
        );
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event)
    {
        // Some client setup code
        UnifiedWind.LOGGER.info("HELLO FROM CLIENT SETUP");
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event)
    {
        if(UnifiedWind.getCurrentWindDriver() instanceof DefaultWindDriver)
            DefaultWindDriver.clientTick(event);
    }

    @SubscribeEvent
    public static void onRender(RenderFrameEvent.Pre event)
    {
        if(UnifiedWind.getCurrentWindDriver() instanceof DefaultWindDriver)
            DefaultWindDriver.clientRender(event);
    }
}
