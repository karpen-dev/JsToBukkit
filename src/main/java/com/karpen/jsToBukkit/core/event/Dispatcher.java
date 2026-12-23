package com.karpen.jsToBukkit.core.event;

import lombok.Getter;
import org.bukkit.event.Event;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Dispatcher implements Listener, EventExecutor {

    @Getter
    private final Class<? extends Event> type;

    @Getter
    private final List<Handler> handlers = new CopyOnWriteArrayList<>();

    Dispatcher(Class<? extends Event> type) {
        this.type = type;
    }

    @Override
    public void execute(@NonNull Listener listener, @NonNull Event event) {
        if (!type.isInstance(event)) {
            return;
        }

        for (Handler handler : handlers) {
            try {
                handler.getEnv().invoke(handler.getCallback(), event);
            } catch (Throwable t) {
                handler.getEnv().report("Error in " + handler.getOwner().getName() + " while handling "
                        + event.getClass().getSimpleName(), t);
            }
        }
    }
}
