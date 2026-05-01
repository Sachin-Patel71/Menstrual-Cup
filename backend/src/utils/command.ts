import { spawn } from "node:child_process";

export interface CommandResult {
  stdout: string;
  stderr: string;
}

export async function runCommand(
  command: string,
  args: string[],
  cwd?: string
): Promise<CommandResult> {
  return new Promise((resolve, reject) => {

    // ✅ FIX: handle yt-dlp automatically
    let finalCommand = command;
    let finalArgs = args;

    if (command === "yt-dlp") {
      finalCommand = "python";
      finalArgs = ["-m", "yt_dlp", ...args];
    }

    const child = spawn(finalCommand, finalArgs, {
      cwd,
      shell: false
    });

    let stdout = "";
    let stderr = "";

    child.stdout.on("data", (chunk) => {
      stdout += String(chunk);
    });

    child.stderr.on("data", (chunk) => {
      stderr += String(chunk);
    });

    child.on("error", (error) => {
      reject(new Error(`${finalCommand} failed to start: ${error.message}`));
    });

    child.on("close", (code) => {
      if (code !== 0) {
        reject(
          new Error(
            `${finalCommand} exited with code ${code}. ${stderr || stdout}`
          )
        );
        return;
      }
      resolve({ stdout, stderr });
    });
  });
}