package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.json.JsonParser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@RequiredArgsConstructor
public final class JsScript {

    private static final String MODULE_HEAD =
                      "(function (exports, module, __filename, __dirname) { "
                    + "var require = function (id) { return __host.require(id, __filename); }; ";

    private static final String ENTRY_TAIL =
                      "\n;__host.hooks(typeof onEnable === 'function' ? onEnable : null,"
                    + " typeof onDisable === 'function' ? onDisable : null);\n})";

    private static final String MODULE_TAIL = "\n})";

    @Getter
    private final JsToBukkit plugin;

    @Getter
    private final JsEnvironment env;

    @Getter
    private final File file;

    @Getter
    private final String name;

    @Getter
    private Scriptable scope;

    @Getter
    private volatile boolean active;

    @Getter
    private boolean enabled;

    private final Map<String, Object> builtins = new HashMap<>();
    private final Map<String, Scriptable> moduleCache = new HashMap<>();
    private final List<Function> enableHooks = new ArrayList<>();
    private final List<Function> disableHooks = new ArrayList<>();
    private final Set<Integer> taskIds = ConcurrentHashMap.newKeySet();

    public boolean load() {
        active = true;

        try {
            env.run(cx -> {
                scope = cx.newObject(env.getSharedScope());
                scope.setPrototype(env.getSharedScope());
                scope.setParentScope(null);

                ScriptHost host = new ScriptHost(this);
                ((ScriptableObject) scope).defineProperty("__host", Context.javaToJS(host, scope),
                        ScriptableObject.DONTENUM);

                Function init = (Function) cx.evaluateString(scope, env.getInitSource(), "init.js", 1, null);
                init.call(cx, scope, scope, new Object[]{Context.javaToJS(host, scope), scope});

                Scriptable module = execute(cx, file, true);
                Object exports = ScriptableObject.getProperty(module, "exports");

                if (exports instanceof Scriptable) {
                    addHook(enableHooks, ScriptableObject.getProperty((Scriptable) exports, "onEnable"));
                    addHook(disableHooks, ScriptableObject.getProperty((Scriptable) exports, "onDisable"));
                }

                return null;
            });

            enabled = true;

            for (Function hook : new ArrayList<>(enableHooks)) {
                env.invoke(hook);
            }

            plugin.getLogger().info("Script loaded: " + name);

            return true;
        } catch (Throwable t) {
            env.report("Failed to load script " + name, t);
            dispose();

            return false;
        }
    }

    public void unload() {
        if (enabled) {
            for (Function hook : new ArrayList<>(disableHooks)) {
                try {
                    env.invoke(hook);
                } catch (Throwable t) {
                    env.report("Error in onDisable of " + name, t);
                }
            }
        }
        dispose();
        plugin.getLogger().info("Script unloaded: " + name);
    }

    private void dispose() {
        active = false;
        enabled = false;

        env.getEvents().unregisterOwner(this);
        env.getCommands().unregisterOwner(this);

        for (int id : taskIds) {
            try {
                Bukkit.getScheduler().cancelTask(id);
            } catch (RuntimeException ignored) {
            }
        }

        taskIds.clear();
        enableHooks.clear();
        disableHooks.clear();
        moduleCache.clear();
        builtins.clear();
    }

    public void addHook(boolean enable, Object fn) {
        addHook(enable ? enableHooks : disableHooks, fn);
    }

    private static void addHook(List<Function> hooks, Object fn) {
        if (fn instanceof Function && !hooks.contains(fn)) {
            hooks.add((Function) fn);
        }
    }

    public void registerBuiltin(String id, Object module) {
        builtins.put(id, module);
    }

    public void callSafely(Function fn, Object... args) {
        if (!active) {
            return;
        }

        try {
            env.invoke(fn, args);
        } catch (Throwable t) {
            env.report("Error in " + name, t);
        }
    }

    public int schedule(Function fn, long delay, long period, boolean async) {
        final int[] id = {-1};
        Runnable runnable = () -> {
            if (period <= 0) {
                taskIds.remove(id[0]);
            }
            callSafely(fn);
        };

        int taskId;
        if (async) {
            taskId = Bukkit.getScheduler().runTaskAsynchronously(plugin, runnable).getTaskId();
        } else if (period > 0) {
            taskId = Bukkit.getScheduler().runTaskTimer(plugin, runnable, delay, period).getTaskId();
        } else if (delay > 0) {
            taskId = Bukkit.getScheduler().runTaskLater(plugin, runnable, delay).getTaskId();
        } else {
            taskId = Bukkit.getScheduler().runTask(plugin, runnable).getTaskId();
        }

        id[0] = taskId;
        taskIds.add(taskId);

        return taskId;
    }

    public void cancelTask(int id) {
        if (taskIds.remove(id)) {
            Bukkit.getScheduler().cancelTask(id);
        }
    }

    Object require(String id, String fromFile) {
        String clean = id.startsWith("node:") ? id.substring(5) : id;
        if (builtins.containsKey(clean)) {
            return builtins.get(clean);
        }

        if (!(clean.startsWith("./") || clean.startsWith("../") || clean.startsWith("/"))) {
            throw ScriptHost.jsError("Cannot find module '" + id + "'. Built-in modules: "
                    + builtins.keySet() + ". Use a relative path (./file.js) for your own modules.");
        }

        try {
            File base = clean.startsWith("/")
                    ? new File(plugin.getDataFolder(), clean.substring(1))
                    : new File(new File(fromFile).getParentFile(), clean);

            File target = resolve(base);

            if (target == null) {
                throw ScriptHost.jsError("Cannot find module '" + id + "' (from " + new File(fromFile).getName() + ")");
            }

            File root = plugin.getDataFolder().getCanonicalFile();
            File canonical = target.getCanonicalFile();
            if (!canonical.toPath().startsWith(root.toPath())) {
                throw ScriptHost.jsError("Module '" + id + "' is outside the plugin folder");
            }

            String key = canonical.getPath();
            Scriptable cached = moduleCache.get(key);
            if (cached != null) {
                return ScriptableObject.getProperty(cached, "exports");
            }

            Context cx = Context.getCurrentContext();
            if (canonical.getName().endsWith(".json")) {
                String text = Files.readString(canonical.toPath(), StandardCharsets.UTF_8);
                Object parsed = new JsonParser(cx, scope).parseValue(text);

                Scriptable module = cx.newObject(scope);
                ScriptableObject.putProperty(module, "exports", parsed);

                moduleCache.put(key, module);

                return parsed;
            }

            Scriptable module = execute(cx, canonical, false);

            return ScriptableObject.getProperty(module, "exports");
        } catch (IOException | JsonParser.ParseException e) {
            throw ScriptHost.jsError("Cannot load module '" + id + "': " + e.getMessage());
        }
    }

    private static File resolve(File base) {
        File[] candidates = {
                base,
                new File(base.getPath() + ".js"),
                new File(base.getPath() + ".json"),
                new File(base, "index.js")
        };

        for (File candidate : candidates) {
            if (candidate.isFile()) {
                return candidate;
            }
        }

        return null;
    }

    private Scriptable execute(Context cx, File source, boolean entry) {
        String text;

        try {
            text = Files.readString(source.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw ScriptHost.jsError("Cannot read " + source.getName() + ": " + e.getMessage());
        }

        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }

        String wrapped = MODULE_HEAD + text + (entry ? ENTRY_TAIL : MODULE_TAIL);
        Function wrapper = (Function) cx.evaluateString(scope, wrapped, source.getName(), 1, null);

        Scriptable module = cx.newObject(scope);
        Scriptable exports = cx.newObject(scope);

        ScriptableObject.putProperty(module, "exports", exports);
        ScriptableObject.putProperty(module, "id", source.getName());
        ScriptableObject.putProperty(module, "filename", source.getAbsolutePath());

        moduleCache.put(source.getAbsoluteFile().toPath().normalize().toString(), module);

        try {
            moduleCache.put(source.getCanonicalPath(), module);
        } catch (IOException ignored) {
        }

        try {
            wrapper.call(cx, scope, exports,
                    new Object[]{exports, module, source.getAbsolutePath(), source.getAbsoluteFile().getParent()});
        } catch (RuntimeException e) {
            moduleCache.values().removeIf(m -> m == module);
            throw e;
        }

        return module;
    }
}
