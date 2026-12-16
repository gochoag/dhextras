import { describe, expect, test } from "bun:test";
import { PassThrough, Writable } from "node:stream";
import {
  promptHiddenPasswordTty,
  promptInteractiveInput,
} from "../../src/cli/create-superadmin";

function createSink(): { stream: Writable; readAll: () => string } {
  const chunks: string[] = [];
  const stream = new Writable({
    write(chunk, _encoding, cb) {
      chunks.push(chunk.toString("utf8"));
      cb();
    },
  });
  return { stream, readAll: () => chunks.join("") };
}

function createFakeTtyInput() {
  const pt = new PassThrough() as PassThrough & {
    isTTY: boolean;
    isRaw: boolean;
    rawModeHistory: boolean[];
    setRawMode: (mode: boolean) => void;
  };
  pt.isTTY = true;
  pt.isRaw = false;
  pt.rawModeHistory = [];
  pt.setRawMode = (mode: boolean) => {
    pt.isRaw = mode;
    pt.rawModeHistory.push(mode);
  };
  return pt;
}

describe("create-superadmin interactive CLI prompts", () => {
  test("reads all 4 lines cleanly from non-TTY piped stdin without dropping buffered chunks", async () => {
    const input = new PassThrough();
    const output = createSink();
    input.end("  Alex Owner  \n  admin.vps \nSecretPass99\nSecretPass99\n");

    const result = await promptInteractiveInput({ input, output: output.stream });
    expect(result).toEqual({
      fullName: "Alex Owner",
      username: "admin.vps",
      password: "SecretPass99",
    });
  });

  test("rejects mismatched passwords in non-TTY piped stdin", async () => {
    const input = new PassThrough();
    const output = createSink();
    input.end("Alex Owner\nadmin\nSecretPass99\nDifferentPass\n");

    await expect(promptInteractiveInput({ input, output: output.stream })).rejects.toThrow(
      "Passwords do not match",
    );
  });

  test("rejects truncated non-TTY piped stdin with Unexpected end of input", async () => {
    const input = new PassThrough();
    const output = createSink();
    input.end("Alex Owner\nadmin\n");

    await expect(promptInteractiveInput({ input, output: output.stream })).rejects.toThrow(
      "Unexpected end of input",
    );
  });

  test("TTY raw mode filters ANSI CSI/SS3 escape sequences, supports backspace, and restores raw mode", async () => {
    const input = createFakeTtyInput();
    const output = createSink();

    const promise = promptHiddenPasswordTty("Password: ", input, output.stream);
    // Arrow Up (\x1b[A), Delete (\x1b[3~), SS3 Home (\x1bOH), typo + backspace, then Enter
    input.write("ab\u001b[Ac\u001b[3~x\u007f\u001bOH123\r");

    const value = await promise;
    expect(value).toBe("abc123");
    expect(input.isRaw).toBe(false);
    expect(input.rawModeHistory).toEqual([true, false]);
    expect(output.readAll()).not.toContain("abc123");
  });

  test("TTY raw mode handles Ctrl+C, Ctrl+D, and abrupt EOF cleanly while restoring terminal state", async () => {
    const inputCtrlC = createFakeTtyInput();
    const out1 = createSink();
    const p1 = promptHiddenPasswordTty("Password: ", inputCtrlC, out1.stream);
    inputCtrlC.write("abc\u0003");
    await expect(p1).rejects.toThrow("Operation cancelled by user");
    expect(inputCtrlC.isRaw).toBe(false);

    const inputCtrlD = createFakeTtyInput();
    const out2 = createSink();
    const p2 = promptHiddenPasswordTty("Password: ", inputCtrlD, out2.stream);
    inputCtrlD.write("\u0004");
    await expect(p2).rejects.toThrow("Operation cancelled by user");
    expect(inputCtrlD.isRaw).toBe(false);

    const inputEof = createFakeTtyInput();
    const out3 = createSink();
    const p3 = promptHiddenPasswordTty("Password: ", inputEof, out3.stream);
    inputEof.end();
    await expect(p3).rejects.toThrow("Operation cancelled by user");
    expect(inputEof.isRaw).toBe(false);
  });
});
