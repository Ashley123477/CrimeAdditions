"""Compatibility entry point for the refined-resource texture workflow.

Exports saved native pixel grids.
"""
import os
from pathlib import Path
import subprocess
from preview_permanent_items import preview

ROOT=Path(__file__).resolve().parents[1]
env=os.environ.copy()
if not env.get('NODE_PATH'):
    user_root=Path(env.get('USERPROFILE',str(Path.home())))
    bundled=user_root/'.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules'
    if bundled.is_dir(): env['NODE_PATH']=str(bundled)
subprocess.run(['node',str(ROOT/'tools/export_permanent_items.cjs')],cwd=ROOT,env=env,check=True)
preview()
