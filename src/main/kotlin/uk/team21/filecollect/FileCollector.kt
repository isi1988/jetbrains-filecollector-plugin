package uk.team21.filecollect

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VfsUtil
import java.io.BufferedWriter
import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.io.path.createDirectories
import kotlin.io.path.exists

enum class Mode { CONCAT, COPY }

data class CollectParams(
    val mode: Mode,
    val includeHeader: Boolean,
    val extensions: Set<String>,
    val selectedFiles: Set<VirtualFile>,
    val outputDir: Path?,
    val outputFile: Path?
)

object FileCollector {

    fun concatFiles(project: Project, params: CollectParams, indicator: ProgressIndicator) {
        val files = params.selectedFiles.filter { it.isValid && !it.isDirectory }
        if (files.isEmpty()) {
            Notifications.warn(project, "Нет выбранных файлов.")
            return
        }

        val outFile = params.outputFile ?: makeTempFile("concat")
        ensureParentDir(outFile)

        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        Files.newBufferedWriter(outFile, Charset.forName("UTF-8")).use { bw ->
            header(bw, "FileCollector concat output $timestamp")
            files.forEachIndexed { idx, vf ->
                indicator.checkCanceled()
                indicator.text = "Добавление: ${vf.name}"
                indicator.fraction = (idx + 1).toDouble() / files.size
                writeOneFile(bw, vf, params.includeHeader)
            }
        }

        VfsUtil.findFileByIoFile(outFile.toFile(), true)?.refresh(true, false)
        Notifications.info(project, "Готово. Выходной файл: $outFile")
    }

    fun copyFiles(project: Project, params: CollectParams, indicator: ProgressIndicator) {
        val files = params.selectedFiles.filter { it.isValid && !it.isDirectory }
        if (files.isEmpty()) {
            Notifications.warn(project, "Нет выбранных файлов.")
            return
        }

        val destRoot = params.outputDir ?: makeTempDir()
        destRoot.createDirectories()
        
        // Фильтруем файлы по выбранным расширениям
        val filteredFiles = files.filter { vf ->
            val ext = vf.extension?.lowercase()
            ext != null && ext in params.extensions
        }
        
        if (filteredFiles.isEmpty()) {
            Notifications.warn(project, "Нет файлов с выбранными расширениями.")
            return
        }
        
        val usedNames = mutableSetOf<String>()
        
        filteredFiles.forEachIndexed { idx, vf ->
            indicator.checkCanceled()
            indicator.text = "Копирование: ${vf.name}"
            indicator.fraction = (idx + 1).toDouble() / filteredFiles.size

            val originalName = vf.nameWithoutExtension
            val extension = vf.extension ?: ""
            
            // Создаем уникальное имя файла
            var uniqueName = if (extension.isEmpty()) originalName else "$originalName.$extension"
            var counter = 1
            while (usedNames.contains(uniqueName)) {
                uniqueName = if (extension.isEmpty()) {
                    "${originalName}_$counter"
                } else {
                    "${originalName}_$counter.$extension"
                }
                counter++
            }
            usedNames.add(uniqueName)
            
            val target = destRoot.resolve(uniqueName)
            
            ApplicationManager.getApplication().runReadAction<Unit> {
                vf.inputStream.use { input ->
                    Files.newOutputStream(target).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            
            // Записываем путь и название в начало файла
            addFileHeader(target, vf.path, uniqueName)
        }

        VfsUtil.findFileByIoFile(destRoot.toFile(), true)?.refresh(true, true)
        Notifications.info(project, "Готово. Скопировано ${filteredFiles.size} файлов в $destRoot")
    }

    private fun writeOneFile(bw: BufferedWriter, vf: VirtualFile, includeHeader: Boolean) {
        if (includeHeader) {
            bw.appendLine()
            bw.appendLine("===== ${vf.path} =====")
        }
        val bytes = ApplicationManager.getApplication().runReadAction<ByteArray> {
            vf.inputStream.use { it.readAllBytes() }
        }
        val text = bytes.toString(Charset.forName("UTF-8"))
        bw.appendLine(text)
    }

    private fun header(bw: BufferedWriter, title: String) {
        bw.appendLine("/* $title */")
        bw.appendLine()
    }

    private fun ensureParentDir(path: Path) {
        val parent = path.parent ?: return
        if (!parent.exists()) parent.createDirectories()
    }

    private fun makeTempDir(): Path = Files.createTempDirectory("jb-filecollector-")
    private fun makeTempFile(prefix: String): Path = Files.createTempFile("jb-filecollector-$prefix-", ".txt")
    
    private fun addFileHeader(filePath: Path, originalPath: String, fileName: String) {
        try {
            val originalContent = Files.readAllBytes(filePath)
            val header = "// Исходный путь: $originalPath\n// Имя файла: $fileName\n\n"
            Files.write(filePath, header.toByteArray() + originalContent)
        } catch (e: Exception) {
            // Игнорируем ошибки при добавлении заголовка
        }
    }

    private fun projectRelativePath(project: Project, vf: VirtualFile): Path {
        val index = ProjectFileIndex.getInstance(project)
        val contentRoot = index.getContentRootForFile(vf)
        val rootPath = contentRoot?.toNioPath()
        val filePath = vf.toNioPath()
        return try {
            if (rootPath != null) rootPath.relativize(filePath) else filePath.fileName
        } catch (_: IllegalArgumentException) {
            filePath.fileName
        }
    }
}
