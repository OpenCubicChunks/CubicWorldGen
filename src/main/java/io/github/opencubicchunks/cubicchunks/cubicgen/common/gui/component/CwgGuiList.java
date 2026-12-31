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

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * MalisisCore-independent vertically stacked list backed directly by a list of data elements.
 *
 * <p>The data list is not copied. Modifying it directly is supported; the list re-lays out its
 * children each layout pass.</p>
 */
public class CwgGuiList<E, C extends ICwgGuiComponent> extends CwgGuiLayout<CwgGuiList<E, C>> {

    private final List<E> data;
    private final Function<? super E, ? extends C> componentFactory;
    private final BiMap<E, C> componentMap = HashBiMap.create(30);

    public CwgGuiList(List<E> data, Function<? super E, ? extends C> componentFactory) {
        super(0, 0);
        this.data = data;
        this.componentFactory = componentFactory;
    }

    public Collection<E> getData() {
        return data;
    }

    public CwgGuiList<E, C> removeElement(E element) {
        C component = componentMap.remove(element);
        if (component != null) {
            super.remove(component);
        }
        data.remove(element);
        return this;
    }

    public CwgGuiList<E, C> add(E element) {
        data.add(element);
        return this;
    }

    public CwgGuiList<E, C> replace(E previous, E next) {
        int idx = data.indexOf(previous);
        if (idx < 0) {
            data.add(next);
        } else {
            data.set(idx, next);
        }
        componentMap.remove(previous);
        return this;
    }

    @Override
    public CwgGuiList<E, C> add(ICwgGuiComponent... components) {
        for (ICwgGuiComponent component : components) {
            if (!componentMap.containsValue(component)) {
                throw new UnsupportedOperationException();
            }
        }
        return super.add(components);
    }

    @Override
    public CwgGuiList<E, C> remove(ICwgGuiComponent component) {
        super.remove(component);
        E element = componentMap.inverse().get(component);
        if (element != null) {
            this.data.remove(element);
        }
        return this;
    }

    @Override protected void layout() {
        cleanupComponentMap();
        doLayout();
    }

    private void cleanupComponentMap() {
        if (componentMap.keySet().retainAll(new HashSet<>(data))) {
            Set<ICwgGuiComponent> toRemove = new HashSet<>();
            for (ICwgGuiComponent c : this.children) {
                if (!componentMap.containsValue(c)) {
                    toRemove.add(c);
                }
            }
            for (ICwgGuiComponent c : toRemove) {
                this.remove(c);
            }
        }
    }

    private void doLayout() {
        if (getWidth() <= 0) {
            return;
        }
        int width = getAvailableWidth();
        int y = 0;
        for (E e : data) {
            C component = component(e);
            if (component.getWidth() != width) {
                component.setCwgWidth(width);
            }
            updateChildLayout(component);
            int height = component.getHeight();
            placeChild(component, 0, y, width, height);
            y += height;
        }
    }

    public C component(E e) {
        if (!componentMap.containsKey(e)) {
            componentMap.put(e, this.componentFactory.apply(e));
            add(componentMap.get(e));
        }
        return componentMap.get(e);
    }

    @Override protected boolean isLayoutChanged() {
        return true;
    }
}
