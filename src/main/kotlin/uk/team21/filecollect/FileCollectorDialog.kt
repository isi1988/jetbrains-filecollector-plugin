package uk.team21.filecollect

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.components.*
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.JBUI
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import javax.swing.*
import javax.swing.tree.DefaultMutableTreeNode
import javax.swing.tree.TreePath
import javax.swing.tree.TreeSelectionModel
import com.intellij.ui.CheckboxTree
import com.intellij.ui.CheckedTreeNode
import com.intellij.util.ui.tree.TreeUtil

class FileCollectorDialog(private val project: Project) : DialogWrapper(project) {

    private val extensionCheckboxes = mutableMapOf<String, JBCheckBox>()
    private val extensionPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
    }
    private val scanBtn = JButton("Scan")
    private val listModel = DefaultListModel<VirtualFile>()
    private val fileList = JBList(listModel).apply { 
        visibleRowCount = 12
        selectionMode = ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
    }
    private val selectAll = JBCheckBox("Select all", true)
    private val copyToClipboardBtn = JButton("Copy to clipboard").apply {
        isEnabled = false
    }
    private val copyAllToClipboardBtn = JButton("Copy all files to clipboard").apply {
        isEnabled = false
    }

    private val modeConcatRadio = JBRadioButton("Combine into one .txt file", true)
    private val modeCopyRadio = JBRadioButton("Copy to folder")
    private val includeHeader = JBCheckBox("Include header with file path", true)
    
    private val excludeTree = createExcludeTree()
    private val excludeField = JBTextField(".env,build,out,.gradle,.idea,node_modules,target,dist")

    init {
        ButtonGroup().apply {
            add(modeConcatRadio)
            add(modeCopyRadio)
        }
        title = "FileCollector Tools"
        isResizable = true
        initializeExtensions()
        init()
        wire()
    }

    private fun initializeExtensions() {
        val projectExtensions = getProjectExtensions()
        val popularExtensions = setOf("kt", "java", "xml", "gradle", "kts", "py", "js", "ts", "jsx", "tsx")
        
        // Сортируем расширения: сначала популярные, найденные в проекте, потом остальные
        val sortedExtensions = projectExtensions.sortedWith { a, b ->
            val aIsPopular = a in popularExtensions
            val bIsPopular = b in popularExtensions
            when {
                aIsPopular && !bIsPopular -> -1
                !aIsPopular && bIsPopular -> 1
                else -> a.compareTo(b)
            }
        }
        
        sortedExtensions.forEach { ext ->
            val isSelected = ext in popularExtensions
            val checkbox = JBCheckBox(ext, isSelected)
            extensionCheckboxes[ext] = checkbox
            extensionPanel.add(checkbox)
        }
    }
    
    private fun createExcludeTree(): CheckboxTree {
        val root = CheckedTreeNode("Exclude folders")
        
        val commonFolders = listOf(
            FolderData(".env", "Environment files", true),
            FolderData("build", "Build directories", true),
            FolderData("out", "Output directories", true),
            FolderData(".gradle", "Gradle cache", true),
            FolderData(".idea", "IntelliJ IDEA settings", true),
            FolderData("node_modules", "Node.js dependencies", true),
            FolderData("target", "Maven/Rust target", true),
            FolderData("dist", "Distribution files", true),
            FolderData(".git", "Git metadata", false),
            FolderData(".vscode", "VS Code settings", false),
            FolderData(".settings", "Eclipse settings", false),
            FolderData("__pycache__", "Python cache", false),
            FolderData(".pytest_cache", "Pytest cache", false),
            FolderData("coverage", "Coverage reports", false),
            FolderData("logs", "Log files", false),
            FolderData("tmp", "Temporary files", false),
            FolderData("temp", "Temporary files", false)
        )
        
        commonFolders.forEach { folder ->
            val node = CheckedTreeNode(folder)
            node.isChecked = folder.selected
            root.add(node)
        }
        
        val tree = CheckboxTree(CheckboxTreeCellRenderer(), root)
        tree.isRootVisible = false
        tree.showsRootHandles = true
        tree.selectionModel.selectionMode = TreeSelectionModel.SINGLE_TREE_SELECTION
        TreeUtil.expandAll(tree)
        
        return tree
    }
    
    data class FolderData(
        val name: String,
        val description: String, 
        val selected: Boolean
    ) {
        override fun toString(): String = "$name - $description"
    }
    
    class CheckboxTreeCellRenderer : CheckboxTree.CheckboxTreeCellRenderer() {
        override fun customizeRenderer(
            tree: JTree,
            value: Any,
            selected: Boolean,
            expanded: Boolean,
            leaf: Boolean,
            row: Int,
            hasFocus: Boolean
        ) {
            if (value is CheckedTreeNode && value.userObject is FolderData) {
                val folder = value.userObject as FolderData
                textRenderer.append(folder.name, com.intellij.ui.SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES)
                textRenderer.append(" - " + folder.description, com.intellij.ui.SimpleTextAttributes.GRAY_ATTRIBUTES)
            }
        }
    }

    private fun getProjectExtensions(): Set<String> {
        return ApplicationManager.getApplication().runReadAction<Set<String>> {
            val base = project.baseDir ?: project.projectFile?.parent ?: return@runReadAction emptySet()
            val extensions = mutableSetOf<String>()
            val excludeDirs = setOf(".gradle", ".idea", "build", "out", "node_modules", "target", "dist", ".git")
            
            VfsUtilCore.iterateChildrenRecursively(base, null) { vf ->
                val path = vf.path
                val shouldExclude = excludeDirs.any { excludeDir ->
                    path.contains("/$excludeDir/") || path.contains("\\$excludeDir\\")
                }
                
                if (!shouldExclude && !vf.isDirectory) {
                    vf.extension?.lowercase()?.let { ext ->
                        if (ext.isNotEmpty()) extensions.add(ext)
                    }
                }
                !shouldExclude
            }
            extensions
        }
    }

    private fun wire() {
        scanBtn.addActionListener { refreshList() }

        selectAll.addActionListener {
            fileList.clearSelection()
            if (selectAll.isSelected && listModel.size() > 0) {
                fileList.selectionModel.addSelectionInterval(0, listModel.size() - 1)
            }
        }

        fileList.addListSelectionListener {
            copyToClipboardBtn.isEnabled = fileList.selectedValuesList.size == 1
            copyAllToClipboardBtn.isEnabled = fileList.selectedValuesList.isNotEmpty()
        }

        copyToClipboardBtn.addActionListener {
            val selectedFile = fileList.selectedValue
            if (selectedFile != null) {
                copyFileToClipboard(selectedFile)
            }
        }

        copyAllToClipboardBtn.addActionListener {
            val selectedFiles = fileList.selectedValuesList
            if (selectedFiles.isNotEmpty()) {
                copyAllFilesToClipboard(selectedFiles)
            }
        }

        modeConcatRadio.addActionListener { syncMode() }
        modeCopyRadio.addActionListener { syncMode() }
    }

    private fun syncMode() {
        includeHeader.isEnabled = modeConcatRadio.isSelected
    }

    private fun refreshList() {
        listModel.clear()
        val exts = getSelectedExtensions()
        val excludeDirs = excludeDirs()
        FileScanner.scanProject(project, exts, excludeDirs).forEach { listModel.addElement(it) }
        if (listModel.size() > 0) {
            fileList.selectionModel.addSelectionInterval(0, listModel.size() - 1)
        }
    }

    private fun copyFileToClipboard(file: VirtualFile) {
        try {
            val content = ApplicationManager.getApplication().runReadAction<String> {
                String(file.inputStream.readAllBytes())
            }
            val selection = StringSelection(content)
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            clipboard.setContents(selection, null)
            
            // Open folder containing the file
            if (Desktop.isDesktopSupported()) {
                val desktop = Desktop.getDesktop()
                if (desktop.isSupported(Desktop.Action.OPEN)) {
                    val fileParent = File(file.parent.path)
                    desktop.open(fileParent)
                }
            }
            
            Notifications.info(project, "File copied to clipboard: ${file.name}")
        } catch (e: Exception) {
            Notifications.warn(project, "Error copying file: ${e.message}")
        }
    }

    private fun copyAllFilesToClipboard(files: List<VirtualFile>) {
        try {
            val timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            val combinedContent = StringBuilder()
            
            combinedContent.appendLine("/* FileCollector collected files - $timestamp */")
            combinedContent.appendLine()
            
            files.forEach { file ->
                val content = ApplicationManager.getApplication().runReadAction<String> {
                    String(file.inputStream.readAllBytes())
                }
                
                if (includeHeader.isSelected) {
                    combinedContent.appendLine()
                    combinedContent.appendLine("===== ${file.path} =====")
                }
                combinedContent.appendLine(content)
            }
            
            val selection = StringSelection(combinedContent.toString())
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            clipboard.setContents(selection, null)
            
            Notifications.info(project, "Copied ${files.size} files to clipboard")
        } catch (e: Exception) {
            Notifications.warn(project, "Error copying files: ${e.message}")
        }
    }

    override fun createCenterPanel(): JComponent {
        val main = panel {
            group("Filter by extensions") {
                row("Extensions:") { 
                    cell(JBScrollPane(extensionPanel).apply {
                        preferredSize = java.awt.Dimension(200, 150)
                        verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
                        horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
                    }).resizableColumn()
                    cell(scanBtn) 
                }
                row("Exclude folders:") { 
                    cell(JBScrollPane(excludeTree).apply {
                        preferredSize = java.awt.Dimension(400, 200)
                        verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
                        horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
                    }).resizableColumn()
                    comment("Select folders to exclude from scanning")
                }
                row("Additional:") { 
                    cell(excludeField).resizableColumn()
                    comment("Additional folders separated by comma")
                }
                row { cell(selectAll) }
            }
            group("Files") {
                row { label("Found files:") }
                row { cell(JBUI.Panels.simplePanel(JBScrollPane(fileList)).withPreferredSize(700, 340)).resizableColumn() }
                row { 
                    cell(copyToClipboardBtn)
                    cell(copyAllToClipboardBtn)
                }
            }
            group("Mode") {
                buttonsGroup {
                    row { cell(modeConcatRadio) }
                    row { cell(modeCopyRadio) }
                }
                row { cell(includeHeader) }
            }
        }

        syncMode()
        return main
    }

    override fun doValidate(): ValidationInfo? {
        if (listModel.size() == 0) return ValidationInfo("No files found for selected extensions")
        return null
    }

    fun getParams(): CollectParams {
        val selected = fileList.selectedValuesList.toSet()
        val mode = if (modeConcatRadio.isSelected) Mode.CONCAT else Mode.COPY
        return CollectParams(
            mode = mode,
            includeHeader = includeHeader.isSelected,
            extensions = getSelectedExtensions(),
            selectedFiles = selected,
            outputDir = if (mode == Mode.COPY) null else null,
            outputFile = if (mode == Mode.CONCAT) null else null
        )
    }

    private fun getSelectedExtensions(): Set<String> =
        extensionCheckboxes.filter { it.value.isSelected }.keys.toSet()
    
    private fun excludeDirs(): Set<String> {
        val fromTree = getSelectedFoldersFromTree()
        val fromField = excludeField.text
            .split(',')
            .mapNotNull { it.trim().ifBlank { null } }
            .toSet()
        return fromTree + fromField
    }
    
    private fun getSelectedFoldersFromTree(): Set<String> {
        val selectedFolders = mutableSetOf<String>()
        val root = excludeTree.model.root as CheckedTreeNode
        
        for (i in 0 until root.childCount) {
            val child = root.getChildAt(i) as CheckedTreeNode
            if (child.isChecked && child.userObject is FolderData) {
                val folder = child.userObject as FolderData
                selectedFolders.add(folder.name)
            }
        }
        
        return selectedFolders
    }
}

object FileScanner {
    fun scanProject(project: Project, extensions: Set<String>, excludeDirs: Set<String>): List<VirtualFile> {
        return ApplicationManager.getApplication().runReadAction<List<VirtualFile>> {
            val base = project.baseDir ?: project.projectFile?.parent ?: return@runReadAction emptyList()
            val list = mutableListOf<VirtualFile>()
            VfsUtilCore.iterateChildrenRecursively(base, null) { vf ->
                val path = vf.path
                val shouldExclude = excludeDirs.any { excludeDir ->
                    path.contains("/$excludeDir/") || path.contains("\\$excludeDir\\")
                }

                if (shouldExclude) {
                    false
                } else {
                    if (!vf.isDirectory) {
                        val ext = vf.extension?.lowercase()
                        if (ext != null && ext in extensions) list += vf
                    }
                    true
                }
            }
            list.sortedBy { it.path }
        }
    }
}


