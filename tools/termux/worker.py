"""One local, foreground Termux worker. No socket, shell or imported build logic."""
import argparse
import fcntl
import hashlib
import os
from pathlib import Path
import platform
import re
import shutil
import signal
import subprocess
import sys
import tempfile
import time
import zipfile

PROJECT = Path(__file__).resolve().parents[2] / "sample-projects/pocket"
SOURCE = "src/main/kotlin/MainActivity.kt"
FIXED = ("settings.gradle", "build.gradle", "gradle/verification-metadata.xml",
         "src/main/AndroidManifest.xml", "src/main/res/values/strings.xml")
INBOX = Path.home() / "BuilderApp"
FLAGS = ["gradle", "--no-daemon", "--no-watch-fs", "--max-workers=1",
         "--console=plain", "-Dorg.gradle.jvmargs=-Xmx384m -Dfile.encoding=UTF-8",
         "-Dorg.gradle.native=false"]
LIMIT = 32768


def atomic(path, data):
    tmp = path.with_suffix(path.suffix + ".partial")
    tmp.write_bytes(data)
    tmp.replace(path)


def prepare(folder):
    for name in FIXED:
        target = folder / name
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(PROJECT / name, target)
    (folder / SOURCE).parent.mkdir(parents=True)


def diagnose():
    if platform.machine() not in ("aarch64", "arm64") or not Path("/system/bin/getprop").exists():
        raise RuntimeError("Use a 64-bit ARM Android Termux installation.")
    if shutil.disk_usage(Path.home()).free < 1024**3:
        raise RuntimeError("Free at least 1 GiB inside Termux.")
    jar = Path(os.environ.get("BUILDER_ANDROID_JAR", ""))
    if not jar.is_file() or not jar.is_absolute():
        raise RuntimeError("Set BUILDER_ANDROID_JAR to the absolute path of SDK 35 android.jar.")
    with zipfile.ZipFile(jar) as sdk:
        for entry in ("android/app/Activity.class", "resources.arsc"):
            sdk.getinfo(entry)
    lines = ["ARM64 Android · Pocket v2 · Kotlin 2.1.20 · D8 8.9.35", "android.jar SHA-256 " + hashlib.sha256(jar.read_bytes()).hexdigest()]
    for cmd in (["java", "-version"], ["gradle", "--version"], ["aapt2", "version"]):
        result = subprocess.run(cmd, capture_output=True, text=True, timeout=60, check=True)
        lines.append((result.stdout + result.stderr).strip()[:1024])
    for name in ("aapt2", "zipalign"):
        binary = shutil.which(name)
        if not binary:
            raise RuntimeError(f"Missing {name}. Install the Termux aapt package.")
        with open(binary, "rb") as f:
            header = f.read(20)
        if header[:6] != b"\x7fELF\x02\x01" or header[18:20] != b"\xb7\x00":
            raise RuntimeError(f"Expected ARM64 ELF for {name}. Remove desktop tools from PATH.")
        lines.append(f"{name}: ARM64 ELF")
    return "\n".join(lines)


def build(folder, job, diagnostics):
    """Only the source file crosses the provider. All other inputs are trusted local copies."""
    def path(suffix):
        return folder / (job + "." + suffix)

    log = (diagnostics + "\n").encode()
    try:
        source = path("kt")
        if source.is_symlink() or not 0 < source.stat().st_size <= 65536:
            raise ValueError("Expected a Kotlin file of 1–65536 bytes.")
        with tempfile.TemporaryDirectory(prefix="pocket-") as work:
            root = Path(work)
            prepare(root)
            shutil.copyfile(source, root / SOURCE)
            atomic(path("log"), log)
            # Bound retained output while continuously draining both streams.
            proc = subprocess.Popen(FLAGS + ["--offline", "assembleDebug"], cwd=root,
                                    stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                    start_new_session=True)
            try:
                os.set_blocking(proc.stdout.fileno(), False)
                deadline = time.monotonic() + 600
                while True:
                    if path("cancel").exists() or not path("running").exists():
                        raise RuntimeError("Cancelled by BuilderApp.")
                    if time.monotonic() > deadline:
                        raise TimeoutError("Build exceeded ten minutes. Check RAM and Termux process limits.")
                    data = proc.stdout.read(65536)
                    if data:
                        log = (log + data)[-LIMIT:]
                        atomic(path("log"), log)
                    elif proc.poll() is not None:
                        break
                    else:
                        time.sleep(.2)
                if proc.returncode:
                    raise RuntimeError(f"Gradle exit {proc.returncode}. Check Kotlin errors or run setup for missing dependencies.")
            finally:
                if proc.poll() is None:
                    os.killpg(proc.pid, signal.SIGKILL)
                    proc.wait()
                proc.stdout.close()
            apk = root / "build/unsigned.apk"
            if not 0 < apk.stat().st_size <= 16 * 1024**2:
                raise ValueError("APK exceeds the 16 MiB sample limit.")
            data = apk.read_bytes()
            atomic(path("apk"), data)
            atomic(path("ok"), hashlib.sha256(data).hexdigest().encode())
    except Exception as error:
        atomic(path("log"), (log + ("\n" + str(error)).encode())[-LIMIT:])
        atomic(path("error"), b"failed")
    finally:
        if path("cancel").exists():
            for ext in ("error", "ok", "log", "apk", "cancel"):
                path(ext).unlink(missing_ok=True)
        path("kt").unlink(missing_ok=True)
        path("running").unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=["setup", "serve", "doctor"])
    mode = parser.parse_args().mode
    os.umask(0o077)
    os.environ["GRADLE_USER_HOME"] = str(Path.home() / ".builderapp-gradle")
    os.environ["JAVA_TOOL_OPTIONS"] = "-Xmx512m -XX:ActiveProcessorCount=2"
    info = diagnose()
    print(info)
    if mode == "doctor":
        return
    # Explicit setup is the only mode allowed to resolve missing dependencies.
    with tempfile.TemporaryDirectory() as work:
        prepare(Path(work))
        subprocess.run(FLAGS + ([] if mode == "setup" else ["--offline"]) + ["resolveTools"],
                       cwd=work, check=True, timeout=600)
    INBOX.mkdir(exist_ok=True)
    if mode == "setup":
        return
    with (INBOX / "lock").open("w") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        print("Ready. Keep Termux running. Ctrl+C stops the worker.", flush=True)
        while True:
            atomic(INBOX / "ready", (str(int(time.time())) + "\n" + info).encode())
            for request in INBOX.glob("*.request"):
                if re.fullmatch("[a-f0-9-]{36}", request.stem) and request.exists():
                    try:
                        request.replace(request.with_suffix(".running"))
                    except FileNotFoundError:
                        continue
                    build(INBOX, request.stem, info)
            time.sleep(1)


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as exc:
        sys.exit(f"{exc.cmd[0]} failed ({exc.returncode}). {exc.stderr or ''} "
                 "Check Termux packages and SDK path. Run setup online for missing dependencies.")
    except (OSError, RuntimeError, KeyError, zipfile.BadZipFile, subprocess.TimeoutExpired) as exc:
        sys.exit(f"Worker stopped: {exc}. Check SDK 35, pkg install openjdk-21 gradle aapt and available RAM.")
