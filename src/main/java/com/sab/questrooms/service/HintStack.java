package com.sab.questrooms.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Структура даних Stack для обліку підказок під час проходження квесту.
 * Остання видана підказка — на вершині стеку (LIFO).
 */
public class HintStack {

    private static final String SEPARATOR = "\u001E";

    private final Deque<String> stack = new ArrayDeque<>();

    public void push(String hint) {
        if (hint == null || hint.isBlank()) {
            throw new IllegalArgumentException("Текст підказки не може бути порожнім");
        }
        stack.push(hint.trim());
    }

    public Optional<String> pop() {
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack.pop());
    }

    public Optional<String> peek() {
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack.peek());
    }

    public int size() {
        return stack.size();
    }

    /** Копія стеку від вершини до основи (найновіші підказки першими). */
    public List<String> toListTopFirst() {
        return new ArrayList<>(stack);
    }

    public void clear() {
        stack.clear();
    }

    public String serialize() {
        if (stack.isEmpty()) {
            return "";
        }
        return String.join(SEPARATOR, toListTopFirst());
    }

    public static HintStack deserialize(String raw) {
        HintStack hs = new HintStack();
        if (raw == null || raw.isBlank()) {
            return hs;
        }
        for (String part : raw.split(SEPARATOR, -1)) {
            if (!part.isBlank()) {
                hs.stack.addLast(part);
            }
        }
        return hs;
    }
}
