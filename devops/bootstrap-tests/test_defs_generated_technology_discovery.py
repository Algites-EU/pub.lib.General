"""A missing native output directory is not a technology opt-out."""
import sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'bootstrap'))
from generate_sources import _applicable_artifacts


def test_missing_python_generated_root(tmp_path):
    artifact = tmp_path / 'artifact'
    product = artifact / 'src/product'
    (product / 'java.gen').mkdir(parents=True)
    (product / 'jsondefs').mkdir()
    (product / 'jsondefs/test.json').write_text('{}')
    (artifact / 'modustro-artifact.yml').write_text(
        'Artifact:\n  TechnologyKinds:\n    Items:\n'
        '      - TechnologyKind: java\n      - TechnologyKind: python\n')
    assert _applicable_artifacts(tmp_path, artifact)[(artifact, 'product')][0] == ['java', 'python']
    assert (product / 'python.gen').is_dir()
