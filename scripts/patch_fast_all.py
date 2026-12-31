import runpy

# one tap in Actions: voice, player, stage guard, polish fix, then swipe-to-scrub. Each step asserts its anchors, so a failure stops the rest.
for name in ["patch_fast_voice.py", "patch_fast_player.py", "patch_fast_stage_guard.py", "patch_fast_polish.py", "patch_fast_scrub.py"]:
    runpy.run_path("scripts/" + name, run_name="__main__")
