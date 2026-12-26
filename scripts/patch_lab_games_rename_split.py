"""Rename the uploaded model to components.glb, then split it into parts."""
import os, runpy

FOLDER = 'assets-src/lab_games/'
UPLOADED = FOLDER + 'cc0_set_of_electronic_components.glb'
if os.path.exists(UPLOADED):
    os.replace(UPLOADED, FOLDER + 'components.glb')
runpy.run_path('scripts/patch_lab_games_assets.py', run_name='__main__')
