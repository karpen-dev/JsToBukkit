package com.karpen.jsToBukkit.core.command;

import com.karpen.jsToBukkit.JsToBukkit;
import com.karpen.jsToBukkit.core.JsEnvironment;
import com.karpen.jsToBukkit.core.JsScript;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.mozilla.javascript.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class JsCommand extends Command {
    private final JsToBukkit plugin;
    private final JsEnvironment env;

    final JsScript owner;
    final Function handler;
    final Function tabCompleter;

    JsCommand(JsToBukkit plugin, JsEnvironment env, JsScript owner, String name, Function handler, Function tabCompleter,
              String description, String usage, List<String> aliases) {
        super(name, description, usage, aliases);

        this.plugin = plugin;
        this.env = env;

        this.owner = owner;
        this.handler = handler;
        this.tabCompleter = tabCompleter;
    }


    @Override
    public boolean execute(@NonNull CommandSender sender, @NonNull String label, String @NonNull [] args) {
        if (!testPermission(sender)) {
            return true;
        }

        try {
            Object result = env.run(cx -> {
                Scriptable scope = ScriptableObject.getTopLevelScope(handler);
                Object info = info(cx, scope, sender, label, args);
                return handler.call(cx, scope, scope, new Object[]{info});
            });

            if (result instanceof Boolean res && !res) {
                sender.sendMessage(getUsage().replace("<command>", label));
            }
        } catch (Throwable t) {
            env.report("Error in command /" + getName() + " (" + owner.getName() + ")", t);
            sender.sendMessage(plugin.message("error", "&cAn error occurred while running this command."));
        }

        return true;
    }

    @Override
    public List<String> tabComplete(@NonNull CommandSender sender, @NonNull String alias, String @NonNull [] args) {
        if (tabCompleter == null) {
            return new ArrayList<>();
        }

        try {
            Object result = env.run(cx -> {
                Scriptable scope = ScriptableObject.getTopLevelScope(tabCompleter);
                Object info = info(cx, scope, sender, alias, args);
                return tabCompleter.call(cx, scope, scope, new Object[]{info});
            });

            return toStrings(result);
        } catch (Throwable t) {
            env.report("Error in tab completion of /" + getName() + " (" + owner.getName() + ")", t);
            return new ArrayList<>();
        }
    }

    private Object info(Context cx, Scriptable scope, CommandSender sender, String label, String[] args) {
        Scriptable info = cx.newObject(scope);

        ScriptableObject.putProperty(info, "sender", Context.javaToJS(sender, scope));
        ScriptableObject.putProperty(info, "player",
                sender instanceof Player ? Context.javaToJS(sender, scope) : null);
        ScriptableObject.putProperty(info, "command", Context.javaToJS(this, scope));
        ScriptableObject.putProperty(info, "label", label);
        ScriptableObject.putProperty(info, "name", getName());

        Object[] jsArgs = new Object[args.length];

        System.arraycopy(args, 0, jsArgs, 0, args.length);
        ScriptableObject.putProperty(info, "args", cx.newArray(scope, jsArgs));

        return info;
    }

    private List<String> toStrings(Object value) {
        List<String> out = new ArrayList<>();
        if (value instanceof Wrapper) {
            value = ((Wrapper) value).unwrap();
        }
        if (value instanceof Collection) {
            for (Object o : (Collection<?>) value) {
                out.add(Context.toString(o));
            }
        } else if (value instanceof Object[]) {
            for (Object o : (Object[]) value) {
                out.add(Context.toString(o));
            }
        }
        return out;
    }
}
