package com.karpen.tsToBukket;

import com.karpen.tsToBukket.commands.Js;
import com.karpen.tsToBukket.managers.CommandManager;
import com.karpen.tsToBukket.managers.EventManager;
import com.karpen.tsToBukket.managers.NodeManager;
import lombok.Getter;
import org.bukkit.command.*;
import org.bukkit.event.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.mozilla.javascript.*;
import java.io.*;
import java.util.*;

public final class TsToBukket extends JavaPlugin implements CommandExecutor {

    private static TsToBukket instace;

    @Getter
    private CommandManager commandManager;

    @Getter
    private EventManager eventManager;

    @Getter
    private NodeManager nodeManager;

    private Context rhino;

    @Override
    public void onEnable() {
        instace = this;

        rhino = Context.enter();
        rhino.setLanguageVersion(Context.VERSION_ES6);

        commandManager = new CommandManager(rhino);
        eventManager = new EventManager(rhino);
        nodeManager = new NodeManager(eventManager, commandManager, rhino);

        eventManager.registerCommonEvents();

        Scriptable sharedScope = rhino.initStandardObjects();

        nodeManager.initJsEnvironment(sharedScope);
        nodeManager.loadAllScripts(sharedScope);

        Js jsCmd = new Js(sharedScope, nodeManager.getLoadedScripts());
        Objects.requireNonNull(getCommand("js")).setExecutor(jsCmd);
        Objects.requireNonNull(getCommand("js")).setTabCompleter(jsCmd);
    }

    @Override
    public void onDisable() {
        nodeManager.shutDown();
        eventManager.shutDown();
        commandManager.shutDown();

        Context.exit();
    }

    public static TsToBukket getInstance() {
        return instace;
    }
}