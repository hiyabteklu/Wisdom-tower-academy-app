"""Applies scripts/lecture_polish.patch (lecture player: controls, quiz, portraits, settings, pronunciation)."""
import pathlib
import subprocess

root = pathlib.Path(__file__).resolve().parent.parent
subprocess.run(["git", "apply", "--whitespace=nowarn", "scripts/lecture_polish.patch"], cwd=root, check=True)
print("lecture polish applied")
