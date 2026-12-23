package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.mozilla.javascript.*;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class ScriptHost {

    private final JsScript script;
    private final JsEnvironment env;
    private final JsToBukkit plugin;

    ScriptHost(JsScript script) {
        this.script = script;
        this.env = script.getEnv();
        this.plugin = script.getPlugin();
    }

    public void hooks(Object enable, Object disable) {
        script.addHook(true, enable);
        script.addHook(false, disable);
    }

    public void onEnable(Object fn) {
        script.addHook(true, function(fn, "onEnable callback"));
    }

    public void onDisable(Object fn) {
        script.addHook(false, function(fn, "onDisable callback"));
    }

    public void registerModule(Object id, Object module) {
        script.registerBuiltin(Context.toString(id), module);
    }

    public Object require(Object id, Object from) {
        return script.require(Context.toString(id), Context.toString(from));
    }

    public String scriptName() {
        return script.getName();
    }

    public String dataFolder() {
        return plugin.getDataFolder().getPath();
    }

    public Server server() {
        return Bukkit.getServer();
    }

    public void log(Object level, Object message) {
        String msg = "[" + script.getName() + "] " + Context.toString(message);
        switch (Context.toString(level).toLowerCase(Locale.ROOT)) {
            case "warning", "warn" -> plugin.getLogger().warning(msg);
            case "severe", "error" -> plugin.getLogger().severe(msg);
            default -> plugin.getLogger().info(msg);
        }
    }

    public void onCommand(Object name, Object callback, Object options) {
        Function handler = function(callback, "Command callback");

        Object tabObj = prop(options, "tabCompleter");
        if (tabObj == null) {
            tabObj = prop(options, "tabComplete");
        }
        Function tabCompleter = tabObj != null ? function(tabObj, "Tab completer") : null;

        String description = str(prop(options, "description"));
        String usage = str(prop(options, "usage"));
        String permission = str(prop(options, "permission"));
        List<String> aliases = toStrings(prop(options, "aliases"));

        try {
            env.getCommands().register(
                    script,
                    Context.toString(name),
                    handler,
                    tabCompleter,
                    description,
                    usage,
                    permission,
                    aliases
            );
        } catch (IllegalArgumentException e) {
            throw jsError(e.getMessage());
        }
    }

    public void onEvent(Object name, Object callback, Object options) {
        Function fn = function(callback, "Event callback");
        EventPriority priority = EventPriority.NORMAL;

        boolean ignoreCancelled = false;

        Object p = prop(options, "priority");
        if (p != null) {
            try {
                priority = EventPriority.valueOf(Context.toString(p).toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw jsError("Unknown event priority '" + Context.toString(p)
                        + "' (use LOWEST, LOW, NORMAL, HIGH, HIGHEST or MONITOR)");
            }
        }

        Object ignore = prop(options, "ignoreCancelled");
        if (ignore != null) {
            ignoreCancelled = Context.toBoolean(ignore);
        }

        try {
            env.getEvents().register(script, Context.toString(name), fn, priority, ignoreCancelled);
        } catch (IllegalArgumentException e) {
            throw jsError(e.getMessage());
        }
    }

    public int runTask(Object fn) {
        return script.schedule(function(fn, "Task"), 0, 0, false);
    }

    public int runTaskAsync(Object fn) {
        return script.schedule(function(fn, "Task"), 0, 0, true);
    }

    public int runTaskLater(Object fn, Object delayTicks) {
        return script.schedule(function(fn, "Task"), number(delayTicks, 0), 0, false);
    }

    public int runTaskTimer(Object fn, Object delayTicks, Object periodTicks) {
        return script.schedule(function(fn, "Task"), number(delayTicks, 0), Math.max(1, number(periodTicks, 1)), false);
    }

    public void cancelTask(Object id) {
        if (id instanceof Number) {
            script.cancelTask(((Number) id).intValue());
        }
    }

    public Object type(Object className) {
        String n = Context.toString(className);
        try {
            Class<?> c = Class.forName(n, true, plugin.getClass().getClassLoader());
            return new NativeJavaClass(script.getScope(), c);
        } catch (ClassNotFoundException | LinkageError e) {
            throw jsError("Java class not found: " + n);
        }
    }

    public Player getPlayer(Object name) {
        return Bukkit.getPlayerExact(Context.toString(name));
    }

    public String color(Object text) {
        return ChatColor.translateAlternateColorCodes('&', Context.toString(text));
    }

    public void broadcast(Object text) {
        Bukkit.broadcastMessage(Context.toString(text));
    }

    public boolean dispatchCommand(Object command) {
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), Context.toString(command));
    }

    public boolean exists(Object path) {
        return dataFile(path).exists();
    }

    public String readFile(Object path) {
        try {
            return Files.readString(dataFile(path).toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw jsError("Cannot read " + Context.toString(path) + ": " + e.getMessage());
        }
    }

    public void writeFile(Object path, Object text) {
        File f = dataFile(path);
        try {
            File parent = f.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }

            Files.writeString(f.toPath(), Context.toString(text), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw jsError("Cannot write " + Context.toString(path) + ": " + e.getMessage());
        }
    }

    private File dataFile(Object path) {
        try {
            File root = plugin.getDataFolder().getCanonicalFile();
            File f = new File(root, Context.toString(path)).getCanonicalFile();

            if (!f.toPath().startsWith(root.toPath())) {
                throw jsError("Path is outside the plugin folder: " + Context.toString(path));
            }

            return f;
        } catch (IOException e) {
            throw jsError("Bad path: " + Context.toString(path));
        }
    }

    static EcmaError jsError(String message) {
        return ScriptRuntime.constructError("Error", message);
    }

    private static Function function(Object o, String what) {
        if (o instanceof Function func) {
            return func;
        }

        throw jsError(what + " must be a function");
    }

    private static long number(Object o, long fallback) {
        return o instanceof Number num ? num.longValue() : fallback;
    }

    private static String str(Object o) {
        return o == null ? null : Context.toString(o);
    }

    private static Object prop(Object options, String name) {
        if (!(options instanceof Scriptable)) {
            return null;
        }

        Object value = ScriptableObject.getProperty((Scriptable) options, name);
        if (value == Scriptable.NOT_FOUND || value == null || value instanceof Undefined) {
            return null;
        }

        return value;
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
