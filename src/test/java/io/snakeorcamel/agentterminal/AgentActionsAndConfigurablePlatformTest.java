package io.snakeorcamel.agentterminal;

import com.intellij.notification.Notification;
import com.intellij.notification.Notifications;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileTypes.PlainTextFileType;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.KeymapManager;
import com.intellij.openapi.keymap.ex.KeymapManagerEx;
import com.intellij.openapi.project.DumbAware;
import com.intellij.testFramework.ServiceContainerUtil;
import com.intellij.testFramework.TestActionEvent;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JList;

public class AgentActionsAndConfigurablePlatformTest extends BasePlatformTestCase {
    private Keymap originalKeymap;
    private Keymap scratchKeymap;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        var manager = KeymapManagerEx.getInstanceEx();
        originalKeymap = manager.getActiveKeymap();
        scratchKeymap = originalKeymap.deriveKeymap("AgentActionsTest-" + System.nanoTime());
        manager.getSchemeManager().addScheme(scratchKeymap);
        manager.setActiveKeymap(scratchKeymap);
        ServiceContainerUtil.replaceService(
                ApplicationManager.getApplication(), AgentProfiles.class, new AgentProfiles(), getTestRootDisposable());
        AgentSettings.getInstance().loadState(new AgentSettings.State());
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            AgentSettings.getInstance().getState().enabled = false;
            AgentKeymap.getInstance().reconcile();
            AgentSettings.getInstance().loadState(new AgentSettings.State());
            var manager = KeymapManagerEx.getInstanceEx();
            if (originalKeymap != null) manager.setActiveKeymap(originalKeymap);
            if (scratchKeymap != null) manager.getSchemeManager().removeScheme(scratchKeymap);
        } finally {
            super.tearDown();
        }
    }

    public void testRegisteredActionsUpdateEnablementAndThreadingContracts() {
        AnAction runAction = ActionManager.getInstance().getAction(AgentSettings.RUN_ACTION);
        AnAction insertAction = ActionManager.getInstance().getAction(AgentSettings.INSERT_ACTION);
        assertInstanceOf(runAction, AgentRunAction.class);
        assertInstanceOf(insertAction, AgentInsertReferenceAction.class);
        assertInstanceOf(runAction, DumbAware.class);
        assertInstanceOf(insertAction, DumbAware.class);
        assertEquals(ActionUpdateThread.BGT, runAction.getActionUpdateThread());
        assertEquals(ActionUpdateThread.BGT, insertAction.getActionUpdateThread());

        AnActionEvent emptyEvent = TestActionEvent.createTestEvent(runAction, SimpleDataContext.EMPTY_CONTEXT);
        runAction.update(emptyEvent);
        assertFalse(emptyEvent.getPresentation().isEnabled());

        AnActionEvent projectOnly =
                TestActionEvent.createTestEvent(runAction, SimpleDataContext.getProjectContext(getProject()));
        runAction.update(projectOnly);
        assertTrue(projectOnly.getPresentation().isEnabled());

        AnActionEvent insertNoEditor =
                TestActionEvent.createTestEvent(insertAction, SimpleDataContext.getProjectContext(getProject()));
        insertAction.update(insertNoEditor);
        assertFalse(insertNoEditor.getPresentation().isEnabled());

        myFixture.configureByText(PlainTextFileType.INSTANCE, "hello");
        AnActionEvent insertWithEditor = TestActionEvent.createTestEvent(
                insertAction,
                SimpleDataContext.builder()
                        .add(CommonDataKeys.PROJECT, getProject())
                        .add(CommonDataKeys.EDITOR, myFixture.getEditor())
                        .build());
        insertAction.update(insertWithEditor);
        assertTrue(insertWithEditor.getPresentation().isEnabled());
    }

    public void testActionsWhenDisabledOrWithoutProfilesNotifyWithoutTouchingTerminal() {
        var notifications = new ArrayList<String>();
        getProject()
                .getMessageBus()
                .connect(getTestRootDisposable())
                .subscribe(Notifications.TOPIC, new Notifications() {
                    @Override
                    public void notify(@org.jetbrains.annotations.NotNull Notification notification) {
                        notifications.add(notification.getContent());
                    }
                });

        AnAction runAction = ActionManager.getInstance().getAction(AgentSettings.RUN_ACTION);
        AnAction insertAction = ActionManager.getInstance().getAction(AgentSettings.INSERT_ACTION);
        myFixture.configureByText(PlainTextFileType.INSTANCE, "hello");

        runAction.actionPerformed(
                TestActionEvent.createTestEvent(runAction, SimpleDataContext.getProjectContext(getProject())));
        insertAction.actionPerformed(TestActionEvent.createTestEvent(
                insertAction,
                SimpleDataContext.builder()
                        .add(CommonDataKeys.PROJECT, getProject())
                        .add(CommonDataKeys.EDITOR, myFixture.getEditor())
                        .build()));
        assertEquals(2, notifications.size());
        assertTrue(notifications.getFirst().contains("Agent Terminal is off"));

        AgentKeymap.getInstance().applyEnabled(true);
        AgentProfiles.getInstance().saveProfiles(List.of(), "");
        notifications.clear();
        runAction.actionPerformed(
                TestActionEvent.createTestEvent(runAction, SimpleDataContext.getProjectContext(getProject())));
        assertEquals(1, notifications.size());
        assertTrue(notifications.getFirst().contains("Add a launch profile"));
    }

    public void testConfigurableAppliesEnablementProfileDeletionAndDefaultSelection() throws Exception {
        var configurable = new AgentConfigurable();
        var root = configurable.createComponent();
        try {
            assertFalse(configurable.isModified());

            JCheckBox enabled = find(root, JCheckBox.class);
            JList<?> profileList = find(root, JList.class);
            JComboBox<?> defaultCombo = find(root, JComboBox.class);
            JButton deleteButton = components(root).stream()
                    .filter(JButton.class::isInstance)
                    .map(JButton.class::cast)
                    .filter(b -> "Delete".equals(b.getText()))
                    .findFirst()
                    .orElseThrow();

            assertEquals(4, profileList.getModel().getSize());
            enabled.setSelected(true);
            profileList.setSelectedIndex(0);
            deleteButton.doClick(0);
            assertEquals(3, profileList.getModel().getSize());
            AgentProfile selected = (AgentProfile) profileList.getModel().getElementAt(1);
            defaultCombo.setSelectedItem(selected);

            assertTrue(configurable.isModified());
            configurable.apply();

            assertFalse(configurable.isModified());
            assertTrue(AgentSettings.getInstance().isEnabled());
            assertEquals(3, AgentProfiles.getInstance().profiles().size());
            assertEquals(selected, AgentProfiles.getInstance().defaultProfile());
            assertTrue(List.of(KeymapManager.getInstance().getActiveKeymap().getShortcuts(AgentSettings.INSERT_ACTION))
                    .contains(AgentKeymap.shortcut()));

            enabled.setSelected(false);
            assertTrue(configurable.isModified());
            configurable.apply();
            assertFalse(AgentSettings.getInstance().isEnabled());
            assertFalse(List.of(KeymapManager.getInstance().getActiveKeymap().getShortcuts(AgentSettings.INSERT_ACTION))
                    .contains(AgentKeymap.shortcut()));
        } finally {
            configurable.disposeUIResources();
        }
    }

    private static <T extends Component> T find(Component root, Class<T> type) {
        return components(root).stream()
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst()
                .orElseThrow();
    }

    private static List<Component> components(Component root) {
        var result = new ArrayList<Component>();
        result.add(root);
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                result.addAll(components(child));
            }
        }
        return result;
    }
}
