package com.karpen.tsToBukket.managers;

import com.karpen.tsToBukket.TsToBukket;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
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

public class CommandManager implements CommandExecutor {

    @Getter
    private final Map<String, Function> commandHandlers = new HashMap<>();

    private final Context rhino;

    public CommandManager(Context rhino) {
        this.rhino = rhino;
    }

    public void registerJsCommand(String commandName, Function callback) {
        commandHandlers.put(commandName.toLowerCase(), callback);

        try {
            Field commandMapField = SimplePluginManager.class.getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap) commandMapField.get(Bukkit.getPluginManager());

            Constructor<PluginCommand> constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
            constructor.setAccessible(true);
            PluginCommand cmd = constructor.newInstance(commandName, this);

            cmd.setDescription("Command from JavaScript");
            cmd.setUsage("/" + commandName);
            cmd.setExecutor(TsToBukket.getInstance());

            commandMap.register(TsToBukket.getInstance().getName(), cmd);

            TsToBukket.getInstance().getLogger().info("Command registered: /" + commandName);
        } catch (Exception e) {
            TsToBukket.getInstance().getLogger().severe("Error registration: " + e.getMessage());
        }
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        Function handler = commandHandlers.get(command.getName().toLowerCase());

        if (handler != null) {
            try {
                Scriptable commandInfo = rhino.newObject(rhino.initStandardObjects());
                ScriptableObject.putProperty(commandInfo, "sender", Context.javaToJS(commandSender, commandInfo));
                ScriptableObject.putProperty(commandInfo, "command", Context.javaToJS(command, commandInfo));
                ScriptableObject.putProperty(commandInfo, "label", s);
                ScriptableObject.putProperty(commandInfo, "args", Context.javaToJS(strings, commandInfo));

                Object result = handler.call(rhino, rhino.initStandardObjects(), handler, new Object[]{commandInfo});
                return result instanceof Boolean ? (Boolean) result : true;
            } catch (Exception e) {
                TsToBukket.getInstance().getLogger().severe("Error with execution command: " + e.getMessage());
                commandSender.sendMessage("§cError with execution command");
                return true;
            }
        }

        return false;
    }

    public void shutDown() {
        commandHandlers.clear();
    }
}
