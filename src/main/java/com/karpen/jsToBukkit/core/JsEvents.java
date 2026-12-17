package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;

import java.util.*;

@RequiredArgsConstructor
public class JsEvents {
    private final JsToBukkit plugin;
    private final Context rhino;

    private final Map<String, List<Function>> eventHandlers = new HashMap<>();
    private final Map<String, Class<? extends Event>> eventClasses = new HashMap<>();

    public void registerEvent(String eventName, Function callback) {
        eventHandlers.computeIfAbsent(eventName, k -> new ArrayList<>()).add(callback);

        Class<? extends Event> eventClass = eventClasses.get(eventName);
        if (eventClass == null) {
            plugin.getLogger().warning("Unknown event: " + eventName);
            return;
        }

        Bukkit.getPluginManager().registerEvent(
                eventClass,
                new Listener() {},
                EventPriority.NORMAL,
                (listener, event) -> {
                    if (event.getClass().getSimpleName().equals(eventName)) {
                        for (Function handler : eventHandlers.getOrDefault(eventName, Collections.emptyList())) {
                            try {
                                handler.call(rhino, handler, handler, new Object[]{event});
                            } catch (Exception e) {
                                plugin.getLogger().severe("Reading error " + eventName + ": " + e.getMessage());
                            }
                        }
                    }
                },
                plugin
        );
    }

    public void registerCommonEvents() {
        try {
            registerEventClass("PlayerJoinEvent");
            registerEventClass("PlayerQuitEvent");
            registerEventClass("PlayerMoveEvent");
            registerEventClass("PlayerInteractEvent");

            registerEventClass("BlockBreakEvent");
            registerEventClass("BlockPlaceEvent");

            registerEventClass("EntityDamageEvent");
            registerEventClass("InventoryClickEvent");
        } catch (Exception e) {
            plugin.getLogger().warning("Events register error: " + e.getMessage());
        }
    }

    public void clearHandlers() {
        eventHandlers.clear();
    }

    private void registerEventClass(String simpleName) throws ClassNotFoundException {
        String[] packages = {
                "org.bukkit.event.player.",
                "org.bukkit.event.block.",
                "org.bukkit.event.entity.",
                "org.bukkit.event.inventory."
        };

        for (String pkg : packages) {
            try {

                //
                // TODO
                //
                Class<? extends Event> eventClass = (Class<? extends Event>) Class.forName(pkg + simpleName);

                eventClasses.put(simpleName, eventClass);
                return;
            } catch (ClassNotFoundException ignored) {}
        }

        throw new ClassNotFoundException("Class not found: " + simpleName);
    }
}
