package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import lombok.RequiredArgsConstructor;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public final class JsLoader {

    private final JsToBukkit plugin;
    private final JsEnvironment env;
    private final Map<String, JsScript> scripts = new LinkedHashMap<>();

    public synchronized void loadAll() {
        List<String> names = available();
        if (names.isEmpty()) {
            plugin.getLogger().info("No scripts found in " + plugin.getDataFolder().getPath()
                    + " - drop .js files there (see the examples folder).");

            return;
        }

        for (String name : names) {
            load(name);
        }
    }

    public synchronized void unloadAll() {
        List<String> names = new ArrayList<>(scripts.keySet());
        Collections.reverse(names);

        for (String name : names) {
            unload(name);
        }
    }

    public synchronized void reloadAll() {
        unloadAll();
        loadAll();
    }

    public synchronized boolean load(String name) {
        File file = fileOf(name);
        if (file == null || !file.isFile()) {
            return false;
        }

        unload(name);

        JsScript script = new JsScript(plugin, env, file, name);
        if (script.load()) {
            scripts.put(name, script);
            return true;
        }

        return false;
    }

    public synchronized void unload(String name) {
        JsScript script = scripts.remove(name);

        if (script == null) {
            return;
        }

        script.unload();
    }

    public synchronized boolean reload(String name) {
        return load(name);
    }

    public synchronized boolean isLoaded(String name) {
        return scripts.containsKey(name);
    }

    public synchronized List<String> loaded() {
        return new ArrayList<>(scripts.keySet());
    }

    public List<String> available() {
        File[] files = plugin.getDataFolder().listFiles((dir, n) -> n.endsWith(".js") && new File(dir, n).isFile());

        if (files == null) {
            return new ArrayList<>();
        }

        String[] names = Arrays.stream(files).map(File::getName).sorted().toArray(String[]::new);

        return new ArrayList<>(Arrays.asList(names));
    }

    public static String normalizeName(String name) {
        if (name == null || name.isEmpty() || name.contains("/") || name.contains("\\") || name.contains("..")) {
            return null;
        }

        return name.endsWith(".js") ? name : name + ".js";
    }

    private File fileOf(String name) {
        String n = normalizeName(name);
        return n == null ? null : new File(plugin.getDataFolder(), n);
    }
}
