package com.karpen.jsToBukkit.core.event;

import com.karpen.jsToBukkit.JsToBukkit;
import com.karpen.jsToBukkit.core.JsEnvironment;
import com.karpen.jsToBukkit.core.JsScript;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.mozilla.javascript.Function;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RequiredArgsConstructor
public final class JsEvents {

    private static final String[] PACKAGES = {
            "org.bukkit.event.player.",
            "org.bukkit.event.block.",
            "org.bukkit.event.entity.",
            "org.bukkit.event.inventory.",
            "org.bukkit.event.server.",
            "org.bukkit.event.world.",
            "org.bukkit.event.weather.",
            "org.bukkit.event.vehicle.",
            "org.bukkit.event.hanging.",
            "org.bukkit.event.enchantment.",
            "org.bukkit.event.raid.",
            "org.bukkit.event.command.",
            "org.bukkit.event."
    };

    private final JsToBukkit plugin;
    private final JsEnvironment env;

    private final Map<String, Class<? extends Event>> classCache = new ConcurrentHashMap<>();
    private final Map<String, Dispatcher> dispatchers = new ConcurrentHashMap<>();

    public void register(JsScript owner, String eventName, Function callback,
                         EventPriority priority, boolean ignoreCancelled) {
        Class<? extends Event> type = resolve(eventName);
        String key = type.getName() + "|" + priority + "|" + ignoreCancelled;

        Dispatcher dispatcher = dispatchers.get(key);
        if (dispatcher == null) {
            dispatcher = new Dispatcher(type);

            try {
                Bukkit.getPluginManager().registerEvent(type, dispatcher, priority, dispatcher, plugin, ignoreCancelled);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Cannot listen to '" + eventName + "': " + e.getMessage(), e);
            }

            dispatchers.put(key, dispatcher);
        }

        dispatcher.getHandlers().add(new Handler(owner, callback, env));
    }

    public void unregisterOwner(JsScript owner) {
        for (Dispatcher dispatcher : dispatchers.values()) {
            dispatcher.getHandlers().removeIf(h -> h.getOwner() == owner);
        }
    }

    public void clear() {
        for (Dispatcher dispatcher : dispatchers.values()) {
            dispatcher.getHandlers().clear();
        }
    }

    public Class<? extends Event> resolve(String name) {
        Class<? extends Event> cached = classCache.get(name);
        if (cached != null) {
            return cached;
        }

        ClassLoader loader = plugin.getClass().getClassLoader();
        List<String> candidates = new ArrayList<>();

        if (name.indexOf('.') >= 0) {
            candidates.add(name);
        } else {
            for (String pkg : PACKAGES) {
                candidates.add(pkg + name);
            }
        }

        for (String candidate : candidates) {
            try {
                Class<?> type = Class.forName(candidate, false, loader);
                if (Event.class.isAssignableFrom(type)) {
                    Class<? extends Event> eventType = type.asSubclass(Event.class);
                    classCache.put(name, eventType);

                    return eventType;
                }
            } catch (ClassNotFoundException | LinkageError ignored) {
            }
        }

        throw new IllegalArgumentException("Unknown event '" + name
                + "'. Use a Bukkit event name such as PlayerJoinEvent, or a fully qualified class name.");
    }
}
