/*******************************************************************************
 * Copyright 2021, the Glitchfiend Team.
 * All rights reserved.
 ******************************************************************************/
package sereneseasons.season;

import glitchcore.event.EventManager;
import glitchcore.event.TickEvent;
import glitchcore.event.player.PlayerEvent;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import sereneseasons.api.SSGameRules;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonChangedEvent;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModPackets;
import sereneseasons.init.ModTags;
import sereneseasons.network.SyncSeasonCyclePacket;

import java.util.HashMap;

public class SeasonHandler implements SeasonHelper.ISeasonDataProvider
{
    public static final HashMap<Level, Long> lastDayTimes = new HashMap<>();
    public static final HashMap<Level, Integer> updateTicks = new HashMap<>();

    public static void onLevelTick(TickEvent.Level event)
    {
        if (event.getPhase() != TickEvent.Phase.START || event.getLevel().isClientSide() || !ModConfig.seasons.isDimensionWhitelisted(event.getLevel().dimension()))
            return;

        ServerLevel level = (ServerLevel)event.getLevel();
        long dayTime = level.getOverworldClockTime();
        long lastDayTime = lastDayTimes.getOrDefault(level, dayTime);
        lastDayTimes.put(level, dayTime);

        if (!ModConfig.seasons.progressSeasonWhileOffline)
        {
            MinecraftServer server = level.getServer();
            if (server != null && server.getPlayerList().getPlayerCount() == 0)
                return;
        }

        boolean timeSkipped = false;

        // Only tick seasons if the game rule is enabled
        if (level.getGameRules().get(SSGameRules.RULE_DOSEASONCYCLE))
        {
            long difference = dayTime - lastDayTime;
            if (difference != 0)
            {
                if (difference != 1)
                {
                    timeSkipped = true;
                }

                if (difference < 0)
                {
                    difference += 24000L;
                }

                SeasonSavedData savedData = getSeasonSavedData(level);
                prevServerSeasonCycleTicks.putIfAbsent(level.dimension(), savedData.seasonCycleTicks);
                savedData.seasonCycleTicks = (int)Math.floorMod(savedData.seasonCycleTicks + difference, (long)SeasonTime.ZERO.getCycleDuration());
                savedData.setDirty();
            }
        }

        int ticks = updateTicks.getOrDefault(level, 0) + 1;
        if (timeSkipped || ticks >= 20)
        {
            sendSeasonUpdate(level);
            ticks = 0;
        }
        updateTicks.put(level, ticks);
    }

    public static void onJoinLevel(PlayerEvent.JoinLevel event)
    {
        if (!(event.getPlayer() instanceof ServerPlayer player))
            return;

        Level level = player.level();
        SeasonSavedData savedData = getSeasonSavedData(level);
        ModPackets.HANDLER.sendToPlayer(new SyncSeasonCyclePacket(level.dimension(), savedData.seasonCycleTicks), player);
    }

    public static final HashMap<ResourceKey<Level>, Integer> prevServerSeasonCycleTicks = new HashMap<>();

    public static void sendSeasonUpdate(Level level)
    {
        if (level.isClientSide())
            return;

        SeasonSavedData savedData = getSeasonSavedData(level);

        // NOTE: The previous tick time is not necessary the current tick time - 1. This is why we have to store it in a map.
        SeasonTime newTime = new SeasonTime(savedData.seasonCycleTicks);
        SeasonTime prevTime = new SeasonTime(prevServerSeasonCycleTicks.computeIfAbsent(level.dimension(), (key) -> newTime.getSeasonCycleTicks()));

        Season.SubSeason prevSeason = prevTime.getSubSeason();
        Season.TropicalSeason prevTropicalSeason = prevTime.getTropicalSeason();
        Season.SubSeason newSeason = newTime.getSubSeason();
        Season.TropicalSeason newTropicalSeason = newTime.getTropicalSeason();

        // Update the previous time
        prevServerSeasonCycleTicks.put(level.dimension(), newTime.getSeasonCycleTicks());

        // Fire an event on standard season changes
        if (!prevSeason.equals(newSeason))
            EventManager.fire(new SeasonChangedEvent.Standard(level, prevSeason, newSeason));

        // Fire an event on tropical season changes
        if (!prevTropicalSeason.equals(newTropicalSeason))
            EventManager.fire(new SeasonChangedEvent.Tropical(level, prevTropicalSeason, newTropicalSeason));

        // Send the update packet
        ModPackets.HANDLER.sendToAll(new SyncSeasonCyclePacket(level.dimension(), savedData.seasonCycleTicks), ((ServerLevel)level).getServer());
    }

    public static final SavedDataType<SeasonSavedData> SAVED_DATA_TYPE = new SavedDataType<SeasonSavedData>(
            SeasonSavedData.DATA_IDENTIFIER, SeasonSavedData::new, SeasonSavedData.CODEC, DataFixTypes.LEVEL
    );
    
    public static SeasonSavedData getSeasonSavedData(Level w)
    {
        if (w.isClientSide() || !(w instanceof ServerLevel))
        {
            return null;
        }

        SavedDataStorage saveDataManager = ((ServerLevel)w).getChunkSource().getDataStorage();
        boolean uninitialized = saveDataManager.get(SAVED_DATA_TYPE) == null;
        SeasonSavedData savedData = saveDataManager.computeIfAbsent(SAVED_DATA_TYPE);

        if (uninitialized && ModConfig.seasons.startingSubSeason == 0)
        {
            savedData.seasonCycleTicks = (w.getRandom().nextInt(12)) * SeasonTime.ZERO.getSubSeasonDuration();
        }

        return savedData;
    }

    //
    // Used to implement getSeasonState in the API
    //

    @Override
    public ISeasonState getServerSeasonState(Level world)
    {
        SeasonSavedData savedData = getSeasonSavedData(world);
        return new SeasonTime(savedData.seasonCycleTicks);
    }

    @Override
    public ISeasonState getClientSeasonState(Level level)
    {
        int time = level != null ? SeasonHandlerClient.clientSeasonCycleTicks.getOrDefault(level.dimension(), 0) : 0;
    	return new SeasonTime(time);
    }

    @Override
    public boolean usesTropicalSeasons(Holder<Biome> biome)
    {
        return biome.is(ModTags.Biomes.TROPICAL_BIOMES);
    }

    @Override
    public boolean hasSeasons(Level level)
    {
        return level != null && ModConfig.seasons.isDimensionWhitelisted(level.dimension());
    }

    @Override
    public boolean changesGrassColor(Level level)
    {
        return ModConfig.seasons.changeGrassColor && hasSeasons(level);
    }

    @Override
    public boolean changesFoliageColor(Level level)
    {
        return ModConfig.seasons.changeFoliageColor && hasSeasons(level);
    }

    @Override
    public boolean changesBirchColor(Level level)
    {
        return ModConfig.seasons.changeBirchColor && hasSeasons(level);
    }
}
