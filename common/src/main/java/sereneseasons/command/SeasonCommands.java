package sereneseasons.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import glitchcore.event.server.RegisterCommandsEvent;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.resources.Identifier;
import sereneseasons.core.SereneSeasons;

import java.util.function.BiConsumer;

public class SeasonCommands
{
    public static void onRegisterCommands(RegisterCommandsEvent event)
    {
        event.getDispatcher().register(
                LiteralArgumentBuilder.<CommandSourceStack>literal("season")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(CommandSetSeason.register())
                        .then(CommandGetSeason.register())
        );
    }

    public static void registerArguments(BiConsumer<Identifier, SerializableArgument.Type<?>> func)
    {
        register(func, "season", SeasonArgument.TYPE);
    }

    private static SerializableArgument.Type<?> register(BiConsumer<Identifier, SerializableArgument.Type<?>> func, String name, SerializableArgument.Type<?> type)
    {
        func.accept(Identifier.fromNamespaceAndPath(SereneSeasons.MOD_ID, name), type);
        return type;
    }
}
