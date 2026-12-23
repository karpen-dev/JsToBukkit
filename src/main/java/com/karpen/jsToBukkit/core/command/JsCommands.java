package com.karpen.jsToBukkit.core.command;

import com.karpen.jsToBukkit.JsToBukkit;
import com.karpen.jsToBukkit.core.JsEnvironment;
import com.karpen.jsToBukkit.core.JsScript;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.mozilla.javascript.Function;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RequiredArgsConstructor
public final class JsCommands {
    private final JsToBukkit plugin;
    private final JsEnvironment env;

    private final Map<String, JsCommand> commands = new HashMap<>();
    private CommandMap commandMap;

    public synchronized void register(JsScript owner, String rawName, Function handler, Function tabCompleter,
                                      String description, String usage, String permission, List<String> aliases) {
        String name = normalize(rawName);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Command name must not be empty");
        }

        JsCommand existing = commands.get(name);
        if (existing != null) {
            throw new IllegalArgumentException("Command '/" + name + "' is already registered by script "
                    + existing.owner.getName());
        }

        List<String> cleanAliases = new ArrayList<>();
        for (String alias : aliases) {
            String a = normalize(alias);
            if (!a.isEmpty() && !a.equals(name)) {
                cleanAliases.add(a);
            }
        }

        JsCommand command = new JsCommand(
                plugin, env,
                owner, name, handler, tabCompleter,
                description == null || description.isEmpty() ? "Command from " + owner.getName() : description,
                usage == null || usage.isEmpty() ? "/" + name : usage,
                cleanAliases);

        if (permission != null && !permission.isEmpty()) {
            command.setPermission(permission);
        }

        commandMap().register(plugin.getName().toLowerCase(Locale.ROOT), command);
        commands.put(name, command);

        refreshClients();

        plugin.getLogger().info("Command registered: /" + name + " (" + owner.getName() + ")");
    }

    public synchronized void unregisterOwner(JsScript owner) {
        boolean changed = false;

        for (JsCommand command : new ArrayList<>(commands.values())) {
            if (command.owner == owner) {
                remove(command);
                changed = true;
            }
        }

        if (changed) {
            refreshClients();
        }
    }

    public synchronized void unregisterAll() {
        for (JsCommand command : new ArrayList<>(commands.values())) {
            remove(command);
        }

        refreshClients();
    }

    private void remove(JsCommand command) {
        commands.remove(command.getName());

        try {
            CommandMap map = commandMap();
            Object known = map.getClass().getMethod("getKnownCommands").invoke(map);

            if (known instanceof Map) {
                ((Map<?, ?>) known).values().removeIf(c -> c == command);
            }

            command.unregister(map);
        } catch (ReflectiveOperationException | RuntimeException e) {
            plugin.getLogger().warning("Could not unregister /" + command.getName() + ": " + e.getMessage());
        }
    }

    private static String normalize(String name) {
        String n = name == null ? "" : name.trim();

        if (n.startsWith("/")) {
            n = n.substring(1);
        }

        return n.toLowerCase(Locale.ROOT);
    }

    private CommandMap commandMap() {
        if (commandMap != null) {
            return commandMap;
        }

        try {
            Method method = Bukkit.getServer().getClass().getMethod("getCommandMap");
            commandMap = (CommandMap) method.invoke(Bukkit.getServer());
        } catch (ReflectiveOperationException ignored) {
        }

        if (commandMap == null) {
            try {
                Object manager = Bukkit.getPluginManager();
                Field field = manager.getClass().getDeclaredField("commandMap");
                field.setAccessible(true);
                commandMap = (CommandMap) field.get(manager);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot access the server command map", e);
            }
        }

        return commandMap;
    }

    private void refreshClients() {
        try {
            Object server = Bukkit.getServer();
            Method sync = server.getClass().getDeclaredMethod("syncCommands");
            sync.setAccessible(true);
            sync.invoke(server);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }

        try {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.updateCommands();
            }
        } catch (RuntimeException | LinkageError ignored) {
        }
    }

    public boolean onCommandExecuted(Command cmd, CommandSender sender, String label, String[] args) {
        JsCommand jsCommand = commands.get(normalize(cmd.getName()));

        if (jsCommand != null) {
            return jsCommand.execute(sender, label, args);
        }

        return false;
    }

}
