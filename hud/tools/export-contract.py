#!/usr/bin/env python3
"""Export pinned announcement contracts; no runtime cross-repository dependencies."""
import argparse,hashlib,json,subprocess
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--target',choices=['forge','portal','proxy'],required=True);p.add_argument('--root',type=Path,required=True);a=p.parse_args()
source=Path(__file__).resolve().parents[1]/'contract'
target=a.root/{'forge':'src/network/contracts','portal':'src/lib/announcements-contract','proxy':'velocity/src/test/resources/announcements'}[a.target]
target.mkdir(parents=True,exist_ok=True)
manifest={'sourceRevision':subprocess.check_output(['git','rev-parse','HEAD'],cwd=source,text=True).strip(),'sha256':{}}
for name in ['metrics-v1.json','announcements-v1.json']:
 data=(source/name).read_bytes();(target/name).write_bytes(data);manifest['sha256'][name]=hashlib.sha256(data).hexdigest()
(target/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
print(target)
