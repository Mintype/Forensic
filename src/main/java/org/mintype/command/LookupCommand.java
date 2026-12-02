package org.mintype.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.mintype.Forensic;
import org.mintype.database.model.LogEntry;
import org.mintype.logging.LogFormatter;

import java.util.List;

public class LookupCommand {

    public static final int LOGS_PER_PAGE = 10;

    public static LiteralArgumentBuilder<CommandSourceStack> register() {
        return Commands.literal("lookup")
                .then(
                        Commands.argument(
                                        "range",
                                        IntegerArgumentType.integer(1)
                                )
                                .then(
                                        Commands.argument(
                                                        "page",
                                                        IntegerArgumentType.integer(1)
                                                )
                                                .executes(context -> {

                                                    ServerPlayer player =
                                                            context.getSource()
                                                                    .getPlayerOrException();

                                                    int range =
                                                            IntegerArgumentType.getInteger(
                                                                    context,
                                                                    "range"
                                                            );

                                                    int page =
                                                            IntegerArgumentType.getInteger(
                                                                    context,
                                                                    "page"
                                                            );

                                                    return lookup(player, range, page);
                                                })
                                )
                                .executes(context -> {

                                    ServerPlayer player =
                                            context.getSource()
                                                    .getPlayerOrException();

                                    int range =
                                            IntegerArgumentType.getInteger(
                                                    context,
                                                    "range"
                                            );

                                    return lookup(player, range, 1);
                                })
                );
    }

    private static int lookup(
            ServerPlayer player,
            int range,
            int page
    ) {

        int x = player.getBlockX();
        int y = player.getBlockY();
        int z = player.getBlockZ();

        String world = player.level().dimension().identifier().getPath();

        int total = Forensic.database.countLookupLogs(
                world,
                x,
                y,
                z,
                range,
                null, // time
                null, // player
                null  // action
        );

        int maxPage = Math.max(1, (int) Math.ceil((double) total / LOGS_PER_PAGE));

        page = Math.min(page, maxPage);

        int offset = (page - 1) * LOGS_PER_PAGE;

        List<LogEntry> logs = Forensic.database.lookupLogs(
                world,
                x,
                y,
                z,
                range,
                null, // time
                null, // player
                null, // action
                LOGS_PER_PAGE,
                offset
        );

        MutableComponent message = LogFormatter.formatLogs(logs);

        if (maxPage > 1) {
            message.append(LogFormatter.paginationFooter(range, page, maxPage));
        }

        player.sendSystemMessage(message);

        return logs.size();
    }
}
