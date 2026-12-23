package com.karpen.jsToBukkit.commands;

import com.karpen.jsToBukkit.JsToBukkit;
import com.karpen.jsToBukkit.core.JsEnvironment;
import com.karpen.jsToBukkit.core.JsLoader;
import lombok.RequiredArgsConstructor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@RequiredArgsConstructor
public final class Js implements CommandExecutor, TabCompleter {

    private static final String PERMISSION = "jstobukkit.*";
    private static final List<String> SUBCOMMANDS = List.of("reload", "reloadscript", "load", "unload", "list");

    private final JsToBukkit plugin;
    private final JsEnvironment env;

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(plugin.message("perms", "You can't using this."));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(plugin.message("args", "Unknown command."));
            return true;
        }

        JsLoader loader = env.getLoader();

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload":
                plugin.reloadConfig();
                loader.reloadAll();
                sender.sendMessage(plugin.message("reloaded", "Success reloaded"));
                break;

            case "list": {
                List<String> loaded = loader.loaded();
                sender.sendMessage(plugin.message("list", "Loaded scripts (%count%): %scripts%")
                        .replace("%count%", String.valueOf(loaded.size()))
                        .replace("%scripts%", loaded.isEmpty() ? "-" : String.join(", ", loaded)));
                break;
            }

            case "reloadscript":
            case "load":
            case "unload": {
                if (args.length < 2) {
                    sender.sendMessage(plugin.message("args", "Unknown command."));
                    break;
                }
                String name = JsLoader.normalizeName(args[1]);
                if (name == null || !(loader.available().contains(name) || loader.isLoaded(name))) {
                    sender.sendMessage(plugin.message("script-not-found", "Script %script% not found")
                            .replace("%script%", args[1]));
                    break;
                }

                String action = args[0].toLowerCase(Locale.ROOT);
                if (action.equals("unload")) {
                    loader.unload(name);
                    sender.sendMessage(plugin.message("script-unloaded", "Unloaded %script%")
                            .replace("%script%", name));
                } else if (loader.reload(name)) {
                    sender.sendMessage(plugin.message("script-reloaded", "Success reloaded %script%")
                            .replace("%script%", name));
                } else {
                    sender.sendMessage(plugin.message("script-failed", "Failed to load %script% - see console")
                            .replace("%script%", name));
                }
                break;
            }

            default:
                sender.sendMessage(plugin.message("args", "Unknown command."));
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> suggestions = new ArrayList<>();
        if (!sender.hasPermission(PERMISSION) || env.getLoader() == null) {
            return suggestions;
        }

        if (args.length == 1) {
            suggestions.addAll(SUBCOMMANDS);
        } else if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "unload":
                    suggestions.addAll(env.getLoader().loaded());
                    break;
                case "load":
                case "reloadscript":
                    suggestions.addAll(env.getLoader().available());
                    break;
                default:
                    break;
            }
        }

        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        suggestions.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(prefix));

        return suggestions;
    }
}
