package com.itmecasey.modjs.settings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of TOML that config files use: comments, {@code [table]} headers (nested with dots), {@code key = value} with strings (basic and literal),
 * integers, floats, booleans and arrays (also over several lines, with a trailing comma). The result is nested maps with {@code Boolean}, {@code Long},
 * {@code Double}, {@code String} and {@code List} values. Dates and inline tables are not read.
 */
public final class Toml {
    private Toml() {
    }

    /** A file that is not valid TOML (for this subset). */
    public static final class ParseException extends Exception {
        public ParseException(int line, String message) {
            super("line " + line + ": " + message);
        }
    }

    public static Map<String, Object> parse(String text) throws ParseException {
        Parser p = new Parser(text);
        return p.document();
    }

    // -- writing ----------------------------------------------------------------------------------------------------------

    /** A value as TOML text: {@code true}, {@code 12}, {@code 1.5}, {@code "text"}, {@code ["a", "b"]}. */
    public static String value(Object value) {
        if (value instanceof String s) {
            return quote(s);
        }
        if (value instanceof List<?> list) {
            StringBuilder out = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    out.append(", ");
                }
                out.append(value(list.get(i)));
            }
            return out.append(']').toString();
        }
        if (value instanceof Double d) {
            return d == Math.rint(d) && Math.abs(d) < 1e15 ? (long) d.doubleValue() + ".0" : String.valueOf(d);
        }
        if (value instanceof Float f) {
            return value((double) f);
        }
        return String.valueOf(value);
    }

    public static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }

    /** A key as TOML text: bare when it only has letters, digits, {@code _} and {@code -}, quoted otherwise. */
    public static String key(String key) {
        return key.matches("[A-Za-z0-9_-]+") ? key : quote(key);
    }

    // -- reading ----------------------------------------------------------------------------------------------------------

    private static final class Parser {
        private final String text;
        private int pos;
        private int line = 1;

        Parser(String text) {
            this.text = text.startsWith("﻿") ? text.substring(1) : text;
        }

        Map<String, Object> document() throws ParseException {
            Map<String, Object> root = new LinkedHashMap<>();
            Map<String, Object> table = root;
            while (true) {
                skipBlank();
                if (pos >= text.length()) {
                    return root;
                }
                char c = text.charAt(pos);
                if (c == '[') {
                    table = header(root);
                } else {
                    String key = keyPath();
                    skipSpaces();
                    expect('=');
                    skipSpaces();
                    Object value = value();
                    endOfLine();
                    if (table.containsKey(key)) {
                        throw new ParseException(line, "the key '" + key + "' appears twice");
                    }
                    table.put(key, value);
                }
            }
        }

        @SuppressWarnings("unchecked")
        private Map<String, Object> header(Map<String, Object> root) throws ParseException {
            pos++;
            if (pos < text.length() && text.charAt(pos) == '[') {
                throw new ParseException(line, "arrays of tables are not supported");
            }
            List<String> parts = new ArrayList<>();
            while (true) {
                skipSpaces();
                parts.add(keyPart());
                skipSpaces();
                if (peek() == '.') {
                    pos++;
                } else {
                    break;
                }
            }
            expect(']');
            endOfLine();
            Map<String, Object> table = root;
            for (String part : parts) {
                Object next = table.get(part);
                if (next == null) {
                    Map<String, Object> created = new LinkedHashMap<>();
                    table.put(part, created);
                    table = created;
                } else if (next instanceof Map<?, ?> m) {
                    table = (Map<String, Object>) m;
                } else {
                    throw new ParseException(line, "'" + part + "' is a value, not a table");
                }
            }
            return table;
        }

        private String keyPath() throws ParseException {
            String key = keyPart();
            skipSpaces();
            if (peek() == '.') {
                throw new ParseException(line, "dotted keys are not supported; use a [table]");
            }
            return key;
        }

        private String keyPart() throws ParseException {
            char c = peek();
            if (c == '"') {
                return basicString();
            }
            if (c == '\'') {
                return literalString();
            }
            int start = pos;
            while (pos < text.length() && (Character.isLetterOrDigit(text.charAt(pos)) || text.charAt(pos) == '_' || text.charAt(pos) == '-')) {
                pos++;
            }
            if (start == pos) {
                throw new ParseException(line, "a key was expected");
            }
            return text.substring(start, pos);
        }

        private Object value() throws ParseException {
            char c = peek();
            if (c == '"') {
                if (text.startsWith("\"\"\"", pos)) {
                    throw new ParseException(line, "multi-line strings are not supported");
                }
                return basicString();
            }
            if (c == '\'') {
                return literalString();
            }
            if (c == '[') {
                return array();
            }
            if (c == '{') {
                throw new ParseException(line, "inline tables are not supported; use a [table]");
            }
            int start = pos;
            while (pos < text.length() && !Character.isWhitespace(text.charAt(pos)) && text.charAt(pos) != ',' && text.charAt(pos) != ']' && text.charAt(pos) != '#') {
                pos++;
            }
            String word = text.substring(start, pos);
            switch (word) {
                case "true" -> {
                    return Boolean.TRUE;
                }
                case "false" -> {
                    return Boolean.FALSE;
                }
                default -> {
                }
            }
            String number = word.replace("_", "");
            try {
                if (number.startsWith("0x") || number.startsWith("0X")) {
                    return Long.parseLong(number.substring(2), 16);
                }
                if (number.startsWith("0o")) {
                    return Long.parseLong(number.substring(2), 8);
                }
                if (number.startsWith("0b")) {
                    return Long.parseLong(number.substring(2), 2);
                }
                if (number.matches("[+-]?\\d+")) {
                    return Long.parseLong(number.startsWith("+") ? number.substring(1) : number);
                }
                if (number.equals("inf") || number.equals("+inf") || number.equals("-inf") || number.equals("nan")) {
                    throw new ParseException(line, "'" + word + "' is not supported");
                }
                if (number.matches("[+-]?\\d+(\\.\\d+)?([eE][+-]?\\d+)?")) {
                    return Double.parseDouble(number);
                }
            } catch (NumberFormatException e) {
                throw new ParseException(line, "'" + word + "' is not a valid number");
            }
            throw new ParseException(line, "'" + word + "' is not a valid value");
        }

        private List<Object> array() throws ParseException {
            pos++;
            List<Object> out = new ArrayList<>();
            while (true) {
                skipBlank();
                if (peek() == ']') {
                    pos++;
                    return out;
                }
                out.add(value());
                skipBlank();
                if (peek() == ',') {
                    pos++;
                } else if (peek() != ']') {
                    throw new ParseException(line, "',' or ']' was expected in the list");
                }
            }
        }

        private String basicString() throws ParseException {
            pos++;
            StringBuilder out = new StringBuilder();
            while (true) {
                if (pos >= text.length() || text.charAt(pos) == '\n') {
                    throw new ParseException(line, "a string is not closed");
                }
                char c = text.charAt(pos++);
                if (c == '"') {
                    return out.toString();
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (pos >= text.length()) {
                    throw new ParseException(line, "a string is not closed");
                }
                char e = text.charAt(pos++);
                switch (e) {
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case 'r' -> out.append('\r');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case '"' -> out.append('"');
                    case '\\' -> out.append('\\');
                    case 'u', 'U' -> {
                        int digits = e == 'u' ? 4 : 8;
                        if (pos + digits > text.length()) {
                            throw new ParseException(line, "a \\u escape is cut off");
                        }
                        try {
                            out.appendCodePoint(Integer.parseInt(text.substring(pos, pos + digits), 16));
                        } catch (IllegalArgumentException ex) {
                            throw new ParseException(line, "a \\u escape is not valid");
                        }
                        pos += digits;
                    }
                    default -> throw new ParseException(line, "the escape \\" + e + " is not valid");
                }
            }
        }

        private String literalString() throws ParseException {
            pos++;
            int start = pos;
            while (pos < text.length() && text.charAt(pos) != '\'' && text.charAt(pos) != '\n') {
                pos++;
            }
            if (pos >= text.length() || text.charAt(pos) != '\'') {
                throw new ParseException(line, "a string is not closed");
            }
            return text.substring(start, pos++);
        }

        private char peek() {
            return pos < text.length() ? text.charAt(pos) : '\0';
        }

        private void expect(char c) throws ParseException {
            if (peek() != c) {
                throw new ParseException(line, "'" + c + "' was expected");
            }
            pos++;
        }

        private void skipSpaces() {
            while (pos < text.length() && (text.charAt(pos) == ' ' || text.charAt(pos) == '\t')) {
                pos++;
            }
        }

        /** Whitespace, line breaks and comments. */
        private void skipBlank() {
            while (pos < text.length()) {
                char c = text.charAt(pos);
                if (c == '\n') {
                    line++;
                    pos++;
                } else if (c == ' ' || c == '\t' || c == '\r') {
                    pos++;
                } else if (c == '#') {
                    while (pos < text.length() && text.charAt(pos) != '\n') {
                        pos++;
                    }
                } else {
                    return;
                }
            }
        }

        private void endOfLine() throws ParseException {
            skipSpaces();
            if (peek() == '#') {
                while (pos < text.length() && text.charAt(pos) != '\n') {
                    pos++;
                }
            }
            if (pos < text.length() && text.charAt(pos) == '\r') {
                pos++;
            }
            if (pos < text.length() && text.charAt(pos) != '\n') {
                throw new ParseException(line, "unexpected text after the value");
            }
        }
    }
}
