package com.ashley.questcompat;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.minecraft.gametest.framework.GameTestRegistry;
import java.util.Set;

/** Dev-only selection of our tests. Vendor jars remain byte-for-byte untouched. */
@EventBusSubscriber(modid=QuestCompat.MOD_ID)
public final class VerificationSetup {
    static {
        // ClientHooks initializes development GameTests before common-setup work runs.
        // Rendering smoke tests need no vendor GameTests or their optional integrations.
        if(Boolean.getBoolean("crimequestaddons.clientSmoke"))try{var flag=GameTestHooks.class.getDeclaredField("registeredGametests");flag.setAccessible(true);flag.setBoolean(null,true);}catch(Exception e){throw new ExceptionInInitializerError(e);}
    }
    @SubscribeEvent public static void setup(FMLCommonSetupEvent event){
        if(!Boolean.getBoolean("crimequestaddons.isolatedTests"))return;
        event.enqueueWork(()->{try{
            var suites = Boolean.getBoolean("crimeadditions.questStatisticsChecks")
                    ? new Class<?>[]{QuestStatisticsTests.class}
                    : new Class<?>[]{CompatTests.class,FeatureTests.class,QuestStatisticsTests.class};
            for(Class<?> suite:suites)for(var method:suite.getDeclaredMethods())com.ashley.crimeadditions.gametest.VerificationReporting.register(method,Set.of("crimequestaddons"));
            var flag=GameTestHooks.class.getDeclaredField("registeredGametests");flag.setAccessible(true);flag.setBoolean(null,true);
        }catch(Exception e){throw new IllegalStateException("Failed to select isolated addon tests",e);}});
    }
}
