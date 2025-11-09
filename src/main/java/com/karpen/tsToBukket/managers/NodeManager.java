package com.karpen.tsToBukket.managers;

import com.karpen.tsToBukket.TsToBukket;
import lombok.Getter;
import org.mozilla.javascript.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class NodeManager {

    private final EventManager eventManager;
    private final CommandManager commandManager;

    private final Context rhino;

    @Getter
    private final Map<String, Scriptable> loadedScripts = new HashMap<>();

    public NodeManager(EventManager eventManager, CommandManager commandManager, Context rhino) {
        this.eventManager = eventManager;
        this.commandManager = commandManager;
        this.rhino = rhino;
    }

    public void initJsEnvironment(Scriptable scope) {
        try {
            ScriptableObject pluginApi = new NativeObject();

            ScriptableObject.putProperty(pluginApi, "onEvent", new BaseFunction() {
                public Object call(Context cx, Scriptable caller, Scriptable thisObj, Object[] args) {
                    if (args.length >= 2) {
                        eventManager.registerEvent(args[0].toString(), (Function) args[1]);
                    }

                    return Undefined.instance;
                }
            });

            ScriptableObject.putProperty(pluginApi, "onCommand", new BaseFunction() {
                public Object call(Context cx, Scriptable caller, Scriptable thisObj, Object[] args) {
                    if (args.length >= 2) {
                        commandManager.registerJsCommand(args[0].toString(), (Function) args[1]);
                    }

                    return Undefined.instance;
                }
            });

            ScriptableObject.putProperty(pluginApi, "logger", TsToBukket.getInstance().getLogger());

            ScriptableObject.putProperty(scope, "__pluginAPI__", pluginApi);

            String moduleSystem = """
                    var plugin = __pluginAPI__;
                    
                    function require(module) {
                    
                        if (module === 'plugin') return __pluginAPI__;
                    
                        return null;
                    
                    }
                    
                    """;

            rhino.evaluateString(scope, moduleSystem, "moduleSystem.js", 1, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void loadAllScripts(Scriptable sharedScope) {
        File[] jsFiles = TsToBukket.getInstance().getDataFolder().listFiles((dir, name) -> name.endsWith(".js"));

        if (jsFiles == null)
            return;

        for (File file : jsFiles) {
            loadScript(file, sharedScope);
        }
    }

    public void loadScript(File jsFile, Scriptable sharedScope) {
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(jsFile), StandardCharsets.UTF_8)) {
            Scriptable scope = rhino.newObject(sharedScope);
            scope.setPrototype(sharedScope);
            scope.setParentScope(null);

            String scriptContent = new BufferedReader(reader).lines()
                    .collect(Collectors.joining("\n"));

            String wrappedScript = "(function() {\n" + scriptContent + "\n})();";

            rhino.evaluateString(scope, wrappedScript, jsFile.getName(), 1, null);

            Object onEnable = scope.get("onEnable", scope);
            if (onEnable instanceof Function) {
                ((Function) onEnable).call(rhino, scope, scope, new Object[]{});
            }

            loadedScripts.put(jsFile.getName(), scope);
            TsToBukket.getInstance().getLogger().info("Script loaded: " + jsFile.getName());

        } catch (Exception e) {
            TsToBukket.getInstance().getLogger().severe("Script load error (" + jsFile.getName() + "): " + e.getMessage());
        }
    }

    public void shutDown() {
        loadedScripts.forEach((name, scope) -> {
            try {
                Object onDisable = scope.get("onDisable", scope);

                if (onDisable instanceof Function) {
                    ((Function) onDisable).call(rhino, scope, scope, new Object[]{});
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        loadedScripts.clear();
    }
}
