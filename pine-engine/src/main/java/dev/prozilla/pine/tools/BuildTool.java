package dev.prozilla.pine.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.common.logging.handler.StandardErrorLogHandler;
import dev.prozilla.pine.common.logging.handler.StandardOutputLogHandler;
import dev.prozilla.pine.common.system.Ansi;
import dev.prozilla.pine.common.system.FileSystem;
import dev.prozilla.pine.common.system.Platform;
import org.gradle.tooling.GradleConnector;
import org.gradle.tooling.ProjectConnection;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Tool for building applications made with the Pine engine.
 */
public class BuildTool {
	
	// Files and folders
	/** Output directory for the build tool. */
	public static final String BUILD_PATH = "build/pine";
	/** Temporary directory for the build tool. */
	public static final String TEMP_PATH = "build/tmp/pine";
	public static final String LAUNCH4J_TEMP_PATH = "launch4j";
	public static final String NSIS_TEMP_PATH = "nsis";
	public static final String CONFIG_NAME = "pine-config.json";
	
	// Debugging
	private static final boolean DEBUG_LAUNCH4J = true;
	private static final boolean DEBUG_NSIS = true;
	private static final boolean DEBUG_TAR = true;
	private static final boolean FINALIZE_ONLY = false;
	
	private static final Logger logger = new Logger(new StandardOutputLogHandler(), new StandardErrorLogHandler())
		.setPrefix(Logger.formatBadge("build", Ansi.GREEN));
	
	public static void main(String[] args) throws Exception {
		if (args.length == 0) {
			throw new IllegalArgumentException("Please specify the path to the application directory.");
		}
		
		try {
			run(args);
		} catch (Exception e) {
			logger.error("Build failed", e);
			System.exit(1);
		}
	}
	
	private static void run(String[] args) throws Exception {
		// Check platform
		Platform platform = Platform.get();
		if (platform == null) {
			throw new IllegalStateException("Failed to detect platform");
		}
		if (platform != Platform.WINDOWS && platform != Platform.LINUX) {
			throw new UnsupportedOperationException("Unsupported platform: " + platform.getName());
		}
		
		// Check project directory
		Path projectDir = Paths.get(args[0]).toAbsolutePath().normalize();
		if (!Files.isDirectory(projectDir)) {
			throw new IllegalArgumentException("The specified path is not a directory: " + projectDir);
		}
		
		logger.logPath("Working in project directory", projectDir.toString());
		
		// Load configuration
		logger.log("Loading configuration file...");
		Path configPath = projectDir.resolve(CONFIG_NAME);
		if (!Files.exists(configPath)) {
			throw new IllegalArgumentException(String.format("Configuration file not found: %s", CONFIG_NAME));
		}
		ObjectMapper mapper = new ObjectMapper();
		BuildConfig config;
		try {
			config = mapper.readValue(configPath.toFile(), BuildConfig.class);
		} catch (Exception e) {
			throw new RuntimeException(String.format("Failed to read config file: %s", CONFIG_NAME), e);
		}
		
		// Prepare build directory
		Path buildDir = Files.createDirectories(projectDir.resolve(BUILD_PATH));
		if (!FINALIZE_ONLY) {
			prepareBuildDir(buildDir);
		}
		Path launch4jDir = buildDir.resolve(LAUNCH4J_TEMP_PATH);
		Path tempDir = Files.createDirectories(projectDir.resolve(TEMP_PATH));
		
		if (!FINALIZE_ONLY) {
			buildShadowJar(projectDir);
			Path jrePath = downloadAndExtractJRE(config, buildDir);
			bundleResources(config, projectDir, buildDir);
			bundleMods(buildDir);
			
			if (platform == Platform.WINDOWS) {
				Path launch4jConfigPath = generateLaunch4jConfig(config, projectDir, buildDir, jrePath, launch4jDir, tempDir);
				runLaunch4j(launch4jConfigPath, launch4jDir);
			} else {
				generateLauncher(config, projectDir, buildDir);
				
				if (config.shouldIncludeShortcutScript()) {
					generateShortcutScript(config, buildDir);
				}
			}
		} else {
			logger.log("Skipping main build steps");
		}
		
		finalizeBuild(config, buildDir, launch4jDir, tempDir);
		logger.logPath(Ansi.green("Build completed in"), buildDir.toAbsolutePath().toString());
	}
	
	private static void prepareBuildDir(Path buildDir) throws IOException {
		logger.log("Clearing build directory...");
		for (File file : Objects.requireNonNull(buildDir.toFile().listFiles(), "build directory is not a directory")) {
			if (file.isDirectory()) {
				if (!file.getName().equals("jre")) {
					FileSystem.deleteDirectory(file.toPath());
				}
			} else if (!file.delete()) {
				throw new IOException("Failed to delete file: " + file);
			}
		}
	}
	
	private static void buildShadowJar(Path projectDir) {
		logger.log("Building shadow jar...");
		
		GradleConnector connector = GradleConnector.newConnector()
			.useGradleUserHomeDir(new File(System.getProperty("user.home"), ".gradle"))
			.forProjectDirectory(projectDir.toFile());
		
		try (ProjectConnection connection = connector.connect()) {
			// Run shadowJar task
			connection.newBuild()
				.forTasks("shadowJar")
				.withArguments("--stacktrace")
				.run();
		}
	}
	
	private static Path downloadAndExtractJRE(BuildConfig config, Path buildDir) throws IOException {
		Path jreOutputDir = buildDir.resolve("jre/");
		
		if (!config.shouldIncludeJre()) {
			FileSystem.deleteDirectoryIfExists(jreOutputDir);
			return null;
		}
		
		logger.log(String.format("Downloading and preparing JRE... (version: %s)", config.getJreVersion()));
		
		boolean isWindows = Platform.get() == Platform.WINDOWS;
		String os = Platform.get().getIdentifier();
		String arch = !isWindows && System.getProperty("os.arch").equals("aarch64") ? "aarch64" : "x64";
		String jreUrl = "https://api.adoptium.net/v3/binary/latest/%s/ga/%s/%s/jre/hotspot/normal/adoptium".formatted(config.getJreVersion(), os, arch);
		
		if (Files.isDirectory(jreOutputDir)) {
			if (isJreUpToDate(config, jreOutputDir, isWindows)) {
				logger.log(Ansi.green("JRE output directory already exists, skipping download"));
				return jreOutputDir;
			}
			
			FileSystem.deleteDirectory(jreOutputDir);
		}
		
		Path tempArchive = Files.createTempFile("jre", isWindows ? ".zip" : ".tar.gz");
		
		try {
			// Download JRE
			logger.logf("Downloading JRE from: %s%n(This might take a while)", jreUrl);
			try {
				FileSystem.download(jreUrl, tempArchive);
			} catch (URISyntaxException e) {
				throw new RuntimeException("Failed to download JRE", e);
			}
			
			// Extract JRE
			logger.log("Extracting JRE");
			if (isWindows) {
				FileSystem.unzip(tempArchive, jreOutputDir);
			} else {
				Files.createDirectories(jreOutputDir);
				runTar(jreOutputDir, "-xzf", tempArchive.toString(), "-C", jreOutputDir.toString());
			}
		} finally {
			Files.deleteIfExists(tempArchive);
		}
		
		// Pull contents of JRE directory up and remove JRE directory
		Path jreDir = Objects.requireNonNull(FileSystem.getSubdirectory(jreOutputDir), "JRE output directory not found");
		FileSystem.unwrapDirectory(jreDir);
		
		return jreOutputDir;
	}
	
	private static boolean isJreUpToDate(BuildConfig config, Path jreDir, boolean isWindows) throws IOException {
		if (!Files.exists(jreDir.resolve(isWindows ? "bin/java.exe" : "bin/java"))) {
			return false;
		}
		
		Path releaseFile = jreDir.resolve("release");
		if (!Files.exists(releaseFile)) {
			return false;
		}
		
		for (String line : Files.readAllLines(releaseFile)) {
			if (line.startsWith("JAVA_VERSION=")) {
				String[] parts = line.substring("JAVA_VERSION=".length()).replace("\"", "").split("[._-]");
				
				// Versions up to Java 8 use semver
				String majorVersion = parts[0].equals("1") && parts.length > 1 ? parts[1] : parts[0];
				return majorVersion.equals(config.getJreVersion());
			}
		}
		
		return false;
	}
	
	private static Path resolveJar(BuildConfig config, Path projectDir) {
		Path jar = projectDir.resolve(config.getJar()).normalize();
		if (!Files.exists(jar)) {
			throw new IllegalStateException(String.format("Missing jar file: %s%nMake sure you have the shadowJar plugin installed.%n", jar));
		}
		return jar;
	}
	
	private static Path resolveIcon(Path buildDir, String iconPath) {
		Path icon = buildDir.resolve(iconPath).normalize();
		if (!Files.exists(icon)) {
			logger.logPath("File not found", icon.toString());
			return null;
		}
		return icon;
	}
	
	private static Path generateLaunch4jConfig(BuildConfig config, Path projectDir, Path buildDir, Path jrePath, Path launch4jDir, Path tempDir) throws IOException {
		logger.log("Generating Launch4j configuration...");
		
		Path jar = resolveJar(config, projectDir);
		Path icon = resolveIcon(buildDir, config.getIconPath());
		
		String fileName = config.getOutputFileName();
		Path output = buildDir.resolve(fileName).toAbsolutePath();
		
		String launch4jConfig = """
			<launch4jConfig>
				<dontWrapJar>false</dontWrapJar>
				<chdir>.</chdir>
				<jar>%s</jar>
				<classPath>
					<mainClass>%s</mainClass>
				</classPath>
				<outfile>%s</outfile>
				<jre>
					<minVersion>%s</minVersion>
					%s
					<requiresJdk>false</requiresJdk>
					<requires64Bit>true</requires64Bit>
				</jre>
				%s
				<versionInfo>
					<companyName>%s</companyName>
					<productName>%s</productName>
					<fileDescription>%s</fileDescription>
					<fileVersion>%s</fileVersion>
					<txtFileVersion>%s</txtFileVersion>
					<copyright>%s</copyright>
					<productVersion>%s</productVersion>
					<txtProductVersion>%s</txtProductVersion>
					<internalName>%s</internalName>
					<originalFilename>%s</originalFilename>
				</versionInfo>
				<headerType>%s</headerType>
			</launch4jConfig>
			""".formatted(
			jar,
			config.getMainClass(),
			output,
			config.getJreVersion(),
			jrePath != null ? String.format("<path>%s</path>", buildDir.relativize(jrePath)) : "",
			icon != null ? String.format("<icon>%s</icon>", icon) : "",
			config.getDeveloper(),
			config.getName(),
			config.getName(),
			config.getVersion(),
			config.getVersion(),
			config.getCopyright(),
			config.getVersion(),
			config.getVersion(),
			config.getName(),
			fileName,
			config.isDebug() ? "console" : "gui"
		);
		
		Path launch4jConfigPath = launch4jDir.resolve("config.xml");
		Files.writeString(launch4jConfigPath, launch4jConfig);
		Files.writeString(tempDir.resolve("launch4j-config.xml"), launch4jConfig);
		
		return launch4jConfigPath;
	}
	
	private static void generateLauncher(BuildConfig config, Path projectDir, Path buildDir) throws IOException {
		logger.log("Generating launcher...");
		
		Path jar = resolveJar(config, projectDir);
		String jarName = config.getFileName("jar");
		Files.copy(jar, buildDir.resolve(jarName), StandardCopyOption.REPLACE_EXISTING);
		
		String launcherScript = """
			#!/bin/sh
			cd "$(dirname "$(readlink -f "$0")")" || exit 1
			
			NAME='%s'
			MIN_JAVA='%s'
			
			# The app is usually started from a menu, so errors are also shown in a dialog if possible
			show_error() {
				echo "$1" >&2
				if command -v zenity >/dev/null 2>&1; then
					zenity --error --title="$NAME" --text="$1" 2>/dev/null
				elif command -v kdialog >/dev/null 2>&1; then
					kdialog --title "$NAME" --error "$1" 2>/dev/null
				fi
			}
			
			is_number() {
				case "$1" in
					''|*[!0-9]*) return 1 ;;
				esac
			}
			
			# Prints the major version of a version string, for example 21 for 21.0.5 and 8 for 1.8.0_402
			major_version() {
				set -- $(echo "$1" | tr '._-' '   ')
				if [ "$1" = 1 ]; then echo "$2"; else echo "$1"; fi
			}
			
			if [ -x jre/bin/java ]; then
				JAVA=jre/bin/java
			elif command -v java >/dev/null 2>&1; then
				JAVA=java
			
				MAJOR=$(major_version "$(java -version 2>&1 | grep ' version "' | head -n 1 | cut -d'"' -f2)")
				if is_number "$MAJOR" && is_number "$MIN_JAVA" && [ "$MAJOR" -lt "$MIN_JAVA" ]; then
					show_error "$NAME requires Java $MIN_JAVA or newer, but Java $MAJOR was found."
					exit 1
				fi
			else
				show_error "$NAME requires Java $MIN_JAVA or newer, but no Java installation was found."
				exit 1
			fi
			
			exec "$JAVA" -cp "%s" %s "$@"
			""".formatted(
			config.getName().replace("'", "'\\''"),
			config.getJreVersion(),
			jarName,
			config.getMainClass()
		);
		
		writeExecutable(buildDir.resolve(config.getOutputFileName()), launcherScript);
	}
	
	private static void generateShortcutScript(BuildConfig config, Path buildDir) throws IOException {
		logger.log("Generating shortcut script...");
		
		Path icon = resolveIcon(buildDir, config.getLinuxIconPath());
		
		String shortcutScript = """
			#!/bin/sh
			DIR="$(cd "$(dirname "$(readlink -f "$0")")" && pwd)"
			FILE="${XDG_DATA_HOME:-$HOME/.local/share}/applications/%s"
			
			if [ "$1" = "--uninstall" ]; then
				rm -f "$FILE"
				exit 0
			fi
			
			mkdir -p "$(dirname "$FILE")" || exit 1
			sed "s|@DIR@|$DIR|g" > "$FILE" <<'EOF'
			[Desktop Entry]
			Type=Application
			Name=%s
			Exec="@DIR@/%s"
			Path=@DIR@
			%s
			Terminal=%s
			EOF
			""".formatted(
			config.getFileName("desktop"),
			config.getName(),
			config.getOutputFileName(),
			icon != null ? String.format("Icon=@DIR@/%s", buildDir.relativize(icon)) : "",
			config.isDebug()
		);
		
		writeExecutable(buildDir.resolve(config.getShortcutScriptName()), shortcutScript);
	}
	
	private static void writeExecutable(Path path, String content) throws IOException {
		Files.writeString(path, content);
		
		if (!path.toFile().setExecutable(true, false)) {
			logger.error("Failed to make file executable");
		}
	}
	
	private static void bundleResources(BuildConfig config, Path projectDir, Path buildDir) throws IOException {
		logger.log("Bundling resources...");
		
		Path targetDir = Files.createDirectories(buildDir.resolve("resources/"));
		FileSystem.deleteDirectoryIfExists(targetDir);
		Files.createDirectories(targetDir);
		
		Path resourcesDir = projectDir.resolve(config.getResourcesPath());
		
		FileSystem.copyDirectory(resourcesDir.toFile(), targetDir.toFile());
	}
	
	private static void bundleMods(Path buildDir) throws IOException {
		logger.log("Bundling mods...");
		
		Path targetDir = buildDir.resolve("mods/");
		Path modsDir = buildDir.resolve("resources/mods/");
		
		FileSystem.deleteDirectoryIfExists(targetDir);
		
		if (Files.exists(modsDir)) {
			Files.move(modsDir, targetDir);
		} else {
			Files.createDirectories(targetDir);
		}
	}
	
	private static void runLaunch4j(Path configPath, Path launch4jDir) {
		logger.log("Creating executable with Launch4j...");
		
		try {
			runCommand(
				"/tools/launch4j",
				"launch4jc.exe",
				launch4jDir,
				"Launch4j",
				DEBUG_LAUNCH4J,
				DEBUG_LAUNCH4J ? new String[] { configPath.toString(), "--l4j-debug-all" } : new String[] { configPath.toString() }
			);
		} catch (Exception e) {
			throw new RuntimeException("Failed to create executable", e);
		}
	}
	
	private static void finalizeBuild(BuildConfig config, Path buildDir, Path launch4jDir, Path tempDir) throws IOException {
		logger.log("Finalizing build...");
		
		FileSystem.deleteDirectoryIfExists(launch4jDir);
		Files.writeString(buildDir.resolve("version.txt"), config.getVersion());
		
		boolean isWindows = Platform.get() == Platform.WINDOWS;
		String archiveName = isWindows ? config.getZipFileName() : config.getTarFileName();
		if (config.shouldIncludeZip() && (!FINALIZE_ONLY || !Files.exists(buildDir.resolve(archiveName)))) {
			if (isWindows) {
				logger.log("Creating ZIP...");
				FileSystem.zip(buildDir, archiveName);
			} else {
				logger.log("Creating TAR.GZ...");
				createTarGz(buildDir, tempDir, archiveName);
			}
		}
		
		if (config.shouldIncludeInstaller()) {
			Path nsisDir = Files.createDirectories(buildDir.resolve(NSIS_TEMP_PATH));
			Path nsisScriptPath = generateNSISScript(config, buildDir, nsisDir, tempDir);
			runNSIS(nsisScriptPath, nsisDir);
			FileSystem.deleteDirectory(nsisDir);
		}
	}
	
	private static void createTarGz(Path sourceDir, Path tempDir, String fileName) throws IOException {
		// Create the archive outside the source directory, so that it does not end up inside itself
		Path tempArchive = tempDir.resolve(fileName);
		runTar(sourceDir, "-czf", tempArchive.toAbsolutePath().toString(), "-C", sourceDir.toAbsolutePath().toString(), ".");
		Files.move(tempArchive, sourceDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
	}
	
	private static void runTar(Path workingDir, String... arguments) throws IOException {
		runProcess("tar", workingDir, "tar", DEBUG_TAR, arguments);
	}
	
	private static Path generateNSISScript(BuildConfig config, Path buildDir, Path nsisDir, Path tempDir) throws IOException {
		logger.log("Generating NSIS configuration...");
		
		boolean hasIcon = Files.exists(buildDir.resolve(config.getIconPath()));
		
		String nsisScript = """
		!include MUI2.nsh
		!include LogicLib.nsh
		!include nsDialogs.nsh
		Var InstalledVersion
		!include WordFunc.nsh
		!insertmacro VersionCompare
		
		!macro CommandLink Y TEXT NOTE HANDLER
			nsDialogs::CreateControl BUTTON 0x5001000E 0 0u ${Y}u 100%% 30u "${TEXT}"
			Pop $0
			SendMessage $0 0x1609 0 "STR:${NOTE}"
			${NSD_OnClick} $0 ${HANDLER}
		!macroend
		
		!define APP_NAME "%s"
		!define APP_VERSION "%s"
		!define ZIP_FILE "%s"
		!define EXE_FILE "%s"
		!define PUBLISHER "%s"
		%s

		;--------------------------------
		; Compilation arguments
		!define INSTALLER_ZIP_FILE "%s"
		%s
		!define INSTALLER_WORKING_DIR "%s"
		!define INSTALLER_OUTFILE "%s"
		
		;--------------------------------
		; Installer info
		
		OutFile "%s"
		InstallDir "$PROGRAMFILES64\\${APP_NAME}"
		Name "${APP_NAME}"
		RequestExecutionLevel admin
		ManifestDPIAware true
		
		;--------------------------------
		; MUI configuration
		
		!ifdef INSTALLER_ICON
			!define MUI_ICON "${INSTALLER_ICON}"
			!define MUI_UNICON "${INSTALLER_ICON}"
		!endif
		
		;--------------------------------
		; Pages
		
		Page custom MaintenancePage MaintenanceLeave
		!insertmacro MUI_PAGE_COMPONENTS
		!define MUI_PAGE_CUSTOMFUNCTION_PRE DirectoryPre
		!insertmacro MUI_PAGE_DIRECTORY
		!insertmacro MUI_PAGE_INSTFILES
		!define MUI_FINISHPAGE_RUN
		!define MUI_FINISHPAGE_RUN_TEXT "Launch ${APP_NAME}"
		!define MUI_FINISHPAGE_RUN_FUNCTION RunApp
		!define MUI_PAGE_CUSTOMFUNCTION_SHOW FinishShow
		!insertmacro MUI_PAGE_FINISH
		!insertmacro MUI_UNPAGE_CONFIRM
		!insertmacro MUI_UNPAGE_INSTFILES
		!insertmacro MUI_LANGUAGE "English"
		
		;--------------------------------
		; Sections

		Section "Install" SecMain
			SectionIn RO
			SetOutPath "$INSTDIR"
			${If} $InstalledVersion == ""
				DetailPrint "Installing version ${APP_VERSION}..."
			${Else}
				DetailPrint "Updating from version $InstalledVersion to ${APP_VERSION}..."
			${EndIf}
		
			CheckRunning:
				Delete "$INSTDIR\\${EXE_FILE}"
				IfFileExists "$INSTDIR\\${EXE_FILE}" 0 Closed
				MessageBox MB_RETRYCANCEL|MB_ICONEXCLAMATION "${APP_NAME} is running. Close it and try again." IDRETRY CheckRunning
				Abort
			Closed:
		
			RMDir /r "$INSTDIR\\resources"
			RMDir /r "$INSTDIR\\jre"
			Delete "$DESKTOP\\${APP_NAME}.lnk"
			RMDir /r "$SMPROGRAMS\\${APP_NAME}"
		
			File /r /x "${INSTALLER_WORKING_DIR}" /x "${INSTALLER_OUTFILE}" /x "${ZIP_FILE}" "..\\*.*"
		
			WriteUninstaller "$INSTDIR\\Uninstall.exe"
		
			WriteRegStr HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "InstallLocation" "$INSTDIR"
			WriteRegStr HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "DisplayName" "${APP_NAME}"
			WriteRegStr HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "UninstallString" "$INSTDIR\\Uninstall.exe"
			WriteRegStr HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "DisplayVersion" "${APP_VERSION}"
			WriteRegStr HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "Publisher" "${PUBLISHER}"
			!ifdef ICON
				WriteRegStr HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "DisplayIcon" "$INSTDIR\\${ICON}"
			!endif
		SectionEnd
		
		Section "Start Menu Shortcut" SecStartMenu
			CreateDirectory "$SMPROGRAMS\\${APP_NAME}"
			CreateShortCut "$SMPROGRAMS\\${APP_NAME}\\${APP_NAME}.lnk" "$INSTDIR\\${EXE_FILE}"
			CreateShortCut "$SMPROGRAMS\\${APP_NAME}\\Uninstall ${APP_NAME}.lnk" "$INSTDIR\\Uninstall.exe"
		SectionEnd
		
		Section "Desktop Shortcut" SecDesktop
			CreateShortCut "$DESKTOP\\${APP_NAME}.lnk" "$INSTDIR\\${EXE_FILE}"
		SectionEnd
		
		Section "Uninstall"
			Delete "$DESKTOP\\${APP_NAME}.lnk"
			RMDir /r "$INSTDIR"
			RMDir /r "$SMPROGRAMS\\${APP_NAME}"
			DeleteRegKey HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}"
		SectionEnd
		
		;--------------------------------
		; Functions
		
		Function .onInit
			SetRegView 64
			ReadRegStr $InstalledVersion HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "DisplayVersion"
			ReadRegStr $0 HKLM "Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\${APP_NAME}" "InstallLocation"
			StrCmp $0 "" +2
				StrCpy $INSTDIR $0
		FunctionEnd
		
		Function un.onInit
			SetRegView 64
		FunctionEnd
		
		Function FinishShow
			${If} $InstalledVersion != ""
				${NSD_SetText} $mui.FinishPage.Title "Update complete"
				${NSD_SetText} $mui.FinishPage.Text "${APP_NAME} was updated to version ${APP_VERSION}."
			${EndIf}
		FunctionEnd
		
		Function DirectoryPre
			${If} $InstalledVersion != ""
				Abort
			${EndIf}
		FunctionEnd
		
		Function MaintenancePage
			!insertmacro MUI_HEADER_TEXT "${APP_NAME} Setup" "Choose what you want to do."
			nsDialogs::Create 1018
			Pop $0
			${If} $0 == error
				Abort
			${EndIf}
		
			GetDlgItem $0 $HWNDPARENT 1
			ShowWindow $0 ${SW_HIDE}
		
			${If} $InstalledVersion == ""
				!insertmacro CommandLink 5 "Install" "Install version ${APP_VERSION}" OnProceed
				!insertmacro CommandLink 40 "Cancel" "Exit without making changes" OnCancel
			${Else}
				${VersionCompare} $InstalledVersion "${APP_VERSION}" $1
				${If} $1 == 2
					!insertmacro CommandLink 5 "Update" "Update from version $InstalledVersion to ${APP_VERSION}" OnProceed
				${ElseIf} $1 == 1
					!insertmacro CommandLink 5 "Downgrade" "Replace version $InstalledVersion with version ${APP_VERSION}" OnProceed
				${Else}
					!insertmacro CommandLink 5 "Repair" "Reinstall version ${APP_VERSION} over the existing installation" OnProceed
				${EndIf}
				!insertmacro CommandLink 40 "Uninstall" "Remove the installation" OnUninstall
				!insertmacro CommandLink 75 "Cancel" "Exit without making changes" OnCancel
			${EndIf}
		
			nsDialogs::Show
		FunctionEnd
		
		Function MaintenanceLeave
			GetDlgItem $0 $HWNDPARENT 1
			ShowWindow $0 ${SW_SHOW}
		FunctionEnd
		
		Function OnProceed
			SendMessage $HWNDPARENT 0x408 1 0
		FunctionEnd
		
		Function OnUninstall
			Exec '"$INSTDIR\\Uninstall.exe"'
			Quit
		FunctionEnd
		
		Function OnCancel
			SendMessage $HWNDPARENT 0x10 0 0
		FunctionEnd
		
		Function RunApp
			Exec '"$WINDIR\\explorer.exe" "$INSTDIR\\${EXE_FILE}"'
		FunctionEnd
		
		;--------------------------------
		; Component descriptions
		
		!insertmacro MUI_FUNCTION_DESCRIPTION_BEGIN
			!insertmacro MUI_DESCRIPTION_TEXT ${SecStartMenu} "Create a Start Menu shortcut"
			!insertmacro MUI_DESCRIPTION_TEXT ${SecDesktop} "Create a Desktop shortcut"
		!insertmacro MUI_FUNCTION_DESCRIPTION_END
		""".formatted(
			config.getName(),
			config.getVersion(),
			Path.of(config.getZipFileName()),
			config.getOutputFileName(),
			config.getDeveloper(),
			hasIcon ? String.format("!define ICON \"%s\"", Path.of(config.getIconPath())) : "",
			nsisDir.relativize(buildDir.resolve(config.getZipFileName())),
			hasIcon ? String.format("!define INSTALLER_ICON \"%s\"", nsisDir.relativize(buildDir.resolve(config.getIconPath()))) : "",
			NSIS_TEMP_PATH,
			config.getInstallerName(),
			nsisDir.relativize(buildDir.resolve(config.getInstallerName()))
		);
		
		Path nsisScriptPath = nsisDir.resolve("installer.nsi");
		Files.writeString(nsisScriptPath, nsisScript);
		Files.writeString(tempDir.resolve("nsis-installer.nsi"), nsisScript);
		
		return nsisScriptPath;
	}
	
	private static void runNSIS(Path scriptPath, Path nsisDir) {
		logger.log("Creating installer with NSIS...");
		
		try {
			runCommand(
				"/tools/nsis",
				"makensis.exe",
				nsisDir,
				"NSIS",
				DEBUG_NSIS,
				scriptPath.toAbsolutePath().toString()
			);
		} catch (Exception e) {
			throw new RuntimeException("Failed to create installer", e);
		}
	}
	
	private static void runCommand(String executableDir, String executableName, Path workingDir, String label, boolean debug, String... arguments) throws URISyntaxException, IOException {
		URL resource = Objects.requireNonNull(BuildTool.class.getResource(executableDir), label + " is missing");
		URI uri = resource.toURI();
		
		Path sourceDir;
		java.nio.file.FileSystem jarFileSystem = null;
		
		try {
			if (uri.getScheme().equals("jar")) {
				jarFileSystem = java.nio.file.FileSystems.newFileSystem(uri, Collections.emptyMap());
				sourceDir = jarFileSystem.getPath(executableDir);
			} else {
				sourceDir = Paths.get(uri);
			}
			
			FileSystem.copyDirectory(sourceDir, workingDir);
		} finally {
			if (jarFileSystem != null) {
				jarFileSystem.close();
			}
		}
		
		Path executable = workingDir.resolve(executableName);
		if (!executable.toFile().setExecutable(true)) {
			logger.error("Failed to make file executable");
		}
		
		runProcess(executable.toAbsolutePath().toString(), workingDir, label, debug, arguments);
	}
	
	private static void runProcess(String executable, Path workingDir, String label, boolean debug, String... arguments) throws IOException {
		// Create command with arguments
		String[] command = new String[arguments.length + 1];
		command[0] = executable;
		System.arraycopy(arguments, 0, command, 1, arguments.length);
		
		// Run executable
		ProcessBuilder processBuilder = new ProcessBuilder()
			.command(command)
			.directory(workingDir.toFile())
			.redirectErrorStream(true);
		
		Process process = processBuilder.start();
		
		// Read output
		Logger processLogger = new Logger(new StandardOutputLogHandler(), new StandardErrorLogHandler())
			.setPrefix(Logger.formatBadge(label, Ansi.PURPLE));
		List<String> output = new ArrayList<>();
		
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
			String line;
			while ((line = reader.readLine()) != null) {
				line = line.replaceAll(String.format("^%s: ", label.toLowerCase()), "");
				output.add(line);
				
				if (debug) {
					processLogger.log(line);
				}
			}
		}
		
		// Check exit code
		try {
			int code = process.waitFor();
			if (code != 0) {
				// Show the output of a failed process, even if it was not being logged
				if (!debug) {
					for (String line : output) {
						processLogger.log(line);
					}
				}
				throw new RuntimeException("Process exited with code " + code);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new RuntimeException(e);
		}
	}
	
	public static class BuildConfig {
		
		public String mainClass;
		public String name;
		public String developer;
		public String version;
		public String jreVersion;
		public boolean includeJre = true;
		public String jar;
		public String iconPath;
		public String linuxIconPath;
		public boolean debug = false;
		public String resourcesPath;
		public boolean includeZip = true;
		public boolean includeInstaller = true;
		
		public String getMainClass() {
			return Objects.requireNonNullElse(mainClass, "Main");
		}
		
		public String getName() {
			return Objects.requireNonNullElse(name, "App");
		}
		
		public String getDeveloper() {
			return Objects.requireNonNullElse(developer, "Unknown");
		}
		
		public String getVersion() {
			return Objects.requireNonNullElse(version, "1.0.0.0");
		}
		
		public String getJreVersion() {
			return Objects.requireNonNullElse(jreVersion, "19");
		}
		
		public boolean shouldIncludeJre() {
			return includeJre;
		}
		
		public String getJar() {
			return Objects.requireNonNullElse(jar, "build/libs/app-1.0-SNAPSHOT-all.jar");
		}
		
		public String getIconPath() {
			return Objects.requireNonNullElse(iconPath, "resources/icon.ico");
		}
		
		public String getLinuxIconPath() {
			return Objects.requireNonNullElse(linuxIconPath, "resources/icon.png");
		}
		
		public boolean isDebug() {
			return debug;
		}
		
		public String getResourcesPath() {
			return Objects.requireNonNullElse(resourcesPath, "src/main/resources");
		}
		
		public boolean shouldIncludeZip() {
			return includeZip || shouldIncludeInstaller();
		}
		
		public String getOutputFileName() {
			return getFileName(Platform.get() == Platform.WINDOWS ? "exe" : "sh");
		}
		
		public String getZipFileName() {
			return getFileName("zip");
		}
		
		public String getTarFileName() {
			return getFileName("tar.gz");
		}
		
		public String getInstallerName() {
			return getFileName("-installer", "exe");
		}
		
		public String getShortcutScriptName() {
			return getFileName("-shortcut", "sh");
		}
		
		public String getFileName(String extension) {
			return getFileName("", extension);
		}
		
		public String getFileName(String suffix, String extension) {
			return String.format("%s%s.%s", getName().replaceAll("\\s+", ""), suffix, extension);
		}
		
		public boolean shouldIncludeInstaller() {
			return includeInstaller && Platform.get() == Platform.WINDOWS;
		}
		
		public boolean shouldIncludeShortcutScript() {
			return includeInstaller && Platform.get() == Platform.LINUX;
		}
		
		public String getCopyright() {
			return String.format("Copyright (c) %s %s", Year.now(), getDeveloper());
		}
		
	}
}