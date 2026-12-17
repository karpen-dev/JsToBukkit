package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.SimplePluginManager;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

@RequiredArgsConstructor
public class JsCommands {
    private final JsToBukkit plugin;
    private final Context rhino;

    private final Map<String, Function> commandHandlers = new HashMap<>();

    public void registerJsCommand(String commandName, Function callback) {
        commandHandlers.put(commandName.toLowerCase(), callback);

        try {
            String cleanName = commandName.startsWith("/") ? commandName.substring(1) : commandName;
            commandHandlers.put(cleanName.toLowerCase(), callback);

            Field commandMapField = SimplePluginManager.class.getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap) commandMapField.get(Bukkit.getPluginManager());

            Constructor<PluginCommand> constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
            constructor.setAccessible(true);
            PluginCommand cmd = constructor.newInstance(cleanName, plugin);

            cmd.setDescription("Command from JavaScript");
            cmd.setUsage("/" + cleanName);
            cmd.setExecutor(plugin);

            commandMap.register(plugin.getName(), cmd);

            plugin.getLogger().info("Command registered: /" + commandName);
        } catch (Exception e) {
            plugin.getLogger().severe("Error registration: " + e.getMessage());
        }
    }

    public boolean onCommandExecuted(Command cmd, CommandSender sender, String label, String[] args) {
        Function handler = commandHandlers.get(cmd.getName().toLowerCase());
        if (handler != null) {
            Context cx = Context.enter();
            try {
                cx.setLanguageVersion(Context.VERSION_ES6);
                Scriptable scope = cx.initStandardObjects();

                Scriptable commandInfo = cx.newObject(scope);
                ScriptableObject.putProperty(commandInfo, "sender", Context.javaToJS(sender, scope));
                ScriptableObject.putProperty(commandInfo, "command", Context.javaToJS(cmd, scope));
                ScriptableObject.putProperty(commandInfo, "label", label);
                ScriptableObject.putProperty(commandInfo, "args", Context.javaToJS(args, scope));

                Object result = handler.call(cx, scope, handler, new Object[]{commandInfo});
                return !(result instanceof Boolean) || (Boolean) result;
            } catch (Exception e) {
                plugin.getLogger().severe("Error with execution command: " + e.getMessage());
                sender.sendMessage("§cError with execution command");
                return true;
            } finally {
                Context.exit();
            }
        }
        return false;
    }
}
