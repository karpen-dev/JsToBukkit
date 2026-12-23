package com.karpen.jsToBukkit.core;

import org.mozilla.javascript.Context;

@FunctionalInterface
public interface JsAction<T> {
    T run(Context cx) throws Exception;
}
