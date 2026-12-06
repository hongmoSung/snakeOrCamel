package io.snakeorcamel.caseconvert;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.actionSystem.KeyboardShortcut;
import com.intellij.openapi.actionSystem.Presentation;
import com.intellij.openapi.actionSystem.Shortcut;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.command.CommandEvent;
import com.intellij.openapi.command.CommandListener;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.fileTypes.PlainTextFileType;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.KeymapManager;
import com.intellij.openapi.project.DumbAware;
import com.intellij.testFramework.TestActionEvent;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import java.util.List;
import javax.swing.KeyStroke;

/** Exercises the registered action against real editor documents and commands. */
public class CaseConvertActionTest extends BasePlatformTestCase {

    public void testConvertsSnakeCaseSelection() {
        configure("<selection><caret>my_variable_name</selection>");

        convert();

        assertText("myVariableName");
    }

    public void testConvertsKebabCaseSelection() {
        configure("<selection><caret>my-variable-name</selection>");

        convert();

        assertText("myVariableName");
    }

    public void testConvertsCamelCaseSelection() {
        configure("<selection><caret>myVariableName</selection>");

        convert();

        assertText("my_variable_name");
    }

    public void testConvertsOnlySelectedText() {
        configure("before <selection><caret>HTTPServer</selection> after");

        convert();

        assertText("before http_server after");
    }

    public void testConvertsMultipleSelectionsWithDifferentLengthChanges() {
        configure(
                "<selection><caret>first_name</selection> + <selection><caret>secondValue</selection> + <selection><caret>third-name</selection>");
        assertEquals(3, myFixture.getEditor().getCaretModel().getCaretCount());

        convert();

        assertText("firstName + second_value + thirdName");
    }

    public void testSkipsBlankSelectionsAndUnselectedCarets() {
        configure("<selection><caret>first_name</selection> + <selection><caret>   </selection> + untouched<caret>");
        assertEquals(3, myFixture.getEditor().getCaretModel().getCaretCount());

        convert();

        assertText("firstName +     + untouched");
    }

    public void testLeavesDocumentUnchangedWithoutSelection() {
        configure("myVariableName<caret>");

        myFixture.testAction(action());

        assertText("myVariableName");
    }

    public void testEnablesActionWhenOnlySecondaryCaretHasSelection() {
        // The fixture treats the last caret marker as the primary caret.
        configure("<selection><caret>first_name</selection> + second<caret>");
        assertEquals(2, myFixture.getEditor().getCaretModel().getCaretCount());
        assertFalse(myFixture.getEditor().getCaretModel().getPrimaryCaret().hasSelection());

        Presentation presentation = myFixture.testAction(action());

        assertTrue(presentation.isEnabledAndVisible());
        assertText("firstName + second");
    }

    public void testDisablesAndHidesActionWithoutSelection() {
        configure("myVariableName<caret>");

        Presentation presentation = myFixture.testAction(action());

        assertFalse(presentation.isEnabled());
        assertFalse(presentation.isVisible());
    }

    public void testHandlesMissingEditor() {
        AnAction action = action();
        AnActionEvent event = TestActionEvent.createTestEvent(action, SimpleDataContext.EMPTY_CONTEXT);

        action.update(event);
        action.actionPerformed(event);

        assertFalse(event.getPresentation().isEnabled());
        assertFalse(event.getPresentation().isVisible());
    }

    public void testUndoesAndRedoesAllSelectionsAsOneCommand() {
        String original = "first_name + secondValue + third-name";
        String converted = "firstName + second_value + thirdName";
        configure(
                "<selection><caret>first_name</selection> + <selection><caret>secondValue</selection> + <selection><caret>third-name</selection>");

        convert();
        assertText(converted);

        myFixture.performEditorAction(IdeActions.ACTION_UNDO);
        assertText(original);

        myFixture.performEditorAction(IdeActions.ACTION_REDO);
        assertText(converted);
    }

    public void testRegistersPlatformSpecificKeymapShortcuts() {
        KeymapManager manager = KeymapManager.getInstance();
        KeyboardShortcut defaultShortcut = new KeyboardShortcut(KeyStroke.getKeyStroke("control alt C"), null);
        KeyboardShortcut macShortcut = new KeyboardShortcut(KeyStroke.getKeyStroke("control meta C"), null);

        assertShortcuts(manager.getKeymap(KeymapManager.DEFAULT_IDEA_KEYMAP), defaultShortcut);
        assertShortcuts(manager.getKeymap(KeymapManager.MAC_OS_X_KEYMAP), macShortcut);
        assertShortcuts(manager.getKeymap(KeymapManager.MAC_OS_X_10_5_PLUS_KEYMAP), macShortcut);
    }

    public void testDisablesAndSkipsReadOnlyDocument() {
        configure("<selection><caret>my_variable_name</selection>");
        Document document = myFixture.getEditor().getDocument();
        document.setReadOnly(true);
        try {
            AnAction action = action();
            AnActionEvent event = TestActionEvent.createTestEvent(
                    action,
                    SimpleDataContext.builder()
                            .add(CommonDataKeys.EDITOR, myFixture.getEditor())
                            .add(CommonDataKeys.PROJECT, getProject())
                            .build());

            action.update(event);
            assertFalse(event.getPresentation().isEnabled());
            assertFalse(event.getPresentation().isVisible());

            action.actionPerformed(event);
            assertText("my_variable_name");
        } finally {
            document.setReadOnly(false);
        }
    }

    public void testDisablesAndSkipsViewerEditor() {
        Document document = EditorFactory.getInstance().createDocument("my_variable_name");
        Editor viewer = EditorFactory.getInstance().createViewer(document, getProject());
        try {
            viewer.getSelectionModel().setSelection(0, document.getTextLength());
            AnAction action = action();
            AnActionEvent event = TestActionEvent.createTestEvent(
                    action,
                    SimpleDataContext.builder()
                            .add(CommonDataKeys.EDITOR, viewer)
                            .add(CommonDataKeys.PROJECT, getProject())
                            .build());

            action.update(event);
            assertFalse(event.getPresentation().isEnabled());
            assertFalse(event.getPresentation().isVisible());

            action.actionPerformed(event);
            assertEquals("my_variable_name", document.getText());
        } finally {
            EditorFactory.getInstance().releaseEditor(viewer);
        }
    }

    public void testSkipsGuardedBlockSelectionAndConvertsUnlockedSelection() {
        configure("<selection><caret>first_name</selection> + <selection><caret>second_name</selection>");
        Document document = myFixture.getEditor().getDocument();
        var guard = document.createGuardedBlock(0, "first_name".length());
        try {
            convert();
            assertText("first_name + secondName");
        } finally {
            document.removeGuardedBlock(guard);
        }
    }

    public void testDisablesActionWhenOnlySelectionIsGuarded() {
        configure("<selection><caret>first_name</selection>");
        Document document = myFixture.getEditor().getDocument();
        var guard = document.createGuardedBlock(0, "first_name".length());
        try {
            Presentation presentation = myFixture.testAction(action());
            assertFalse(presentation.isEnabled());
            assertFalse(presentation.isVisible());
            assertText("first_name");
        } finally {
            document.removeGuardedBlock(guard);
        }
    }

    public void testActionIsDumbAware() {
        assertInstanceOf(action(), DumbAware.class);
    }

    public void testPreservesSeparatorOnlySelectionWithoutModifyingDocument() {
        configure("<selection><caret>___</selection> + <selection><caret>--</selection>");
        long stamp = myFixture.getEditor().getDocument().getModificationStamp();

        convert();

        assertText("___ + --");
        assertEquals(stamp, myFixture.getEditor().getDocument().getModificationStamp());
    }

    public void testSkipsWriteCommandWhenSelectionIsBlankOrUnchanged() {
        configure("<selection><caret>   </selection> + <selection><caret>single</selection>");
        long stamp = myFixture.getEditor().getDocument().getModificationStamp();
        var commands = new java.util.ArrayList<String>();
        getProject()
                .getMessageBus()
                .connect(getTestRootDisposable())
                .subscribe(CommandListener.TOPIC, new CommandListener() {
                    @Override
                    public void commandStarted(@org.jetbrains.annotations.NotNull CommandEvent event) {
                        commands.add(event.getCommandName());
                    }
                });

        convert();

        assertText("    + single");
        assertEquals(stamp, myFixture.getEditor().getDocument().getModificationStamp());
        assertEmpty(commands);
    }

    public void testRecordsNamedUndoCommand() {
        configure("<selection><caret>my_var</selection>");
        var commands = new java.util.ArrayList<String>();
        getProject()
                .getMessageBus()
                .connect(getTestRootDisposable())
                .subscribe(CommandListener.TOPIC, new CommandListener() {
                    @Override
                    public void commandStarted(@org.jetbrains.annotations.NotNull CommandEvent event) {
                        commands.add(event.getCommandName());
                    }
                });

        convert();

        assertText("myVar");
        assertEquals(List.of("Snake or Camel"), commands);
    }

    private static void assertShortcuts(Keymap keymap, Shortcut expected) {
        assertNotNull("Expected keymap to exist", keymap);
        assertEquals(List.of(expected), List.of(keymap.getShortcuts("Name.Convert")));
    }

    private void configure(String text) {
        myFixture.configureByText(PlainTextFileType.INSTANCE, text);
    }

    private AnAction action() {
        AnAction action = ActionManager.getInstance().getAction("Name.Convert");
        assertInstanceOf(action, CaseConvertAction.class);
        return action;
    }

    private void convert() {
        Presentation presentation = myFixture.testAction(action());
        assertTrue("The action must be enabled for selected text", presentation.isEnabledAndVisible());
    }

    private void assertText(String expected) {
        assertEquals(expected, myFixture.getEditor().getDocument().getText());
    }
}
