# FileCollector Tools 🗂️

[![IntelliJ IDEA Plugin](https://img.shields.io/badge/IntelliJ%20IDEA-Plugin-orange.svg)](https://plugins.jetbrains.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9+-blue.svg)](https://kotlinlang.org/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

> **Efficiently collect, filter, and export your project files for documentation, code reviews, or AI assistance.**

FileCollector Tools is a powerful IntelliJ IDEA plugin that streamlines the process of gathering and organizing project files. Perfect for developers who need to quickly prepare code for AI assistants, create documentation, or share project snippets.

## ✨ Key Features

### 🎯 Smart File Filtering
- **Extension-based filtering** with intelligent suggestions based on your project
- **Popular extensions** are automatically selected (kt, java, xml, gradle, py, js, ts, etc.)
- **Custom extension support** for any file type

### 📁 Advanced Folder Exclusion
- **Interactive tree view** to visually select folders to exclude
- **Pre-configured common folders**: `build/`, `node_modules/`, `.gradle/`, `.idea/`, `target/`, `dist/`, etc.
- **Additional custom exclusions** via text input

### 🚀 Multiple Export Modes
- **Combine Mode**: Merge all files into a single `.txt` file with optional file path headers
- **Copy Mode**: Copy selected files to a destination folder maintaining structure
- **Clipboard Integration**: Instantly copy single files or multiple files to clipboard

### 🎨 User-Friendly Interface
- **Visual file selection** from filtered results
- **Select all/none** options for quick selection
- **Real-time file scanning** with progress feedback
- **Responsive design** with resizable components

## 🚀 Quick Start

### Installation
1. Download the latest release from the [releases page](../../releases)
2. In IntelliJ IDEA: **File → Settings → Plugins → ⚙️ → Install Plugin from Disk...**
3. Select the downloaded `.zip` file and restart the IDE

### Usage
1. **Open the plugin**: `Tools → File Collector` or press `Ctrl+Shift+C` (`Cmd+Shift+C` on macOS)
2. **Select extensions**: Choose which file types to include
3. **Exclude folders**: Use the tree view to exclude unwanted directories
4. **Scan files**: Click "Scan" to find matching files in your project
5. **Select files**: Choose specific files or use "Select all"
6. **Export**: Copy to clipboard or save to file

## 🎯 Perfect Use Cases

- 📝 **AI Assistance**: Prepare code for ChatGPT, Claude, or other AI tools
- 📋 **Documentation**: Create comprehensive code examples
- 🔍 **Code Reviews**: Package relevant files for review
- 📤 **Team Collaboration**: Share project snippets with colleagues
- 📊 **Project Analysis**: Generate project overviews and reports

## 🛠️ Development

### Building the Plugin
```bash
./gradlew build
```

### Running in Development
```bash
./gradlew runIde
```

### Building Distribution
```bash
./gradlew buildPlugin
```
The plugin `.zip` file will be created in `build/distributions/`

## 🔧 Technical Details

- **Platform**: IntelliJ IDEA 2023.1+
- **Language**: Kotlin
- **Build System**: Gradle with Kotlin DSL
- **Encoding**: UTF-8 by default
- **File Handling**: Supports text files of any size

## 📋 Keyboard Shortcuts

| Action | Windows/Linux | macOS |
|--------|---------------|-------|
| Open FileCollector | `Ctrl+Shift+C` | `Cmd+Shift+C` |

## 🐛 Troubleshooting

### Common Issues
- **Large files**: For very large projects, scanning might take time. Use folder exclusions to improve performance.
- **Binary files**: Use "Copy Mode" for binary files instead of concatenation.
- **Memory usage**: If you encounter memory issues with large files, try selecting fewer files at once.

## 🤝 Contributing

We welcome contributions! Please feel free to submit issues, feature requests, or pull requests.

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests if applicable
5. Submit a pull request

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- Built with [IntelliJ Platform SDK](https://plugins.jetbrains.com/docs/)
- Inspired by the need for efficient code sharing with AI assistants
- Thanks to the JetBrains community for excellent documentation

---

**Happy coding! 🚀**
