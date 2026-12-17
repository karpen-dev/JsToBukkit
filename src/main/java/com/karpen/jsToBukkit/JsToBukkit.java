package com.karpen.jsToBukkit;

import com.karpen.jsToBukkit.core.JsEnvironment;
import org.bukkit.command.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Objects;

public final class JsToBukkit extends JavaPlugin implements CommandExecutor {

    private JsEnvironment jsEnvironment;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        jsEnvironment = new JsEnvironment(this);
        jsEnvironment.initJsEnvironment();
    }

    @Override
    public void onDisable() {
        jsEnvironment.shutdown();
    }

    @Override
    public boolean onCommand(@NonNull CommandSender sender, @NonNull Command command, @NonNull String label, String @NonNull [] args) {
        if (jsEnvironment != null && jsEnvironment.getJsCommands() != null) {
            return jsEnvironment.getJsCommands().onCommandExecuted(command, sender, label, args);
        }
        return false;
    }

    public <C extends CommandExecutor, T extends TabCompleter> void registerMainCommand(C executor, T completer) {
        Objects.requireNonNull(getCommand("js")).setExecutor(executor);
        Objects.requireNonNull(getCommand("js")).setTabCompleter(completer);
    }
}