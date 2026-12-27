package net.conczin.immersive_paintings.registry;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.conczin.immersive_paintings.Painting;
import net.conczin.immersive_paintings.ServerPaintingManager;
import net.conczin.immersive_paintings.network.payload.c2s.PaintingDeletePayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class Command {
    private static final DynamicCommandExceptionType ERROR_UNKNOWN_AUTHOR = new DynamicCommandExceptionType(
            author -> Component.translatable("immersive_paintings.command.error.no_player", author));

    public static void register(Consumer<LiteralArgumentBuilder<CommandSourceStack>> consumer,
                                Predicate<CommandSourceStack> permission) {
        // Command boxes need a loader-supported permission check and a serializable argument.
        consumer.accept(Commands.literal("immersive_paintings")
                .requires(permission)
                .then(Commands.literal("delete")
                        .then(Commands.argument("author", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly((server, context, builder) ->
                                        SuggestionContext.suggest(ServerPaintingManager.getCustomPaintings(server)
                                                .values().stream()
                                                .filter(painting -> !painting.is(Painting.Type.DATAPACK))
                                                .map(Painting::author)
                                                .distinct(), builder)))
                                .executes(Command::deleteByAuthor))));
    }

    private static int deleteByAuthor(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        String author = StringArgument.getString(context, "author");
        Identifier painting = ServerPaintingManager.getCustomPaintings(source.getServer()).entrySet().stream()
                .filter(entry -> !entry.getValue().is(Painting.Type.DATAPACK) && entry.getValue().author().equals(author))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> ERROR_UNKNOWN_AUTHOR.create(author));

        new PaintingDeletePayload(painting, true).handle(player, Runnable::run);
        source.sendSuccess(() -> Component.translatable("immersive_paintings.command.success.delete", author), true);
        return com.mojang.brigadier.Command.SINGLE_SUCCESS;
    }
}
