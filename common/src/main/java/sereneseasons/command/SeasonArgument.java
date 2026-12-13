/*******************************************************************************
 * Copyright 2024, the Glitchfiend Team.
 * All rights reserved.
 ******************************************************************************/
package sereneseasons.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringRepresentableArgument;
import sereneseasons.api.season.Season;

public class SeasonArgument extends StringRepresentableArgument<Season.SubSeason>
{
    public static final SeasonArgument INSTANCE = new SeasonArgument();
    public static final SerializableArgument.Type<SeasonArgument> TYPE = SerializableArgument.singletonType(INSTANCE);

    private SeasonArgument() {
        super(Season.SubSeason.CODEC, Season.SubSeason::values);
    }

    @Override
    public SerializableArgument.Type<SeasonArgument> type()
    {
        return TYPE;
    }

    public static ArgumentType<Season.SubSeason> season()
    {
        return INSTANCE.toBrigadier();
    }

    public static Season.SubSeason getSeason(CommandContext<CommandSourceStack> context, String s) {
        return context.getArgument(s, Season.SubSeason.class);
    }
}

