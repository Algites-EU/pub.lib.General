"""Source-controlled renderer entry points must survive generated wheel metadata."""
from __future__ import annotations

import importlib.util
from pathlib import Path
import subprocess
import sys
import tomllib
import zipfile

import pytest

ROOT = Path(__file__).resolve().parents[2]
PREPARE = ROOT / 'devops/bootstrap/prepare.py'
ARTIFACT = ROOT / 'data/smartdataobject/impl/common' 


def _prepare():
    spec = importlib.util.spec_from_file_location('sdo_renderer_bootstrap_entrypoints', PREPARE)
    assert spec and spec.loader
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def test_common_declares_only_format_independent_factory():
    metadata = tomllib.loads(_prepare().python_declared_entry_points(ARTIFACT))
    entries = metadata['project']['entry-points']['eu.algites.lib.factory.cpdiscovery.factories']
    assert set(entries) == {'algites_sdo_default_renderer'}
    assert all(value.startswith('eu.algites.lib.data.smartdataobject.impl.common.')
               and value.endswith('Factory') for value in entries.values())


def test_native_staging_wheel_contains_installed_renderer_factories(tmp_path, monkeypatch):
    module = _prepare()
    monkeypatch.setenv('MODUSTRO_BOOTSTRAP_REPOSITORY', str(ROOT))
    record = {'artifactId': 'pub.lib.General_data.smartdataobject.impl.common',
              'path': 'data/smartdataobject/impl/common',
              'pythonName': 'eu-algites-pub-lib-general-data-smartdataobject-impl-common',
              'description': 'SDO renderer registry', 'pythonRequires': '>=3.11', 'pythonDependencies': []}
    project = module.stage_one_python(ROOT, tmp_path, record, '1.1.dev20261119')
    assert not list((project / 'src').rglob('pyproject-entry-points.toml'))
    staged = tomllib.loads((project / 'pyproject.toml').read_text(encoding='utf-8'))
    group = staged['project']['entry-points']['eu.algites.lib.factory.cpdiscovery.factories']
    assert len(group) == 1
    dist = tmp_path / 'wheel'
    dist.mkdir()
    result = subprocess.run([sys.executable, '-c',
                             'import setuptools.build_meta as b; print(b.build_wheel(' + repr(str(dist)) + '))'],
                            cwd=project, capture_output=True, text=True)
    assert result.returncode == 0, result.stdout + result.stderr
    wheel, = dist.glob('*.whl')
    with zipfile.ZipFile(wheel) as package:
        metadata_paths = [name for name in package.namelist() if name.endswith('/entry_points.txt')]
        assert len(metadata_paths) == 1
        assert not any(name.endswith('pyproject-entry-points.toml') for name in package.namelist())
        installed = package.read(metadata_paths[0]).decode('utf-8')
        assert all(factory in installed for factory in group.values())


def test_declaration_is_validated_before_staging(tmp_path):
    artifact = tmp_path / 'artifact'
    configuration = artifact / 'src/develop/config.python'
    configuration.mkdir(parents=True)
    declaration = configuration / 'pyproject-entry-points.toml'
    declaration.write_text('[project]\nname="unexpected"\n')
    with pytest.raises(ValueError, match='Only PEP 621'):
        _prepare().python_declared_entry_points(artifact)
    declaration.write_text('[project.entry-points."test.factories"]\nunsafe="anything; os.system(\'hi\')"\n')
    with pytest.raises(ValueError, match='Invalid Python entry-point'):
        _prepare().python_declared_entry_points(artifact)
