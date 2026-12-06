package io.snakeorcamel.agentterminal;

import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.util.Disposer;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import java.util.List;

public class AgentProfileDialogPlatformTest extends BasePlatformTestCase {
    public void testDefaultAndDuplicateNamesSelectActualProfile() {
        var first = new AgentProfile("same", AgentProfile.Kind.Claude, "claude");
        var second = new AgentProfile("same", AgentProfile.Kind.Codex, "codex");
        var dialog = new AgentProfileDialog(getProject(), List.of(first, second), "Run Agent", "Choose a profile.");
        try {
            assertSame(first, dialog.selectedProfile());
            ((ComboBox<?>) dialog.getPreferredFocusedComponent()).setSelectedIndex(1);
            assertSame(second, dialog.selectedProfile());
            dialog.close(DialogWrapper.OK_EXIT_CODE);
            assertTrue(dialog.isOK());
        } finally {
            Disposer.dispose(dialog.getDisposable());
        }
    }

    public void testCancellationDoesNotChangeDefault() {
        var profiles = AgentProfiles.getInstance(getProject());
        String original = profiles.getState().defaultId;
        var choices = List.of(
                new AgentProfile("Claude", AgentProfile.Kind.Claude, "claude"),
                new AgentProfile("Codex", AgentProfile.Kind.Codex, "codex"));
        var dialog = new AgentProfileDialog(getProject(), choices, "Agent Terminal", "Choose a default.");
        try {
            ((ComboBox<?>) dialog.getPreferredFocusedComponent()).setSelectedIndex(1);
            dialog.doCancelAction();
            assertFalse(dialog.isOK());
            assertEquals(original, profiles.getState().defaultId);
        } finally {
            Disposer.dispose(dialog.getDisposable());
        }
    }

    public void testEmptyChoicesCannotBeConfirmed() {
        var dialog = new AgentProfileDialog(getProject(), List.of(), "Run Agent", "Choose a profile.");
        try {
            assertNull(dialog.selectedProfile());
            assertFalse(dialog.isOKActionEnabled());
        } finally {
            Disposer.dispose(dialog.getDisposable());
        }
    }

    public void testProfileEditorDialogValidatesInlineAndReturnsEditedCopy() {
        var empty = new AgentConfigurable.ProfileEditorDialog(new AgentProfile());
        try {
            assertNotNull(empty.doValidate());
        } finally {
            Disposer.dispose(empty.getDisposable());
        }

        var original = new AgentProfile("Claude", AgentProfile.Kind.Claude, "claude");
        var editor = new AgentConfigurable.ProfileEditorDialog(original);
        try {
            assertNull(editor.doValidate());
            assertEquals(original, editor.editedProfile());
            assertNotSame(original, editor.editedProfile());
        } finally {
            Disposer.dispose(editor.getDisposable());
        }
    }

    public void testProfileEditorDialogPrefillsDefaultsForAntigravityAndJunieWithoutOverwritingCustomValues() {
        var fresh = new AgentConfigurable.ProfileEditorDialog(new AgentProfile());
        try {
            fresh.selectKind(AgentProfile.Kind.Antigravity);
            AgentProfile antigravity = fresh.editedProfile();
            assertEquals("Antigravity", antigravity.name);
            assertEquals(AgentProfile.Kind.Antigravity, antigravity.kind);
            assertEquals("agy", antigravity.command);
            assertNull(fresh.doValidate());

            fresh.selectKind(AgentProfile.Kind.Junie);
            AgentProfile junie = fresh.editedProfile();
            assertEquals("Junie", junie.name);
            assertEquals(AgentProfile.Kind.Junie, junie.kind);
            assertEquals("junie", junie.command);
            assertNull(fresh.doValidate());
        } finally {
            Disposer.dispose(fresh.getDisposable());
        }

        var customized = new AgentConfigurable.ProfileEditorDialog(
                new AgentProfile("My Agent", AgentProfile.Kind.Codex, "codex --resume"));
        try {
            customized.selectKind(AgentProfile.Kind.Antigravity);
            AgentProfile edited = customized.editedProfile();
            assertEquals("My Agent", edited.name);
            assertEquals("codex --resume", edited.command);
            assertEquals(AgentProfile.Kind.Antigravity, edited.kind);
        } finally {
            Disposer.dispose(customized.getDisposable());
        }
    }
}
