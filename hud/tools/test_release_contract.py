import json
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
class HudReleaseContract(unittest.TestCase):
 def test_hud_is_released_with_all_consumers(self):
  config=json.loads((ROOT/'release-please-config.json').read_text())
  manifest=json.loads((ROOT/'.release-please-manifest.json').read_text())
  self.assertIn('hud',config['packages'])
  self.assertIn('hud',config['plugins'][0]['components'])
  self.assertEqual(manifest['minestom'],manifest['hud'])
  self.assertIn('- hud',(ROOT/'.github/workflows/ci.yml').read_text())
  self.assertIn('steps.tag_info.outputs.package',(ROOT/'.github/workflows/release.yml').read_text())
if __name__=='__main__':unittest.main()
