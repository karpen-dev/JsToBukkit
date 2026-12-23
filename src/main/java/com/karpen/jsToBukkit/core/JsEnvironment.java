package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import com.karpen.jsToBukkit.core.command.JsCommands;
import com.karpen.jsToBukkit.core.event.JsEvents;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

@RequiredArgsConstructor
public final class JsEnvironment {

    private final JsToBukkit plugin;
    private final Object lock = new Object();

    @Getter
    private ContextFactory factory;

    @Getter
    private Scriptable sharedScope;

    @Getter
    private String initSource;

    @Getter
    private JsEvents events;

    @Getter
    private JsCommands commands;

    @Getter
    private JsLoader loader;

    public void start() {
        initSource = readResource("init.js");

        final ClassLoader classLoader = plugin.getClass().getClassLoader();
        factory = new ContextFactory() {
            @Override
            protected Context makeContext() {
                Context cx = super.makeContext();
                cx.setLanguageVersion(Context.VERSION_ES6);
                cx.setOptimizationLevel(-1);
                cx.setApplicationClassLoader(classLoader);
                return cx;
            }
        };

        sharedScope = run(Context::initStandardObjects);

        events = new JsEvents(plugin, this);
        commands = new JsCommands(plugin, this);
        loader = new JsLoader(plugin, this);

        loader.loadAll();
    }

    public void shutdown() {
        if (loader != null) {
            loader.unloadAll();
        }

        if (events != null) {
            events.clear();
        }

        if (commands != null) {
            commands.unregisterAll();
        }
    }

    public <T> T run(JsAction<T> action) {
        synchronized (lock) {
            Context cx = factory.enterContext();
            try {
                return action.run(cx);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e.getMessage(), e);
            } finally {
                Context.exit();
            }
        }
    }

    public void invoke(Function fn, Object... args) {
        run(cx -> {
            Scriptable scope = ScriptableObject.getTopLevelScope(fn);
            Object[] jsArgs = new Object[args.length];

            for (int i = 0; i < args.length; i++) {
                jsArgs[i] = Context.javaToJS(args[i], scope);
            }

            return fn.call(cx, scope, scope, jsArgs);
        });
    }

    public void report(String where, Throwable t) {
        plugin.getLogger().severe(where + ": " + t.getMessage());

        if (t instanceof RhinoException) {
            String stack = ((RhinoException) t).getScriptStackTrace();

            if (stack != null && !stack.isEmpty()) {
                plugin.getLogger().severe(stack);
            }
        } else {
            plugin.getLogger().log(Level.SEVERE, "Stack trace", t);
        }
    }

    private String readResource(String name) {
        try (InputStream in = plugin.getResource(name)) {
            if (in == null) {
                throw new IllegalStateException("Missing bundled resource: " + name);
            }

            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read bundled resource " + name, e);
        }
    }
}
