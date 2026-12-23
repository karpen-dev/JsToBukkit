package com.karpen.jsToBukkit.commands;

import com.karpen.jsToBukkit.core.command.JsCommands;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.checkerframework.checker.nullness.qual.NonNull;

@RequiredArgsConstructor
public class ScriptsExecutor implements CommandExecutor {
    private final JsCommands jsCommands;

    @Override
    public boolean onCommand(@NonNull CommandSender sender, @NonNull Command cmd, @NonNull String label, String @NonNull [] args) {
        return this.jsCommands.onCommandExecuted(cmd, sender, label, args);
    }

}
