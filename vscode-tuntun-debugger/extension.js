const vscode = require("vscode");
const path = require("path");

let tuntunTerminal = null;

async function runActiveTuntunFile(extensionPath, targetFile) {
  const editor = vscode.window.activeTextEditor;
  const filePath = targetFile || (editor ? editor.document.fileName : null);
  if (!filePath) {
    vscode.window.showErrorMessage("Open a .tun file to run.");
    return;
  }
  if (editor && editor.document.fileName === filePath) {
    await editor.document.save();
  }
  const jarPath = path.join(extensionPath, "bin", "tuntun.jar");
  if (!tuntunTerminal || tuntunTerminal.exitStatus !== undefined) {
    tuntunTerminal = vscode.window.createTerminal("Tuntun");
  }
  tuntunTerminal.show(true);
  tuntunTerminal.sendText(`java -jar "${jarPath}" run "${filePath}"`);
}

function activate(context) {
  const runCmd = vscode.commands.registerCommand("tuntun.runFile", async () => {
    await runActiveTuntunFile(context.extensionPath);
  });

  const debugProvider = vscode.debug.registerDebugConfigurationProvider("tuntun", {
    resolveDebugConfiguration(folder, config) {
      if (!config.type && !config.request && !config.name) {
        const editor = vscode.window.activeTextEditor;
        if (editor && editor.document.languageId === "tuntun") {
          config.type = "tuntun";
          config.name = "Run Tuntun";
          config.request = "launch";
          config.program = "${file}";
        }
      }
      runActiveTuntunFile(context.extensionPath, config.program === "${file}" ? null : config.program);
      return undefined; // Handled directly in Tuntun terminal
    }
  });

  context.subscriptions.push(runCmd, debugProvider);
}

function deactivate() {}

module.exports = { activate, deactivate };
