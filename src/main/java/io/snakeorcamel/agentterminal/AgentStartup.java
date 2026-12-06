package io.snakeorcamel.agentterminal;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class AgentStartup implements ProjectActivity {
    @Override
    public @Nullable Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        // No terminal service is created here, including when enabled.
        ApplicationManager.getApplication().invokeLater(() -> {
            if (!project.isDisposed()) {
                AgentProfiles.getInstance(project);
            }
            AgentKeymap.getInstance().reconcile();
        });
        return Unit.INSTANCE;
    }
}
