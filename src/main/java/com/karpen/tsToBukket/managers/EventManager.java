package com.karpen.tsToBukket.managers;

import com.karpen.tsToBukket.TsToBukket;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;

import java.util.*;

public class EventManager {

    @Getter
    private final Map<String, List<Function>> eventHandlers = new HashMap<>();

    @Getter
    private final Map<String, Class<? extends Event>> eventClasses = new HashMap<>();

    private final Context rhino;

    public EventManager(Context rhino) {
        this.rhino = rhino;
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
            throw new RuntimeException(e);
        }
    }

    public void registerEventClass(String simpleName) throws ClassNotFoundException {
        String[] packages = {
                "org.bukkit.event.player.",
                "org.bukkit.event.block.",
                "org.bukkit.event.entity.",
                "org.bukkit.event.inventory."
        };

        for (String pkg : packages) {
            try {
                Class<? extends Event> eventClass = (Class<? extends Event>) Class.forName(pkg + simpleName);
                eventClasses.put(simpleName, eventClass);
                return;
            } catch (ClassNotFoundException e) {
                throw new ClassNotFoundException();
            }
        }

        throw new ClassNotFoundException("Class not found: " + simpleName);
    }

    public void registerEvent(String eventName, Function callback) {
        eventHandlers.computeIfAbsent(eventName, k -> new ArrayList<>()).add(callback);

        Class<? extends Event> eventClass = eventClasses.get(eventName);
        if (eventClass == null) {
            TsToBukket.getInstance().getLogger().warning("Unknown event: " + eventName);
            return;
        }

        Bukkit.getPluginManager().registerEvent(
                eventClass,
                new Listener() {
                },
                EventPriority.NORMAL,
                (listener, event) -> {
                    if (event.getClass().getSimpleName().equals(eventName)) {
                        for (Function handler : eventHandlers.getOrDefault(eventName, Collections.emptyList())) {
                            try {
                                handler.call(rhino, handler, handler, new Object[]{event});
                            } catch (Exception e) {
                                TsToBukket.getInstance().getLogger().severe("Reading error " + eventName + ": " + e.getMessage());
                            }
                        }
                    }
                }, TsToBukket.getInstance());
    }

    public void shutDown() {
        eventHandlers.clear();
        eventClasses.clear();
    }
}
