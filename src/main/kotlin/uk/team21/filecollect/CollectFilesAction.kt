package uk.team21.filecollect

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task

class CollectFilesAction : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        
        val dialog = FileCollectorDialog(project)
        if (dialog.showAndGet()) {
            val params = dialog.getParams()
            
            ProgressManager.getInstance().run(object : Task.Backgroundable(project, "Collecting files") {
                override fun run(indicator: ProgressIndicator) {
                    try {
                        when (params.mode) {
                            Mode.CONCAT -> FileCollector.concatFiles(project, params, indicator)
                            Mode.COPY -> FileCollector.copyFiles(project, params, indicator)
                        }
                    } catch (t: Throwable) {
                        Notifications.error(project, "Ошибка: ${t.message ?: t::class.java.simpleName}")
                    }
                }
            })
        }
    }
}
