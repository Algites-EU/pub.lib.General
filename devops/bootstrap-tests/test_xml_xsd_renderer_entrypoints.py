"""The XML-format wheel must advertise the schema-oriented renderer factory."""
from __future__ import annotations

import importlib.util
from pathlib import Path
import subprocess
import sys
import tomllib
import zipfile

ROOT = Path(__file__).resolve().parents[2]
ARTIFACT = ROOT / 'data/smartdataobject/impl/format/xml'


def _bootstrap(path: Path, name: str):
    spec = importlib.util.spec_from_file_location(name, path)
    assert spec and spec.loader
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def test_both_native_bootstraps_accept_xml_factory_declaration():
    """Keep both native staging implementations aligned on the same source config."""
    other_root = ROOT.parent / 'pub.tool.General'
    for root, label in ((ROOT, 'lib'), (other_root, 'tool')):
        module = _bootstrap(root / 'devops/bootstrap/prepare.py', 'xml_' + label)
        parsed = tomllib.loads(module.python_declared_entry_points(ARTIFACT))
        entries = parsed['project']['entry-points']['eu.algites.lib.factory.cpdiscovery.factories']
        assert entries == {
            'algites_xml_sdo_renderer': 'eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_sdo_string_renderer_factory:AIcXmlSdoStringRendererFactory',
            'algites_xml_xsd_sdo_renderer': 'eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_xsd_sdo_string_renderer_factory:AIcXmlXsdSdoStringRendererFactory',
        }


def test_staged_xml_wheel_exposes_factory_entry_point(tmp_path, monkeypatch):
    """Check actual wheel metadata instead of assuming source declarations are packaged."""
    module = _bootstrap(ROOT / 'devops/bootstrap/prepare.py', 'xml_stage')
    monkeypatch.setenv('MODUSTRO_BOOTSTRAP_REPOSITORY', str(ROOT))
    record = {'artifactId': 'pub.lib.General_data.smartdataobject.impl.format.xml',
              'path': 'data/smartdataobject/impl/format/xml',
              'pythonName': 'eu-algites-pub-lib-general-data-smartdataobject-impl-format-xml',
              'description': 'XML schema-aware SDO renderer',
              'pythonRequires': '>=3.11', 'pythonDependencies': []}
    project = module.stage_one_python(ROOT, tmp_path, record, '1.1.dev20261120')
    assert not list((project / 'src').rglob('pyproject-entry-points.toml'))
    staged = tomllib.loads((project / 'pyproject.toml').read_text(encoding='utf-8'))
    entries = staged['project']['entry-points']['eu.algites.lib.factory.cpdiscovery.factories']
    assert len(entries) == 2
    dist = tmp_path / 'wheel'
    dist.mkdir()
    process = subprocess.run([sys.executable, '-c',
        'import setuptools.build_meta as b; print(b.build_wheel(' + repr(str(dist)) + '))'],
        cwd=project, capture_output=True, text=True)
    assert process.returncode == 0, process.stdout + process.stderr
    wheel, = dist.glob('*.whl')
    with zipfile.ZipFile(wheel) as archive:
        assert not any(name.endswith('pyproject-entry-points.toml') for name in archive.namelist())
        names = [p for p in archive.namelist() if p.endswith('/entry_points.txt')]
        assert len(names) == 1
        assert 'AIcXmlXsdSdoStringRendererFactory' in archive.read(names[0]).decode('utf-8')
        assert any(p.endswith('aic_xml_xsd_sdo_string_renderer.py') for p in archive.namelist())
