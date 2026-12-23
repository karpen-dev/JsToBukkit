package com.karpen.jsToBukkit.core.event;

import com.karpen.jsToBukkit.core.JsEnvironment;
import com.karpen.jsToBukkit.core.JsScript;
import lombok.Data;
import org.mozilla.javascript.Function;

@Data
public class Handler {
    private final JsScript owner;
    private final Function callback;
    private final JsEnvironment env;
}
