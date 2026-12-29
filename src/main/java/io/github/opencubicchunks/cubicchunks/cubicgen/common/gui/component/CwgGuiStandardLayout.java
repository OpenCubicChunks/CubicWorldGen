/*
 *  This file is part of Cubic World Generation, licensed under the MIT License (MIT).
 *
 *  Copyright (c) 2015-2020 contributors
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in
 *  all copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 *  THE SOFTWARE.
 */
package io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MalisisCore-independent standard layout base with location-indexed children.
 */
public abstract class CwgGuiStandardLayout<T extends CwgGuiStandardLayout<T, LOC>, LOC> extends CwgGuiLayout<T> {

    private final BiMap<ICwgGuiComponent, LOC> entries = HashBiMap.create();

    public CwgGuiStandardLayout(int width, int height) {
        super(width, height);
    }

    protected abstract LOC findNextLocation();

    protected abstract void onAdd(ICwgGuiComponent comp, LOC at);

    protected abstract void onRemove(ICwgGuiComponent comp, LOC at);

    protected Map<ICwgGuiComponent, LOC> componentToLocationMap() {
        return entries;
    }

    protected Map<LOC, ICwgGuiComponent> locationToComponentMap() {
        return entries.inverse();
    }

    protected LOC locationOf(ICwgGuiComponent comp) {
        return entries.get(comp);
    }

    public T add(ICwgGuiComponent component, LOC at) {
        this.entries.put(component, at);
        this.onAdd(component, at);
        super.add(component);
        return self();
    }

    @Override
    public T add(ICwgGuiComponent... components) {
        for (ICwgGuiComponent component : components) {
            add(component, findNextLocation());
        }
        return self();
    }

    @Override
    public T remove(ICwgGuiComponent component) {
        LOC loc = this.entries.remove(component);
        super.remove(component);
        if (loc != null) {
            this.onRemove(component, loc);
        }
        return self();
    }

    @Override
    public T removeAll() {
        List<Map.Entry<ICwgGuiComponent, LOC>> copy = new ArrayList<>(entries.entrySet());
        entries.clear();
        for (Map.Entry<ICwgGuiComponent, LOC> entry : copy) {
            super.remove(entry.getKey());
            onRemove(entry.getKey(), entry.getValue());
        }
        return self();
    }
}
