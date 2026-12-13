/*******************************************************************************
 * Copyright 2022, the Glitchfiend Team.
 * All rights reserved.
 ******************************************************************************/
package sereneseasons.datagen;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import sereneseasons.core.SereneSeasons;
import sereneseasons.datagen.models.SSModelProvider;
import sereneseasons.datagen.provider.SSLootTableProvider;
import sereneseasons.datagen.provider.SSRecipeProvider;
import sereneseasons.datagen.tags.SSBiomeTagsProvider;
import sereneseasons.datagen.tags.SSBlockTagsProvider;
import sereneseasons.datagen.tags.SSItemTagsProvider;

@EventBusSubscriber(modid = SereneSeasons.MOD_ID)
public class DataGenerationHandler
{
    @SubscribeEvent
    public static void onGatherRegistries(GatherDataRegistryEntriesEvent event)
    {
        // Loot tables and recipes
        event.add(Registries.LOOT_TABLE, SSLootTableProvider.create())
            .add(SSRecipeProvider.create());
    }

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent.Client event)
    {
        // Tags
        event.addProvider(SSBlockTagsProvider::new);
        event.addProvider(SSItemTagsProvider::new);
        event.addProvider(SSBiomeTagsProvider::new);

        // Client
        event.addProvider(SSModelProvider::new);
    }
}
