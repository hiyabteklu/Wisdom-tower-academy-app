import runpy

# one tap in Actions: voice, then player, then the stage guard. Each step asserts its anchors, so a failure stops the rest.
for name in ["patch_fast_voice.py", "patch_fast_player.py", "patch_fast_stage_guard.py"]:
    runpy.run_path("scripts/" + name, run_name="__main__")
