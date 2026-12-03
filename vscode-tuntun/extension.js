const vscode = require("vscode");
const path = require("path");

let tuntunTerminal = null;

function activate(context) {
  const runCmd = vscode.commands.registerCommand("tuntun.runFile", async () => {
    const editor = vscode.window.activeTextEditor;
    if (!editor) {
      vscode.window.showErrorMessage("Open a .tun file to run.");
      return;
    }

    await editor.document.save();
    const filePath = editor.document.fileName;
    const jarPath = path.join(context.extensionPath, "bin", "tuntun.jar");

    if (!tuntunTerminal || tuntunTerminal.exitStatus !== undefined) {
      tuntunTerminal = vscode.window.createTerminal("Tuntun");
    }
    tuntunTerminal.show(true);
    tuntunTerminal.sendText(`java -jar "${jarPath}" run "${filePath}"`);
  });

  context.subscriptions.push(runCmd);
}

function deactivate() {}

module.exports = { activate, deactivate };
