package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import com.karpen.jsToBukkit.commands.Js;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.mozilla.javascript.*;

@RequiredArgsConstructor
public class JsEnvironment {
    private Context rhino;
    private Scriptable sharedScope;

    private final JsToBukkit plugin;

    @Getter
    private JsCommands jsCommands;

    private JsEvents jsEvents;
    private JsLoader jsLoader;

    public void initJsEnvironment() {
        rhino = Context.enter();
        rhino.setLanguageVersion(Context.VERSION_ES6);

        sharedScope = rhino.initStandardObjects();

        jsCommands = new JsCommands(plugin, rhino);
        jsEvents = new JsEvents(plugin, rhino);
        jsLoader = new JsLoader(rhino, plugin);

        jsEvents.registerCommonEvents();

        initNodeJsEnvironment();

        jsLoader.loadAllScripts(sharedScope);

        Js mainCommand = new Js(plugin, jsLoader, sharedScope, jsLoader.getLoadedScripts());
        plugin.registerMainCommand(mainCommand, mainCommand);
    }

    public void shutdown() {
        jsLoader.unload();
        jsEvents.clearHandlers();

        Context.exit();
    }

    private void initNodeJsEnvironment() {
        try {
            ScriptableObject pluginApi = new NativeObject();

            ScriptableObject.putProperty(pluginApi, "onEvent", new BaseFunction() {
                public Object call(Context cx, Scriptable caller, Scriptable thisObj, Object[] args) {
                    if (args.length >= 2) {
                        jsEvents.registerEvent(args[0].toString(), (Function)args[1]);
                    }
                    return Undefined.instance;
                }
            });

            ScriptableObject.putProperty(pluginApi, "onCommand", new BaseFunction() {
                public Object call(Context cx, Scriptable caller, Scriptable thisObj, Object[] args) {
                    if (args.length >= 2) {
                        jsCommands.registerJsCommand(args[0].toString(), (Function)args[1]);
                    }
                    return Undefined.instance;
                }
            });

            ScriptableObject.putProperty(pluginApi, "logger", plugin.getLogger());
            ScriptableObject.putProperty(sharedScope, "__pluginAPI__", pluginApi);

            //
            // TODO: fix it
            //
            String moduleSystem =   "var plugin = __pluginAPI__;\n" +
                                    "function require(module) {\n" +
                                    "    if (module === 'plugin') return __pluginAPI__;\n" +
                                    "    return null;\n" +
                                    "}";

            rhino.evaluateString(sharedScope, moduleSystem, "moduleSystem.js", 1, null);

        } catch (Exception e) {
            plugin.getLogger().severe("Error initializing JS environment: " + e.getMessage());
        }
    }
}
