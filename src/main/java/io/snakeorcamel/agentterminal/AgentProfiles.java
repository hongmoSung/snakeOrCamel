package io.snakeorcamel.agentterminal;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.*;
import com.intellij.openapi.project.Project;
import java.util.*;
import org.jetbrains.annotations.NotNull;

@State(
        name = "SnakeOrCamelSharedAgentProfiles",
        storages = @Storage(value = "snakeOrCamelAgentProfiles.xml", roamingType = RoamingType.DISABLED))
public final class AgentProfiles implements PersistentStateComponent<AgentProfiles.State> {
    static final int CURRENT_PRESETS_VERSION = 1;

    public static final class State {
        public List<AgentProfile> profiles = new ArrayList<>(List.of(
                new AgentProfile("Claude", AgentProfile.Kind.Claude, "claude"),
                new AgentProfile("Codex", AgentProfile.Kind.Codex, "codex"),
                new AgentProfile("Antigravity", AgentProfile.Kind.Antigravity, "agy"),
                new AgentProfile("Junie", AgentProfile.Kind.Junie, "junie")));
        public String defaultId = "";
        public boolean configured;
        public int presetsVersion;
    }

    private State state = initialState();

    private static State initialState() {
        State initial = new State();
        initial.presetsVersion = CURRENT_PRESETS_VERSION;
        return initial;
    }

    public static AgentProfiles getInstance() {
        return ApplicationManager.getApplication().getService(AgentProfiles.class);
    }

    public static AgentProfiles getInstance(Project project) {
        AgentProfiles shared = getInstance();
        if (!shared.state.configured) {
            State previous = project.getService(LegacyAgentProfiles.class).getState();
            if (previous != null) {
                List<AgentProfile> migrated = new ArrayList<>(
                        previous.profiles.stream().map(AgentProfile::copy).toList());
                if (previous.presetsVersion < CURRENT_PRESETS_VERSION && !migrated.isEmpty()) {
                    appendMissingPresets(migrated);
                }
                shared.saveProfiles(migrated, previous.defaultId);
            }
        }
        return shared;
    }

    @Override
    public @NotNull State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State state) {
        seedAddedPresets(state);
        this.state = state;
    }

    public void saveProfiles(List<AgentProfile> profiles, String defaultId) {
        State updated = new State();
        updated.profiles =
                new ArrayList<>(profiles.stream().map(AgentProfile::copy).toList());
        updated.defaultId = defaultId;
        updated.configured = true;
        updated.presetsVersion = CURRENT_PRESETS_VERSION;
        state = updated;
    }

    private static void seedAddedPresets(State target) {
        if (target.presetsVersion >= CURRENT_PRESETS_VERSION) {
            return;
        }
        if (target.profiles == null) {
            target.profiles = new ArrayList<>();
        }
        if (!target.profiles.isEmpty()) {
            appendMissingPresets(target.profiles);
        }
        target.presetsVersion = CURRENT_PRESETS_VERSION;
    }

    private static void appendMissingPresets(List<AgentProfile> profiles) {
        for (AgentProfile preset : List.of(
                new AgentProfile("Antigravity", AgentProfile.Kind.Antigravity, "agy"),
                new AgentProfile("Junie", AgentProfile.Kind.Junie, "junie"))) {
            boolean exists = profiles.stream()
                    .anyMatch(p -> p.kind == preset.kind
                            || (p.command != null && p.command.trim().equals(preset.command))
                            || (p.name != null && p.name.trim().equalsIgnoreCase(preset.name)));
            if (!exists) {
                profiles.add(preset);
            }
        }
    }

    public List<AgentProfile> profiles() {
        return state.profiles.stream().map(AgentProfile::copy).toList();
    }

    public AgentProfile defaultProfile() {
        return state.profiles.stream()
                .filter(p -> p.id.equals(state.defaultId))
                .findFirst()
                .map(AgentProfile::copy)
                .orElse(null);
    }
}
