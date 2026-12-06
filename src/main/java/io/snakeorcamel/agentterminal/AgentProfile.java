package io.snakeorcamel.agentterminal;

import java.util.Objects;
import java.util.UUID;

public final class AgentProfile {
    public enum Kind {
        Claude("Claude", "claude"),
        Codex("Codex", "codex"),
        Antigravity("Antigravity", "agy"),
        Junie("Junie", "junie"),
        Custom("", "");

        private final String defaultName;
        private final String defaultCommand;

        Kind(String defaultName, String defaultCommand) {
            this.defaultName = defaultName;
            this.defaultCommand = defaultCommand;
        }

        public String defaultName() {
            return defaultName;
        }

        public String defaultCommand() {
            return defaultCommand;
        }

        static boolean isDefaultName(String value) {
            if (value == null || value.isBlank()) return true;
            for (Kind kind : values()) {
                if (!kind.defaultName.isEmpty() && kind.defaultName.equals(value.trim())) return true;
            }
            return false;
        }

        static boolean isDefaultCommand(String value) {
            if (value == null || value.isBlank()) return true;
            for (Kind kind : values()) {
                if (!kind.defaultCommand.isEmpty() && kind.defaultCommand.equals(value.trim())) return true;
            }
            return false;
        }
    }

    public String id = UUID.randomUUID().toString();
    public String name = "";
    public Kind kind = Kind.Custom;
    public String command = "";
    public String directory = "";

    public AgentProfile() {}

    public AgentProfile(String name, Kind kind, String command) {
        this.name = name;
        this.kind = kind;
        this.command = command;
    }

    public AgentProfile copy() {
        AgentProfile p = new AgentProfile();
        p.id = id;
        p.name = name;
        p.kind = kind;
        p.command = command;
        p.directory = directory;
        return p;
    }

    public void validate() {
        if (name == null || name.isBlank() || command == null || command.isBlank()) {
            throw new IllegalArgumentException("A profile needs a name and a command.");
        }
        if (kind == null) {
            throw new IllegalArgumentException("A profile needs a kind.");
        }
        if (hasControl(name) || hasControl(command) || hasControl(directory)) {
            throw new IllegalArgumentException(
                    "Names, commands and directories must fit on one line without control characters.");
        }
    }

    public static boolean hasControl(String value) {
        return value != null && value.codePoints().anyMatch(Character::isISOControl);
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AgentProfile p
                && Objects.equals(id, p.id)
                && Objects.equals(name, p.name)
                && kind == p.kind
                && Objects.equals(command, p.command)
                && Objects.equals(directory, p.directory);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, kind, command, directory);
    }
}
