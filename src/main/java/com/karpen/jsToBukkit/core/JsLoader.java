package com.karpen.jsToBukkit.core;

import com.karpen.jsToBukkit.JsToBukkit;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class JsLoader {
    private final Context rhino;
    private final JsToBukkit plugin;

    @Getter
    private final Map<String, Scriptable> loadedScripts = new HashMap<>();

    public void loadAllScripts(Scriptable sharedScope) {
        File[] jsFiles = plugin.getDataFolder().listFiles((dir, name) -> name.endsWith(".js"));

        if (jsFiles == null) {
            plugin.getLogger().warning("Scripts folder not found!");
            return;
        }

        for (File jsFile : jsFiles) {
            loadScript(jsFile, sharedScope);
        }
    }

    public void unload() {
        loadedScripts.forEach((name, scope) -> {
            try {
                Object onDisable = scope.get("onDisable", scope);
                if (onDisable instanceof Function) {
                    ((Function)onDisable).call(rhino, scope, scope, new Object[]{});
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Error with onDisable " + name + ": " + e.getMessage());
            }
        });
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
                ((Function)onEnable).call(rhino, scope, scope, new Object[]{});
            }

            loadedScripts.put(jsFile.getName(), scope);
            plugin.getLogger().info("Script loaded: " + jsFile.getName());

        } catch (Exception e) {
            plugin.getLogger().severe("Script load error (" + jsFile.getName() + "): " + e.getMessage());
        }
    }

    private String readResourceFile(String filename) {
        try (InputStream is = plugin.getResource(filename);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            StringBuilder content = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            return content.toString();
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to read resource file: " + filename);
            return "";
        }
    }
}
