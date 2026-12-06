package io.snakeorcamel.agentterminal;

import com.intellij.ide.DataManager;
import com.intellij.ide.plugins.PluginManagerCore;
import com.intellij.openapi.extensions.PluginId;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.options.ex.Settings;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.ValidationInfo;
import com.intellij.ui.components.JBLabel;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class AgentConfigurable implements SearchableConfigurable {
    private DefaultListModel<AgentProfile> profiles;
    private JList<AgentProfile> profileList;
    private JComboBox<AgentProfile> defaultProfile;
    private List<AgentProfile> initialProfiles;
    private String initialDefault;
    private boolean initialEnabled;
    private JCheckBox enabled;
    private JBLabel status;
    private JPanel panel;

    @Override
    public @NotNull String getId() {
        return "SnakeOrCamel.AgentTerminal";
    }

    @Override
    public String getDisplayName() {
        return "Agent Terminal";
    }

    @Override
    public JComponent createComponent() {
        panel = new JPanel(new BorderLayout(0, 12));
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        enabled = new JCheckBox("Enable Agent Terminal integration (all projects)");
        top.add(new JLabel("<html><b>References target a dedicated tab for the default agent profile.</b><br>"
                + "Run Agent and the reference shortcut share the same tab and startup.<br>"
                + "Tab order, renaming and moves between Terminal splits preserve the target.<br>"
                + "After an agent exits, a new dedicated tab is created; the old shell is preserved.<br>"
                + "References preserve existing questions and are inserted without Enter.<br>"
                + "Startup waits at least two seconds and confirms a running process (up to 30 seconds).<br>"
                + "Unknown process state waits without sending input or launching another agent.<br>"
                + "Enabling or opening a project never launches an agent. Restored tabs are not adopted.<br>"
                + "Other plugins may separately share editor context automatically.<br>"
                + "Startup confirmation does not detect login or permission prompts.</html>"));
        top.add(Box.createVerticalStrut(12));
        top.add(enabled);
        for (String[] plugin : new String[][] {
            {"Terminal", "org.jetbrains.plugins.terminal"},
            {"Claude Code", "com.anthropic.code.plugin"},
            {"Codex CLI", "com.github.codexjb"},
            {"Junie", "org.jetbrains.junie"}
        }) {
            top.add(new JLabel(plugin[0] + ": " + pluginStatus(plugin[1])));
        }
        status = new JBLabel(AgentKeymap.getInstance().status())
                .setAllowAutoWrapping(true)
                .setCopyable(true);
        top.add(status);
        JButton keymap = new JButton("Open Keymap Settings…");
        keymap.addActionListener(e -> openKeymapSettings());
        top.add(keymap);
        // BoxLayout combines each child's cross-axis alignment. A centered status component otherwise
        // pushes the left-aligned labels and checkbox towards the middle of a wide settings page.
        for (Component component : top.getComponents()) {
            if (component instanceof JComponent child) child.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        panel.add(top, BorderLayout.NORTH);
        panel.add(profilePanel(), BorderLayout.CENTER);
        reset();
        return panel;
    }

    static String pluginStatus(String id) {
        PluginId plugin = PluginId.getId(id);
        return !PluginManagerCore.isPluginInstalled(plugin)
                ? "not installed"
                : PluginManagerCore.isDisabled(plugin) ? "installed, disabled" : "installed, enabled";
    }

    private JComponent profilePanel() {
        JPanel area = new JPanel(new BorderLayout(8, 8));
        area.setBorder(BorderFactory.createTitledBorder("Launch profiles (all projects)"));
        profiles = new DefaultListModel<>();
        profileList = new JList<>(profiles);
        area.add(new JScrollPane(profileList), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (String label : new String[] {"Add…", "Edit…", "Delete"}) {
            JButton button = new JButton(label);
            buttons.add(button);
            button.addActionListener(e -> {
                int index = profileList.getSelectedIndex();
                if (label.equals("Delete")) {
                    if (index >= 0) {
                        profiles.remove(index);
                        refreshDefault();
                    }
                } else {
                    if (label.equals("Edit…") && index < 0) return;
                    AgentProfile edited = editProfile(
                            label.equals("Add…")
                                    ? new AgentProfile()
                                    : profiles.get(index).copy());
                    if (edited != null) {
                        if (label.equals("Add…")) profiles.addElement(edited);
                        else profiles.set(index, edited);
                        refreshDefault();
                    }
                }
            });
        }
        defaultProfile = new JComboBox<>();
        buttons.add(new JLabel("Default:"));
        buttons.add(defaultProfile);
        area.add(buttons, BorderLayout.SOUTH);
        return area;
    }

    private void openKeymapSettings() {
        Settings settings = panel == null
                ? null
                : Settings.KEY.getData(DataManager.getInstance().getDataContext(panel));
        if (settings != null) {
            var target = settings.find("preferences.keymap");
            if (target != null) {
                settings.select(target);
                return;
            }
        }
        ShowSettingsUtil.getInstance().showSettingsDialog(null, "Keymap");
    }

    private AgentProfile editProfile(AgentProfile profile) {
        var dialog = panel == null ? new ProfileEditorDialog(profile) : new ProfileEditorDialog(panel, profile);
        return dialog.showAndGet() ? dialog.editedProfile() : null;
    }

    static final class ProfileEditorDialog extends DialogWrapper {
        private final AgentProfile profile;
        private final JTextField name;
        private final ComboBox<AgentProfile.Kind> kind;
        private final JTextField command;
        private final JTextField directory;

        ProfileEditorDialog(@NotNull Component parent, AgentProfile profile) {
            super(parent, true);
            this.profile = profile.copy();
            this.name = new JTextField(this.profile.name, 32);
            this.kind = new ComboBox<>(AgentProfile.Kind.values());
            this.kind.setSelectedItem(this.profile.kind);
            this.command = new JTextField(this.profile.command, 32);
            this.directory = new JTextField(this.profile.directory, 32);
            this.kind.addActionListener(e -> applyKindDefaults());
            setTitle("Agent Profile");
            init();
        }

        ProfileEditorDialog(AgentProfile profile) {
            super((Project) null, true);
            this.profile = profile.copy();
            this.name = new JTextField(this.profile.name, 32);
            this.kind = new ComboBox<>(AgentProfile.Kind.values());
            this.kind.setSelectedItem(this.profile.kind);
            this.command = new JTextField(this.profile.command, 32);
            this.directory = new JTextField(this.profile.directory, 32);
            this.kind.addActionListener(e -> applyKindDefaults());
            setTitle("Agent Profile");
            init();
        }

        private void applyKindDefaults() {
            AgentProfile.Kind selected = (AgentProfile.Kind) kind.getSelectedItem();
            if (selected == null || selected == AgentProfile.Kind.Custom) return;
            if (AgentProfile.Kind.isDefaultName(name.getText())) name.setText(selected.defaultName());
            if (AgentProfile.Kind.isDefaultCommand(command.getText())) command.setText(selected.defaultCommand());
        }

        void selectKind(AgentProfile.Kind selected) {
            kind.setSelectedItem(selected);
        }

        @Override
        protected JComponent createCenterPanel() {
            JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Name"));
            form.add(name);
            form.add(new JLabel("Kind"));
            form.add(kind);
            form.add(new JLabel("Shell command (executed verbatim)"));
            form.add(command);
            form.add(new JLabel("Working directory (blank = project root)"));
            form.add(directory);
            return form;
        }

        @Override
        public JComponent getPreferredFocusedComponent() {
            return name;
        }

        @Override
        protected @Nullable ValidationInfo doValidate() {
            AgentProfile candidate = editedProfile();
            try {
                candidate.validate();
                return null;
            } catch (IllegalArgumentException ex) {
                JComponent focus = candidate.name.isBlank() || AgentProfile.hasControl(candidate.name)
                        ? name
                        : candidate.command.isBlank() || AgentProfile.hasControl(candidate.command)
                                ? command
                                : directory;
                return new ValidationInfo(ex.getMessage(), focus);
            }
        }

        AgentProfile editedProfile() {
            AgentProfile result = profile.copy();
            result.name = name.getText().trim();
            result.kind = (AgentProfile.Kind) kind.getSelectedItem();
            result.command = command.getText();
            result.directory = directory.getText().trim();
            return result;
        }
    }

    private List<AgentProfile> editedProfiles() {
        return java.util.Collections.list(profiles.elements());
    }

    private String selectedDefault() {
        AgentProfile selected = (AgentProfile) defaultProfile.getSelectedItem();
        return selected == null ? "" : selected.id;
    }

    private void refreshDefault() {
        String id = selectedDefault();
        defaultProfile.removeAllItems();
        defaultProfile.addItem(null);
        for (AgentProfile profile : editedProfiles()) {
            defaultProfile.addItem(profile);
            if (profile.id.equals(id)) defaultProfile.setSelectedItem(profile);
        }
    }

    @Override
    public boolean isModified() {
        return enabled != null && (enabled.isSelected() != initialEnabled || profilesModified());
    }

    private boolean profilesModified() {
        return !editedProfiles().equals(initialProfiles) || !selectedDefault().equals(initialDefault);
    }

    @Override
    public void apply() throws ConfigurationException {
        try {
            for (AgentProfile profile : editedProfiles()) profile.validate();
        } catch (IllegalArgumentException ex) {
            throw new ConfigurationException(ex.getMessage());
        }
        if (profilesModified()) AgentProfiles.getInstance().saveProfiles(editedProfiles(), selectedDefault());
        if (enabled.isSelected() != initialEnabled) AgentKeymap.getInstance().applyEnabled(enabled.isSelected());
        reset();
    }

    @Override
    public void reset() {
        if (enabled == null) return;
        initialEnabled = AgentSettings.getInstance().isEnabled();
        enabled.setSelected(initialEnabled);
        status.setText(AgentKeymap.getInstance().status());
        AgentProfiles shared = AgentProfiles.getInstance();
        initialProfiles = shared.profiles();
        initialDefault = shared.getState().defaultId;
        profiles.clear();
        initialProfiles.forEach(profiles::addElement);
        refreshDefault();
        defaultProfile.setSelectedItem(null);
        for (AgentProfile profile : editedProfiles())
            if (profile.id.equals(initialDefault)) defaultProfile.setSelectedItem(profile);
    }

    @Override
    public void disposeUIResources() {
        panel = null;
        status = null;
        enabled = null;
        profiles = null;
        profileList = null;
        defaultProfile = null;
        initialProfiles = null;
        initialDefault = null;
    }

    public static final class Parent implements SearchableConfigurable {
        @Override
        public @NotNull String getId() {
            return "SnakeOrCamel";
        }

        @Override
        public String getDisplayName() {
            return "SnakeOrCamel";
        }

        @Override
        public JComponent createComponent() {
            return new JLabel("Configure Agent Terminal in the child page.");
        }

        @Override
        public boolean isModified() {
            return false;
        }

        @Override
        public void apply() {}
    }
}
